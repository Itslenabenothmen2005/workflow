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
public class UserManagementService {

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
    private final MessagingService messagingService;

    @Value("${app.work.late-threshold:08:30}")
    private String lateThreshold;

    public UserManagementService(
            TenantAccessService tenant, ProjectRepository projects, TacheRepository tasks,
            ActiviteRepository activities, EquipeRepository teams, UserRepository users,
            ClientRepository clients, AlerteRepository alerts, DemandeCongeRepository leaves,
            RapportJournalierRepository reports, PresenceRepository presences,
            ReunionRepository meetings, ConversationRepository conversations,
            MessageRepository messages, NotificationRepository notifications,
            ProjectEquipeRepository projectTeams, ProjectEmployeeRepository projectEmployees,
            EquipeRepository equipeRepository, PasswordEncoder passwordEncoder,
            MessagingService messagingService) {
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
        this.messagingService = messagingService;
    }


    public PageResponse<UserResponse> adminUsers(boolean chef, Long teamId, String status, String profile,
                                                  int page, int size) {
        tenant.requireRole(Role.CEO);
        List<User> all = users.findByEntrepriseId(tenant.currentCompany().getId()).stream()
                .filter(u -> chef ? u.getRole() == Role.CHEF : u.getRole() != Role.CHEF)
                .filter(u -> teamId == null || (u.getEquipe() != null && u.getEquipe().getId().equals(teamId)))
                .filter(u -> status == null || status.isBlank()
                        || ("ACTIF".equalsIgnoreCase(status) == u.isActif()))
                .filter(u -> profile == null || profile.isBlank()
                        || (u.getNomPoste() != null && u.getNomPoste().equalsIgnoreCase(profile)))
                .toList();
        return paged(all.stream().map(this::toUser).toList(), page, size);
    }

    public UserResponse createOrUpdateAdminUser(UserUpsertRequest request, Long id) {
        tenant.requireRole(Role.CEO);
        String[] names = request.name() == null ? new String[] {"", ""}
                : request.name().trim().split("\\s+", 2);
        Equipe team = request.teamId() == null ? null
                : teams.findById(request.teamId()).orElseThrow(() -> ApiException.notFound("Equipe introuvable."));
        if (team != null) tenant.requireSameCompany(team.getEntreprise());
        User user = id == null ? new User() : findCompanyUser(id);
        user.setFirstName(names[0]);
        user.setLastName(names.length > 1 ? names[1] : "");
        user.setEmail(request.email());
        user.setUsername(request.email());
        user.setTelephone(request.phone());
        user.setNomPoste(request.profile());
        user.setEquipe(team);
        user.setEntreprise(tenant.currentCompany());
        user.setActif(!"Inactif".equalsIgnoreCase(request.status()));
        user.setRole(request.role());
        if (id == null && user.getPassword() == null)
            user.setPassword(passwordEncoder.encode("ChangeMe@2026"));
        if (user.getDateNaissance() == null)
            user.setDateNaissance(java.sql.Date.valueOf(java.time.LocalDate.of(1995, 1, 1)));
        if (user.getDateEmbauche() == null)
            user.setDateEmbauche(java.sql.Date.valueOf(java.time.LocalDate.now()));
        if (user.getDerniereConnexion() == null)
            user.setDerniereConnexion(java.time.LocalDateTime.now());
        if (user.getAdresse() == null)
            user.setAdresse("Non renseignée");
        if (user.getPhotoProfil() == null)
            user.setPhotoProfil("");
        if (user.getNomPoste() == null)
            user.setNomPoste("Collaborateur");
        if (user.getTelephone() == null)
            user.setTelephone("");
        User saved = users.save(user);
        if (saved.getEquipe() != null) {
            messagingService.ensureTeamConversation(saved.getEquipe());
        }
        return toUser(saved);
    }

    public UserResponse updateUserStatus(Long id, boolean active) {
        tenant.requireRole(Role.CEO);
        User user = findCompanyUser(id);
        user.setActif(active);
        return toUser(users.save(user));
    }

    public ProfileUpsertRequest updateProfile(ProfileUpsertRequest request) {
        User user = tenant.currentUser();
        if (request.name() != null && !request.name().trim().isEmpty()) {
            String[] parts = request.name().trim().split("\\s+", 2);
            user.setFirstName(parts[0]);
            user.setLastName(parts.length > 1 ? parts[1] : "");
        }
        if (request.phone() != null) user.setTelephone(request.phone());
        users.save(user);
        return request;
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
