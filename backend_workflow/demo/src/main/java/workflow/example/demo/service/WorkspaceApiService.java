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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import workflow.example.demo.exception.ApiException;
import workflow.example.demo.model.dto.api.ApiDtos;
import workflow.example.demo.model.dto.api.ApiDtos.*;
import workflow.example.demo.model.entity.*;
import workflow.example.demo.model.security.TenantAccessService;
import workflow.example.demo.repository.*;

@Service
public class WorkspaceApiService {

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

    public WorkspaceApiService(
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

    @Transactional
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
        return toUser(users.save(user));
    }

    @Transactional
    public UserResponse updateUserStatus(Long id, boolean active) {
        tenant.requireRole(Role.CEO);
        User user = findCompanyUser(id);
        user.setActif(active);
        return toUser(users.save(user));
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

    @Transactional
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
        return new TeamResponse(team.getId(), team.getNomEquipe(), team.getDescription(),
                team.getCouleur(), team.getChefEquipe() == null ? null : team.getChefEquipe().getId(),
                team.getChefEquipe() == null ? null : chefName(team.getChefEquipe()), 0);
    }

    public List<ClientResponse> adminClients() {
        tenant.requireRole(Role.CEO);
        return clients.findByEntrepriseId(tenant.currentCompany().getId()).stream()
                .map(c -> new ClientResponse(c.getId(), c.getNom(), c.getSecteur(), c.getVille()))
                .toList();
    }

    @Transactional
    public ClientResponse createClient(ClientUpsertRequest request) {
        tenant.requireRole(Role.CEO);
        if (request.name() == null || request.name().isBlank()) {
            throw ApiException.badRequest("Le nom du client est obligatoire.", Map.of());
        }
        Client client = new Client();
        client.setNom(request.name().trim());
        client.setSecteur(request.sector());
        client.setVille(request.city());
        client.setEntreprise(tenant.currentCompany());
        client = clients.save(client);
        return new ClientResponse(client.getId(), client.getNom(), client.getSecteur(), client.getVille());
    }

    public PageResponse<ProjectResponse> ceoProjects(int page, int size) {
        tenant.requireRole(Role.CEO);
        return paged(projects.findByEntrepriseId(tenant.currentCompany().getId()).stream()
                .map(this::toProject).toList(), page, size);
    }

    @Transactional
    public ProjectResponse changeProjectStatus(Long id, StatutProjet status) {
        tenant.requireRole(Role.CEO);
        Project project = projects.findById(id).orElseThrow(() -> ApiException.notFound("Projet introuvable."));
        tenant.requireSameCompany(project.getEntreprise());
        project.setStatut(status);
        return toProject(projects.save(project));
    }

    @Transactional
    public ProjectResponse archiveProject(Long id, boolean archived) {
        tenant.requireRole(Role.CEO);
        Project project = projects.findById(id).orElseThrow(() -> ApiException.notFound("Projet introuvable."));
        tenant.requireSameCompany(project.getEntreprise());
        project.setEstArchive(archived);
        return toProject(projects.save(project));
    }

    @Transactional
    public ProjectResponse createProject(ProjectUpsertRequest request) {
        tenant.requireRole(Role.CEO);
        Client client = request.clientId() == null ? null : clients.findById(request.clientId())
                .orElseThrow(() -> ApiException.notFound("Client introuvable."));
        tenant.requireSameCompany(client == null ? tenant.currentCompany() : client.getEntreprise());
        Project project = new Project();
        project.setTitre(request.name());
        project.setDescription(request.description());
        project.setClient(client);
        project.setEntreprise(tenant.currentCompany());
        project.setChefProjetId(request.chefId());
        project.setProgression(request.progress());
        project.setDateDebut(request.start());
        project.setDateFin(request.end());
        project.setStatut(request.status());
        project.setNiveauRisque(request.risk() == null ? null : NiveauRisqueProjet.valueOf(request.risk()));
        project = projects.save(project);
        if (request.teamIds() != null) for (Long teamId : request.teamIds()) {
            Equipe team = teams.findById(teamId).orElseThrow(() -> ApiException.notFound("Equipe introuvable."));
            tenant.requireSameCompany(team.getEntreprise());
            ProjectEquipe association = new ProjectEquipe();
            association.setProjet(project);
            association.setEquipe(team);
            association.setAssignePar(tenant.currentUser());
            projectTeams.save(association);
        }
        return toProject(project);
    }

    public PageResponse<AlertResponse> ceoAlerts(int page, int size) {
        tenant.requireRole(Role.CEO);
        return paged(alerts.findByEntrepriseIdAndArchiveeFalseOrderByDateCreationDesc(
                tenant.currentCompany().getId()).stream().map(a -> new AlertResponse(
                        a.getId(), a.getNiveau(), a.getType(), a.getTitre(), a.getDescription(),
                        a.getProjet() == null ? null : a.getProjet().getId(),
                        a.getDateCreation(), a.isLue(), a.isArchivee())).toList(), page, size);
    }

