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
public class TaskService {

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

    public TaskService(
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


    public PageResponse<TaskResponse> chefTasks(int page, int size) {
        tenant.requireRole(Role.CHEF);
        Equipe team = chefTeam();
        List<TaskResponse> result = tasks.findByProjetEntrepriseId(tenant.currentCompany().getId()).stream()
                .filter(t -> t.getProjet().getAffectationsEquipe().stream()
                        .anyMatch(a -> a.getEquipe().getId().equals(team.getId())))
                .map(this::toTask).toList();
        return paged(result, page, size);
    }

    public TaskResponse createChefTask(TaskUpsertRequest request) {
        tenant.requireRole(Role.CHEF);
        Project project = projects.findById(request.projectId())
                .orElseThrow(() -> ApiException.notFound("Projet introuvable."));
        assertChefProject(project);
        Tache task = new Tache();
        task.setTitre(request.title());
        task.setDescription(request.description());
        task.setProjet(project);
        task.setDateFinPrevue(request.dueDate());
        task.setStatut(request.status() == null ? StatutTache.A_FAIRE : request.status());
        task.setPriorite(request.priority() == null ? PrioriteTache.MOYENNE : request.priority());
        task.setCreePar(tenant.currentUser());
        if (request.assigneeId() != null) {
            User assignee = users.findById(request.assigneeId())
                    .orElseThrow(() -> ApiException.notFound("Employé introuvable."));
            tenant.requireSameCompany(assignee.getEntreprise());
            task.setAssignes(List.of(assignee));
        }
        return toTask(tasks.save(task));
    }

    public List<TaskResponse> employeeTasks() {
        User employee = tenant.currentUser();
        return tasks.findByAssignesIdAndProjetEntrepriseId(
                employee.getId(), tenant.currentCompany().getId()).stream()
                .map(this::toTask).toList();
    }

    public TaskResponse employeeUpdateTaskStatus(Long id, StatutTache status) {
        User employee = tenant.currentUser();
        Tache task = tasks.findById(id).orElseThrow(() -> ApiException.notFound("Tache introuvable."));
        boolean assigned = task.getAssignes().stream()
                .anyMatch(u -> u.getId().equals(employee.getId()));
        if (!assigned) throw ApiException.forbidden("Cette tâche ne vous est pas assignée.");
        tenant.requireSameCompany(task.getProjet().getEntreprise());
        task.setStatut(status);
        if (status == StatutTache.FAIT)
            task.setTempsPasse(Math.max(task.getTempsPasse(), task.getTempsEstime()));
        task = tasks.save(task);
        recalculateProject(task.getProjet());
        return toTask(task);
    }

    public TaskResponse updateTaskStatus(Long id, StatutTache status) {
        User current = tenant.currentUser();
        Tache task = tasks.findById(id).orElseThrow(() -> ApiException.notFound("Tache introuvable."));
        assertChefProject(task.getProjet());
        task.setStatut(status);
        if (status == StatutTache.FAIT) task.setTempsPasse(Math.max(task.getTempsPasse(), task.getTempsEstime()));
        task = tasks.save(task);
        recalculateProject(task.getProjet());
        return toTask(task);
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
