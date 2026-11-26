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
public class TeamService {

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
    private final PresenceService presenceService;
    private final MessagingService messagingService;

    @Value("${app.work.late-threshold:08:30}")
    private String lateThreshold;

    public TeamService(
            TenantAccessService tenant, ProjectRepository projects, TacheRepository tasks,
            ActiviteRepository activities, EquipeRepository teams, UserRepository users,
            ClientRepository clients, AlerteRepository alerts, DemandeCongeRepository leaves,
            RapportJournalierRepository reports, PresenceRepository presences,
            ReunionRepository meetings, ConversationRepository conversations,
            MessageRepository messages, NotificationRepository notifications,
            ProjectEquipeRepository projectTeams, ProjectEmployeeRepository projectEmployees,
            EquipeRepository equipeRepository, PasswordEncoder passwordEncoder,
            PresenceService presenceService, MessagingService messagingService) {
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
        this.presenceService = presenceService;
        this.messagingService = messagingService;
    }


    public List<TeamResponse> adminTeams() {
        tenant.requireRole(Role.CEO);
        Long companyId = tenant.currentCompany().getId();
        return teams.findByEntrepriseId(companyId).stream().map(t -> {
            User chef = t.getChefEquipe();
            int memberCount = users.findByEntrepriseIdAndEquipeId(companyId, t.getId()).size();
            return new TeamResponse(t.getId(), t.getNomEquipe(), t.getDescription(),
                    t.getCouleur() == null ? "#7c5cff" : t.getCouleur(),
                    chef == null ? null : chef.getId(),
                    chef == null ? null : chefName(chef), memberCount);
        }).toList();
    }

    public TeamResponse createTeam(TeamUpsertRequest request) {
        tenant.requireRole(Role.CEO);
        if (request.name() == null || request.name().isBlank()) {
            throw ApiException.badRequest("Le nom de l'équipe est obligatoire.", Map.of("name", "Le nom de l'équipe est obligatoire."));
        }
        Equipe team = new Equipe();
        team.setNomEquipe(request.name().trim());
        team.setDescription(request.description());
        team.setCouleur(request.color() == null ? "#7c5cff" : request.color());
        team.setEntreprise(tenant.currentCompany());
        if (request.chefId() != null) {
            User chef = findCompanyUser(request.chefId());
            if (chef.getRole() != Role.CHEF) {
                chef.setRole(Role.CHEF);
                users.save(chef);
            }
            team.setChefEquipe(chef);
        }
        team = teams.save(team);
        if (team.getChefEquipe() != null) {
            User chef = team.getChefEquipe();
            chef.setEquipe(team);
            users.save(chef);
        }
        messagingService.ensureTeamConversation(team);
        return new TeamResponse(team.getId(), team.getNomEquipe(), team.getDescription(),
                team.getCouleur(), team.getChefEquipe() == null ? null : team.getChefEquipe().getId(),
                team.getChefEquipe() == null ? null : chefName(team.getChefEquipe()), 0);
    }

    @Transactional
    public List<TeamMemberResponse> chefTeamMembers() {
        tenant.requireRole(Role.CHEF);
        Equipe team = chefTeam();
        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();
        presenceService.evaluateTeamAttendance(team, today, now);
        List<ProjetEmployee> companyAssignments = projectEmployees.findByProjetEntrepriseId(tenant.currentCompany().getId());
        return users.findByEntrepriseIdAndEquipeId(tenant.currentCompany().getId(), team.getId()).stream()
                .map(u -> {
                    var presenceOpt = presences.findByUtilisateurIdAndDate(u.getId(), today);
                    boolean onLeave = presenceService.isEmployeeOnValidatedLeave(u.getId(), today);
                    String status = presenceService.resolveMemberDisplayStatus(u, now, presenceOpt, onLeave);
                    int projectCount = (int) companyAssignments.stream()
                            .filter(a -> a.getUtilisateur().getId().equals(u.getId())).count();
                    return new TeamMemberResponse(u.getId(), chefName(u), u.getEmail(),
                            u.getNomPoste(), 35 + (u.getId().intValue() % 40), projectCount, status);
                })
                .toList();
    }

    public List<LeaveResponse> chefLeaves() {
        tenant.requireRole(Role.CHEF);
        Equipe team = chefTeam();
        return leaves.findByUtilisateurEntrepriseId(tenant.currentCompany().getId()).stream()
                .filter(l -> l.getUtilisateur().getEquipe() != null
                        && l.getUtilisateur().getEquipe().getId().equals(team.getId()))
                .map(this::toLeave).toList();
    }

    @Transactional
    public List<PresenceResponse> chefPresences() {
        tenant.requireRole(Role.CHEF);
        Equipe team = chefTeam();
        presenceService.evaluateTeamAttendance(team, LocalDate.now(), LocalTime.now());
        return presences.findByUtilisateurEntrepriseId(tenant.currentCompany().getId()).stream()
                .filter(p -> p.getUtilisateur().getEquipe() != null
                        && p.getUtilisateur().getEquipe().getId().equals(team.getId()))
                .map(this::toPresence).toList();
    }