    @Transactional
    public AlertResponse setAlert(Long id, boolean read, boolean archived) {
        tenant.requireRole(Role.CEO);
        Alerte alert = alerts.findById(id).orElseThrow(() -> ApiException.notFound("Alerte introuvable."));
        tenant.requireSameCompany(alert.getEntreprise());
        if (read) alert.setLue(true);
        if (archived) alert.setArchivee(true);
        alert = alerts.save(alert);
        return new AlertResponse(alert.getId(), alert.getNiveau(), alert.getType(),
                alert.getTitre(), alert.getDescription(),
                alert.getProjet() == null ? null : alert.getProjet().getId(),
                alert.getDateCreation(), alert.isLue(), alert.isArchivee());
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

    @Transactional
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

    public List<TeamMemberResponse> chefTeamMembers() {
        tenant.requireRole(Role.CHEF);
        Equipe team = chefTeam();
        return users.findByEntrepriseIdAndEquipeId(tenant.currentCompany().getId(), team.getId()).stream()
                .map(u -> new TeamMemberResponse(u.getId(), chefName(u), u.getEmail(),
                        u.getNomPoste(), 35 + (u.getId().intValue() % 40),
                        (int) projectEmployees.findByProjetEntrepriseId(tenant.currentCompany().getId()).stream()
                                .filter(a -> a.getUtilisateur().getId().equals(u.getId())).count(),
                        u.isActif() ? "Actif" : "Inactif"))
                .toList();
    }

    public List<ProjectResponse> chefProjects() {
        tenant.requireRole(Role.CHEF);
        Equipe team = chefTeam();
        return projects.findByEntrepriseAndEquipe(tenant.currentCompany().getId(), team.getId()).stream()
                .map(this::toProject).toList();
    }

    public ProjectResponse chefProject(Long id) {
        tenant.requireRole(Role.CHEF);
        Project project = projects.findById(id).orElseThrow(() -> ApiException.notFound("Projet introuvable."));
        assertChefProject(project);
        return toProject(project);
    }

    public List<LeaveResponse> chefLeaves() {
        tenant.requireRole(Role.CHEF);
        Equipe team = chefTeam();
        return leaves.findByUtilisateurEntrepriseId(tenant.currentCompany().getId()).stream()
                .filter(l -> l.getUtilisateur().getEquipe() != null
                        && l.getUtilisateur().getEquipe().getId().equals(team.getId()))
                .map(this::toLeave).toList();
    }

    public List<ReportResponse> chefReports() {
        tenant.requireRole(Role.CHEF);
        Equipe team = chefTeam();
        return reports.findByAuteurEntrepriseId(tenant.currentCompany().getId()).stream()
                .filter(r -> r.getAuteur().getEquipe() != null
                        && r.getAuteur().getEquipe().getId().equals(team.getId()))
                .map(this::toReport).toList();
    }

    public List<PresenceResponse> chefPresences() {
        tenant.requireRole(Role.CHEF);
        Equipe team = chefTeam();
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

    public List<ProjectResponse> employeeProjects() {
        User employee = tenant.currentUser();
        List<Project> own = projects.findByEntrepriseId(tenant.currentCompany().getId()).stream()
                .filter(p -> p.getAffectationsEmployes().stream()
                        .anyMatch(a -> a.getUtilisateur().getId().equals(employee.getId()))
                        || tasks.findByAssignesIdAndProjetEntrepriseId(employee.getId(),
                                tenant.currentCompany().getId()).stream()
                                .anyMatch(t -> t.getProjet().getId().equals(p.getId())))
                .toList();
        return own.stream().map(this::toProject).toList();
    }

    public ProjectResponse employeeProject(Long id) {
        Project project = projects.findById(id).orElseThrow(() -> ApiException.notFound("Projet introuvable."));
        tenant.requireSameCompany(project.getEntreprise());
        User employee = tenant.currentUser();
        boolean allowed = project.getAffectationsEmployes().stream()
                .anyMatch(a -> a.getUtilisateur().getId().equals(employee.getId()))
                || tasks.findByAssignesId(employee.getId()).stream()
                .anyMatch(t -> t.getProjet().getId().equals(project.getId()));
        if (!allowed) throw ApiException.forbidden("Ce projet ne vous est pas associé.");
        return toProject(project);
    }

    public List<TaskResponse> employeeTasks() {
        User employee = tenant.currentUser();
        return tasks.findByAssignesIdAndProjetEntrepriseId(
                employee.getId(), tenant.currentCompany().getId()).stream()
                .map(this::toTask).toList();
    }

    @Transactional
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

    public List<LeaveResponse> employeeLeaves() {
        User employee = tenant.currentUser();
        return leaves.findByUtilisateurId(employee.getId()).stream().map(this::toLeave).toList();
    }

    public List<ReportResponse> employeeReports() {
        User employee = tenant.currentUser();
        return reports.findByAuteurId(employee.getId()).stream().map(this::toReport).toList();
    }

    public List<MeetingResponse> employeeMeetings() {
        return meetingResponses(meetings.findByParticipantId(tenant.currentUser().getId()));
    }

    public List<ConversationResponse> employeeConversations() {
        User employee = tenant.currentUser();
        Equipe team = employee.getEquipe();
        List<Conversation> source = team == null
                ? List.of()
                : conversations.findByEquipeId(team.getId());
        return source.stream().map(this::toConversation).toList();
    }

    @Transactional
    public MessageResponse sendEmployeeMessage(Long conversationId, MessageUpsertRequest request) {
        User employee = tenant.currentUser();
        Conversation conversation = conversations.findById(conversationId)
                .orElseThrow(() -> ApiException.notFound("Conversation introuvable."));
        if (conversation.getEquipe() == null
                || employee.getEquipe() == null
                || !conversation.getEquipe().getId().equals(employee.getEquipe().getId()))
            throw ApiException.forbidden("Cette conversation appartient à une autre équipe.");
        Message message = new Message();
        message.setConversation(conversation);
        message.setExpediteur(employee);
        message.setContenu(request.text());
        message.setDateEnvoi(LocalDateTime.now());
        message = messages.save(message);
        return new MessageResponse(message.getId(), chefName(employee),
                true, message.getContenu(), message.getDateEnvoi());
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

    @Transactional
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

    @Transactional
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

    @Transactional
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
    public ReportResponse submitReport(ReportUpsertRequest request) {
        User author = tenant.currentUser();
        boolean duplicate = reports.findByAuteurId(author.getId()).stream().anyMatch(r ->
                r.getProjet() != null && r.getProjet().getId().equals(request.projectId())
                        && r.getDate().equals(request.date()));
        if (duplicate) throw ApiException.conflict("Un rapport existe déjà pour ce projet et cette date.",
                Map.of("report", "Rapport déjà soumis."));
        Project project = projects.findById(request.projectId()).orElseThrow(() -> ApiException.notFound("Projet introuvable."));
        tenant.requireSameCompany(project.getEntreprise());
        RapportJournalier report = new RapportJournalier();
        report.setAuteur(author);
        report.setProjet(project);
        report.setDate(request.date());
        report.setTachesRealisees(request.tasks() == null ? List.of() : request.tasks());
        report.setProblemes(request.problems() == null ? List.of() : request.problems());
        report.setStatutValidation(StatutRapport.A_VALIDER);
        report = reports.save(report);
        if (author.getEquipe() != null && author.getEquipe().getChefEquipe() != null)
            createNotification(author.getEquipe().getChefEquipe(), TypeNotification.RAPPORT,
                    NiveauNotification.INFO, "Rapport à valider",
                    author.getFirstName() + " a soumis un rapport.");
        return toReport(report);
    }

    @Transactional
    public ReportResponse decideReport(Long id, boolean validate, ReportDecisionRequest request) {
        tenant.requireRole(Role.CHEF);
        RapportJournalier report = reports.findById(id).orElseThrow(() -> ApiException.notFound("Rapport introuvable."));
        Equipe team = report.getAuteur().getEquipe();
        if (team == null || !team.getId().equals(chefTeam().getId()))
            throw ApiException.forbidden("Ce rapport appartient à une autre équipe.");
        report.setStatutValidation(validate ? StatutRapport.VALIDE : StatutRapport.REFUSE);
        report.setCommentaireChef(request.commentaire());
        report = reports.save(report);
        return toReport(report);
    }

    @Transactional
    public PresenceResponse pointer(LocalTime time) {
        User employee = tenant.currentUser();
        LocalDate today = LocalDate.now();
        Presence presence = presences.findByUtilisateurIdAndDate(employee.getId(), today).orElse(new Presence());
        presence.setUtilisateur(employee);
        presence.setDate(today);
        presence.setHeureArrivee(time);
        LocalTime limit = LocalTime.parse(lateThreshold);
        presence.setStatut(time != null && time.isAfter(limit) ? StatutPresence.RETARD : StatutPresence.PRESENT);
        presence = presences.save(presence);
        return toPresence(presence);
    }

    public List<PresenceResponse> ownPresences() {
        return presences.findByUtilisateurIdOrderByDateDesc(tenant.currentUser().getId()).stream()
                .map(this::toPresence).toList();
    }

    @Transactional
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

    public List<NotificationResponse> ownNotifications() {
        return notifications.findByDestinataireIdOrderByDateCreationDesc(tenant.currentUser().getId()).stream()
                .map(n -> new NotificationResponse(n.getId(), n.getType(), n.getNiveau(), n.getTitre(),
                        n.getContenu(), n.getDateCreation(), n.isEstLue())).toList();
    }

    @Transactional
    public void markNotificationRead(Long id) {
        Notification notification = notifications.findById(id).orElseThrow(() -> ApiException.notFound("Notification introuvable."));
        if (!notification.getDestinataire().getId().equals(tenant.currentUser().getId()))
            throw ApiException.forbidden("Cette notification appartient à un autre utilisateur.");
        notification.setEstLue(true);
        notifications.save(notification);
    }

    @Transactional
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

    private <T> PageResponse<T> paged(List<T> all, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = size <= 0 ? 20 : Math.min(size, 100);
        int start = safePage * safeSize;
        int end = Math.min(start + safeSize, all.size());
        List<T> content = start >= all.size() ? List.of() : all.subList(start, end);
        return new PageResponse<>(content, safePage, safeSize, all.size());
    }
}
