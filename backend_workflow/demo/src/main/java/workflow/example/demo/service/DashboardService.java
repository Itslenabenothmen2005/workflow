package workflow.example.demo.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import workflow.example.demo.exception.ApiException;
import workflow.example.demo.model.dto.api.ApiDtos;
import workflow.example.demo.model.dto.api.ApiDtos.*;
import workflow.example.demo.model.entity.*;
import workflow.example.demo.model.security.TenantAccessService;
import workflow.example.demo.repository.*;

@Service
public class DashboardService {

    private final TenantAccessService tenant;
    private final ProjectRepository projects;
    private final TacheRepository tasks;
    private final ActiviteRepository activities;
    private final EquipeRepository teams;
    private final UserRepository users;
    private final ClientRepository clients;
    private final AlerteRepository alerts;
    private final DemandeCongeRepository leaves;
    private final RapportJournalierRepository reports;
    private final PresenceRepository presences;
    private final ReunionRepository meetings;
    private final ConversationRepository conversations;
    private final MessageRepository messages;
    private final NotificationRepository notifications;
    private final ProjectEquipeRepository projectTeams;
    private final ProjectEmployeeRepository projectEmployees;
    private final EquipeRepository equipeRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.work.late-threshold:09:00}")
    private String lateThreshold;

    public DashboardService(
            TenantAccessService tenant, ProjectRepository projects, TacheRepository tasks,
            ActiviteRepository activities, EquipeRepository teams, UserRepository users,
            ClientRepository clients, AlerteRepository alerts, DemandeCongeRepository leaves,
            RapportJournalierRepository reports, PresenceRepository presences,
            ReunionRepository meetings, ConversationRepository conversations,
            MessageRepository messages, NotificationRepository notifications,
            ProjectEquipeRepository projectTeams, ProjectEmployeeRepository projectEmployees,
            EquipeRepository equipeRepository, PasswordEncoder passwordEncoder) {
        this.tenant = tenant;
        this.projects = projects;
        this.tasks = tasks;
        this.activities = activities;
        this.teams = teams;
        this.users = users;
        this.clients = clients;
        this.alerts = alerts;
        this.leaves = leaves;
        this.reports = reports;
        this.presences = presences;
        this.meetings = meetings;
        this.conversations = conversations;
        this.messages = messages;
        this.notifications = notifications;
        this.projectTeams = projectTeams;
        this.projectEmployees = projectEmployees;
        this.equipeRepository = equipeRepository;
        this.passwordEncoder = passwordEncoder;
    }


    public DashboardResponse adminDashboard() {
        tenant.requireRole(Role.CEO);
        Long companyId = tenant.currentCompany().getId();
        List<Project> all = projects.findByEntrepriseId(companyId);
        List<Project> late = all.stream().filter(this::projectIsLate).toList();
        int onTime = all.isEmpty() ? 100 : (int) Math.round((all.size() - late.size()) * 100.0 / all.size());
        int productivity = productivity(all);
        int health = (onTime + productivity) / 2;
        List<ActivityResponse> recent = activities.findByEntrepriseIdOrderByDateCreationDesc(companyId).stream()
                .limit(10).map(a -> new ActivityResponse(a.getId(), a.getIcon(), a.getTon(), a.getTexte(),
                        a.getMeta(), a.getDateCreation())).toList();
        return new DashboardResponse(onTime, productivity, health, all.size(), late.size(), recent);
    }

    public StatisticsResponse adminStatistics() {
        tenant.requireRole(Role.CEO);
        Long companyId = tenant.currentCompany().getId();
        List<Project> all = projects.findByEntrepriseId(companyId);
        List<LocalDate> months = new ArrayList<>();
        LocalDate start = LocalDate.now().withDayOfMonth(1).minusMonths(11);
        for (int i = 0; i < 12; i++) months.add(start.plusMonths(i));
        List<String> labels = months.stream().map(m -> m.getMonth().name().substring(0, 3).toLowerCase()).toList();
        List<Integer> total = months.stream().map(m -> (int) all.stream()
                .filter(p -> p.getDateDebut() != null && !p.getDateDebut().isAfter(m.plusMonths(1).minusDays(1))).count()).toList();
        List<Integer> done = months.stream().map(m -> (int) all.stream()
                .filter(p -> p.getStatut() == StatutProjet.TERMINE
                        && p.getDateFin() != null && !p.getDateFin().isAfter(m.plusMonths(1).minusDays(1))).count()).toList();
        List<Integer> late = months.stream().map(m -> (int) all.stream()
                .filter(p -> p.getDateFin() != null && p.getDateFin().isBefore(m.plusMonths(1).minusDays(1))
                        && p.getStatut() != StatutProjet.TERMINE).count()).toList();
        List<Integer> active = new ArrayList<>(java.util.Collections.nCopies(12, 0));
        for (int i = 0; i < 12; i++) active.set(i, Math.max(0, total.get(i) - done.get(i)));
        List<Integer> productivity = new ArrayList<>(java.util.Collections.nCopies(12, productivity(all)));
        return new StatisticsResponse(labels, total, done, active, late, productivity);
    }

    public ChefDashboardResponse chefDashboard() {
        tenant.requireRole(Role.CHEF);
        Equipe team = chefTeam();
        Long companyId = tenant.currentCompany().getId();
        List<User> members = users.findByEntrepriseIdAndEquipeId(companyId, team.getId());
        List<Project> teamProjects = projects.findByEntrepriseAndEquipe(companyId, team.getId());
        List<Tache> teamTasks = tasks.findByProjetEntrepriseId(companyId).stream()
                .filter(t -> t.getProjet().getAffectationsEquipe().stream()
                        .anyMatch(a -> a.getEquipe().getId().equals(team.getId())))
                .toList();
        long late = teamTasks.stream().filter(Tache::isEnRetard).count();
        long doing = teamTasks.stream()
                .filter(t -> t.getStatut() == StatutTache.EN_COURS).count();
        long activeProjects = teamProjects.stream()
                .filter(p -> p.getStatut() != StatutProjet.TERMINE).count();
        long reportsPending = reports.findByAuteurEntrepriseId(companyId).stream()
                .filter(r -> r.getAuteur().getEquipe() != null
                        && r.getAuteur().getEquipe().getId().equals(team.getId())
                        && r.getStatutValidation() == StatutRapport.A_VALIDER)
                .count();
        long leavesPending = leaves.findByUtilisateurEntrepriseId(companyId).stream()
                .filter(l -> l.getUtilisateur().getEquipe() != null
                        && l.getUtilisateur().getEquipe().getId().equals(team.getId())
                        && l.getStatut() == StatutConge.EN_ATTENTE)
                .count();
        long upcomingMeetings = meetings.findByTeamId(team.getId()).stream()
                .filter(m -> m.getDate() != null && !m.getDate().isBefore(LocalDate.now()))
                .count();
        return new ChefDashboardResponse(members.size(), (int) activeProjects,
                (int) doing, (int) late, (int) reportsPending,
                (int) leavesPending, (int) upcomingMeetings);
    }

    public EmployeeDashboardResponse employeeDashboard() {
        User employee = tenant.currentUser();
        List<Tache> ownTasks = tasks.findByAssignesIdAndProjetEntrepriseId(
                employee.getId(), tenant.currentCompany().getId());
        List<Project> ownProjects = ownTasks.stream().map(Tache::getProjet).distinct().toList();
        long pendingLeaves = leaves.findByUtilisateurId(employee.getId()).stream()
                .filter(l -> l.getStatut() == StatutConge.EN_ATTENTE).count();
        long upcomingMeetings = meetings.findByParticipantId(employee.getId()).stream()
                .filter(m -> m.getDate() != null && !m.getDate().isBefore(LocalDate.now())).count();
        return new EmployeeDashboardResponse(
                (int) ownTasks.stream().filter(t -> t.getStatut() == StatutTache.A_FAIRE).count(),
                (int) ownTasks.stream().filter(t -> t.getStatut() == StatutTache.EN_COURS).count(),
                (int) ownTasks.stream().filter(t -> t.getStatut() == StatutTache.FAIT).count(),
                (int) ownTasks.stream().filter(t -> t.isEnRetard()
                        || t.getPriorite() == PrioriteTache.URGENTE).count(),
                (int) ownProjects.stream().filter(p -> p.getStatut() != StatutProjet.TERMINE).count(),
                (int) upcomingMeetings, (int) pendingLeaves);
    }

    private Equipe chefTeam() {
        User user = tenant.currentUser();
        if (user.getEquipe() == null)
            throw ApiException.forbidden("Aucune équipe associée à ce chef.");
        return user.getEquipe();
    }

    private void assertChefProject(Project project) {
        tenant.requireRole(Role.CHEF);
        tenant.requireSameCompany(project.getEntreprise());
        Equipe team = chefTeam();
        boolean belongs = project.getAffectationsEquipe().stream()
                .anyMatch(a -> a.getEquipe().getId().equals(team.getId()));
        if (!belongs) throw ApiException.forbidden("Ce projet appartient à une autre équipe.");
    }

    private boolean projectIsLate(Project project) {
        return project.getDateFin() != null
                && project.getDateFin().isBefore(LocalDate.now())
                && project.getStatut() != StatutProjet.TERMINE;
    }

    private int productivity(List<Project> all) {
        if (all.isEmpty()) return 0;
        int sum = 0;
        for (Project project : all) sum += projectProgress(project);
        return sum / all.size();
    }

    private int projectProgress(Project project) {
        List<Tache> all = tasks.findByProjetId(project.getId());
        if (all.isEmpty()) return project.getProgression();
        long done = all.stream().filter(t -> t.getStatut() == StatutTache.FAIT).count();
        return (int) Math.round(done * 100.0 / all.size());
    }

    private void recalculateProject(Project project) {
        List<Tache> all = tasks.findByProjetId(project.getId());
        if (!all.isEmpty() && all.stream().allMatch(t -> t.getStatut() == StatutTache.FAIT))
            project.setStatut(StatutProjet.TERMINE);
        project.setProgression(projectProgress(project));
        projects.save(project);
    }

    private void createNotification(User recipient, TypeNotification type, NiveauNotification level,
                                    String title, String message) {
        Notification notification = new Notification();
        notification.setDestinataire(recipient);
        notification.setType(type);
        notification.setNiveau(level);
        notification.setTitre(title);
        notification.setContenu(message);
        notification.setDateCreation(LocalDateTime.now());
        notification.setEstLue(false);
        notifications.save(notification);
    }

    private User findCompanyUser(Long id) {
        User user = users.findById(id).orElseThrow(() -> ApiException.notFound("Utilisateur introuvable."));
        tenant.requireSameCompany(user.getEntreprise());
        return user;
    }

    private ProjectResponse toProject(Project p) {
        List<Tache> all = tasks.findByProjetId(p.getId());
        long done = all.stream().filter(t -> t.getStatut() == StatutTache.FAIT).count();
        long doing = all.stream().filter(t -> t.getStatut() == StatutTache.EN_COURS || t.getStatut() == StatutTache.EN_REVISION).count();
        long todo = all.stream().filter(t -> t.getStatut() == StatutTache.A_FAIRE).count();
        long late = all.stream().filter(Tache::isEnRetard).count();
        Map<String, Integer> repartition = new LinkedHashMap<>();
        repartition.put("done", (int) done);
        repartition.put("doing", (int) doing);
        repartition.put("todo", (int) todo);
        repartition.put("late", (int) late);
        String risk = projectIsLate(p) ? "ELEVE"
                : (!all.isEmpty() && late * 100.0 / all.size() >= 40 ? "ELEVE"
                : !all.isEmpty() && late * 100.0 / all.size() >= 15 ? "MOYEN" : "FAIBLE");
        ProjectEquipe teamAssociation = p.getAffectationsEquipe().stream().findFirst().orElse(null);
        Equipe team = teamAssociation == null ? null : teamAssociation.getEquipe();
        User chef = p.getChefProjetId() == null ? null : users.findById(p.getChefProjetId()).orElse(null);
        int delay = p.getDateFin() != null && projectIsLate(p)
                ? (int) java.time.temporal.ChronoUnit.DAYS.between(p.getDateFin(), LocalDate.now()) : 0;
        return new ProjectResponse(p.getId(), p.getTitre(),
                p.getClient() == null ? null : p.getClient().getId(),
                p.getClient() == null ? null : p.getClient().getNom(),
                p.getChefProjetId(), chef == null ? null : chefName(chef),
                team == null ? null : team.getId(), team == null ? null : team.getNomEquipe(),
                projectProgress(p), p.getDateDebut(), p.getDateFin(), p.getStatut(), risk, repartition, delay);
    }

    private String chefName(User u) { return (u.getFirstName() + " " + u.getLastName()).trim(); }

    private UserResponse toUser(User u) {
        String name = chefName(u);
        return new UserResponse(u.getId(), name, u.getEmail(), u.getTelephone(),
                u.getNomPoste(), u.getEquipe() == null ? null : u.getEquipe().getId(),
                u.getEquipe() == null ? null : u.getEquipe().getNomEquipe(),
                u.isActif() ? "Actif" : "Inactif",
                u.getDateEmbauche() == null ? null : new java.sql.Timestamp(u.getDateEmbauche().getTime()).toLocalDateTime().toLocalDate(),
                u.getRole());
    }

    private TaskResponse toTask(Tache t) {
        User assignee = t.getAssignes().stream().findFirst().orElse(null);
        Equipe team = t.getProjet().getAffectationsEquipe().stream()
                .map(a -> a.getEquipe()).findFirst().orElse(null);
        return new TaskResponse(t.getId(), t.getTitre(), t.getProjet().getId(),
                t.getProjet().getTitre(),
                assignee == null ? null : assignee.getId(),
                assignee == null ? null : chefName(assignee),
                team == null ? null : team.getId(), t.getStatut(), t.getPriorite(),
                t.getDateFinPrevue(), t.getCreePar() == null ? null : chefName(t.getCreePar()),
                t.isEnRetard());
    }

    private LeaveResponse toLeave(DemandeConge l) {
        String type = l.getType() == null ? null : l.getType().name();
        return new LeaveResponse(l.getId(), l.getUtilisateur().getId(), chefName(l.getUtilisateur()),
                type, l.getDateDebut(), l.getDateFin(), l.getDureeJours(), l.getMotif(),
                l.getStatut(), l.getCommentaireDecision());
    }

    private ReportResponse toReport(RapportJournalier r) {
        return new ReportResponse(r.getId(), r.getAuteur().getId(), chefName(r.getAuteur()),
                r.getProjet() == null ? null : r.getProjet().getId(),
                r.getProjet() == null ? null : r.getProjet().getTitre(),
                r.getDate(), r.getTachesRealisees(), r.getProblemes(),
                r.getStatutValidation(), r.getCommentaireChef());
    }

    private PresenceResponse toPresence(Presence p) {
        User u = p.getUtilisateur();
        return new PresenceResponse(p.getId(), u.getId(), chefName(u),
                u.getEquipe() == null ? null : u.getEquipe().getId(),
                p.getDate(), p.getHeureArrivee(), p.getStatut());
    }

    private ConversationResponse toConversation(Conversation conversation) {
        List<Message> all = messages.findByConversationIdOrderByDateEnvoiAsc(conversation.getId());
        User current = tenant.currentUser();
        List<MessageResponse> mapped = all.stream().map(m -> new MessageResponse(
                m.getId(), chefName(m.getExpediteur()),
                m.getExpediteur().getId().equals(current.getId()),
                m.getContenu(), m.getDateEnvoi())).toList();
        String preview = mapped.isEmpty() ? "" : mapped.get(mapped.size() - 1).text();
        int unread = (int) all.stream().filter(m -> !m.getExpediteur().getId().equals(current.getId())).count();
        return new ConversationResponse(conversation.getId(),
                conversation.getTitre() == null ? conversation.getEquipe().getNomEquipe() : conversation.getTitre(),
                preview, unread,
                conversation.getParticipants().stream().map(this::chefName).toList(), mapped);
    }

    private <T> PageResponse<T> paged(List<T> all, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = size <= 0 ? 20 : Math.min(size, 100);
        int start = safePage * safeSize;
        int end = Math.min(start + safeSize, all.size());
        List<T> content = start >= all.size() ? List.of() : all.subList(start, end);
        return new PageResponse<>(content, safePage, safeSize, all.size());
    }
}