    public List<MeetingResponse> meetingResponses(List<Reunion> source) {
        return source.stream().map(m -> new MeetingResponse(
                m.getId(), m.getTitre(), m.getDescription(), m.getDate(), m.getHeure(),
                m.getDureeMinutes(), m.getLieu(),
                m.getProjet() == null ? null : m.getProjet().getId(),
                m.getParticipants().stream().map(User::getId).toList(),
                m.getParticipants().stream().map(this::chefName).toList())).toList();
    }

    public List<MeetingResponse> chefMeetings() {
        tenant.requireRole(Role.CHEF);
        return meetingResponses(meetings.findByTeamId(chefTeam().getId()));
    }

    public List<LeaveResponse> employeeLeaves() {
        User employee = tenant.currentUser();
        return leaves.findByUtilisateurId(employee.getId()).stream().map(this::toLeave).toList();
    }

    public List<MeetingResponse> employeeMeetings() {
        return meetingResponses(meetings.findByParticipantId(tenant.currentUser().getId()));
    }

    public LeaveResponse submitLeave(LeaveUpsertRequest request) {
        User employee = tenant.currentUser();
        LocalDate start = request.start();
        LocalDate end = request.end();
        if (start == null || end == null || end.isBefore(start))
            throw ApiException.badRequest("Les dates du congé sont invalides.", Map.of("dateFin", "La date de fin doit être postérieure ou égale à la date de début."));
        boolean overlap = leaves.findByUtilisateurId(employee.getId()).stream()
                .filter(l -> l.getStatut() == StatutConge.VALIDE)
                .anyMatch(l -> !l.getDateFin().isBefore(start) && !l.getDateDebut().isAfter(end));
        if (overlap) throw ApiException.conflict("Ce congé chevauche une demande validée.", Map.of("dates", "La période chevauche un congé validé."));
        DemandeConge leave = new DemandeConge();
        leave.setUtilisateur(employee);
        leave.setType(TypeConge.valueOf(request.type()));
        leave.setDateDebut(start);
        leave.setDateFin(end);
        leave.setMotif(request.reason());
        leave.setStatut(StatutConge.EN_ATTENTE);
        leave = leaves.save(leave);
        if (employee.getEquipe() != null && employee.getEquipe().getChefEquipe() != null)
            createNotification(employee.getEquipe().getChefEquipe(), TypeNotification.CONGE,
                    NiveauNotification.WARNING, "Nouvelle demande de congé",
                    employee.getFirstName() + " " + employee.getLastName() + " a soumis une demande.");
        return toLeave(leave);
    }

    public LeaveResponse decideLeave(Long id, boolean validate, LeaveDecisionRequest request) {
        tenant.requireRole(Role.CHEF);
        DemandeConge leave = leaves.findById(id).orElseThrow(() -> ApiException.notFound("Demande introuvable."));
        if (leave.getUtilisateur().getEquipe() == null
                || leave.getUtilisateur().getEquipe().getId().compareTo(chefTeam().getId()) != 0)
            throw ApiException.forbidden("Cette demande appartient à une autre équipe.");
        leave.setStatut(validate ? StatutConge.VALIDE : StatutConge.REFUSE);
        leave.setCommentaireDecision(request.commentaire());
        leave = leaves.save(leave);
        return toLeave(leave);
    }

    @Transactional
    public PresenceResponse pointer(LocalTime time) {
        User employee = tenant.currentUser();
        return presenceService.recordCheckIn(employee, LocalDate.now(), time);
    }

    public List<PresenceResponse> ownPresences() {
        return presences.findByUtilisateurIdOrderByDateDesc(tenant.currentUser().getId()).stream()
                .map(this::toPresence).toList();
    }

    public Reunion createMeeting(ApiDtos.MeetingUpsertRequest request) {
        User organizer = tenant.currentUser();
        if (organizer.getRole() != Role.CHEF) throw ApiException.forbidden("Seul un chef peut planifier une réunion.");
        Reunion meeting = new Reunion();
        meeting.setTitre(request.title());
        meeting.setDescription(request.description());
        meeting.setDate(request.date());
        meeting.setHeure(request.time());
        meeting.setDureeMinutes(request.duration());
        meeting.setLieu(request.location());
        meeting.setOrganisateur(organizer);
        if (request.projectId() != null) meeting.setProjet(projects.findById(request.projectId())
                .orElseThrow(() -> ApiException.notFound("Projet introuvable.")));
        if (request.participantIds() != null) meeting.setParticipants(users.findAllById(request.participantIds()));
        meeting = meetings.save(meeting);
        for (User participant : meeting.getParticipants()) createNotification(participant,
                TypeNotification.REUNION, NiveauNotification.INFO, "Réunion planifiée",
                meeting.getTitre());
        return meeting;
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
