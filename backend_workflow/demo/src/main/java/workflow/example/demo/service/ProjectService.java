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
import workflow.example.demo.mapper.AvisClientMapper;
import workflow.example.demo.mapper.ProjetEmployeeMapper;
import workflow.example.demo.mapper.ProjetEquipeMapper;
import workflow.example.demo.mapper.ProjetMapper;
import workflow.example.demo.mapper.ProjetResponseMapper;
import workflow.example.demo.model.dto.acteurNum1.AjoutProjetRequest;
import workflow.example.demo.model.dto.acteurNum2.ProjetResponse;
import workflow.example.demo.model.dto.acteurNum2.UpdateProjectRequest;
import workflow.example.demo.model.security.TenantAccessService;
import workflow.example.demo.repository.*;

@Service
public class ProjectService {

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
    private final ProjetMapper projetMapper;
    private final ProjetEquipeMapper projetEquipeMapper;
    private final ProjetEmployeeMapper projetEmployeeMapper;
    private final AvisClientMapper avisClientMapper;
    private final ProjetResponseMapper projetResponseMapper;
    private final AvisClientRepository avisClientRepository;

    @Value("${app.work.late-threshold:09:00}")
    private String lateThreshold;

    public ProjectService(
            TenantAccessService tenant, ProjectRepository projects, TacheRepository tasks,
            ActiviteRepository activities, EquipeRepository teams, UserRepository users,
            ClientRepository clients, AlerteRepository alerts, DemandeCongeRepository leaves,
            RapportJournalierRepository reports, PresenceRepository presences,
            ReunionRepository meetings, ConversationRepository conversations,
            MessageRepository messages, NotificationRepository notifications,
            ProjectEquipeRepository projectTeams, ProjectEmployeeRepository projectEmployees,
            EquipeRepository equipeRepository, PasswordEncoder passwordEncoder,
            ProjetMapper projetMapper, ProjetEquipeMapper projetEquipeMapper,
            ProjetEmployeeMapper projetEmployeeMapper, AvisClientMapper avisClientMapper,
            ProjetResponseMapper projetResponseMapper, AvisClientRepository avisClientRepository) {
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
        this.projetMapper = projetMapper;
        this.projetEquipeMapper = projetEquipeMapper;
        this.projetEmployeeMapper = projetEmployeeMapper;
        this.avisClientMapper = avisClientMapper;
        this.projetResponseMapper = projetResponseMapper;
        this.avisClientRepository = avisClientRepository;
    }


    public PageResponse<ProjectResponse> ceoProjects(int page, int size) {
        tenant.requireRole(Role.CEO);
        return paged(projects.findByEntrepriseId(tenant.currentCompany().getId()).stream()
                .map(this::toProject).toList(), page, size);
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

    public ProjectResponse changeProjectStatus(Long id, StatutProjet status) {
        tenant.requireRole(Role.CEO);
        Project project = projects.findById(id).orElseThrow(() -> ApiException.notFound("Projet introuvable."));
        tenant.requireSameCompany(project.getEntreprise());
        project.setStatut(status);
        return toProject(projects.save(project));
    }

    public ProjectResponse archiveProject(Long id, boolean archived) {
        tenant.requireRole(Role.CEO);
        Project project = projects.findById(id).orElseThrow(() -> ApiException.notFound("Projet introuvable."));
        tenant.requireSameCompany(project.getEntreprise());
        project.setEstArchive(archived);
        return toProject(projects.save(project));
    }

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

    public ProjetResponse addProjet(AjoutProjetRequest request) {
        Project projet = projetMapper.mapToEntity(request);
        Project savedProjet = projectRepositoryForCrud().save(projet);
        if (request.getEquipeIds() != null) {
            request.getEquipeIds().forEach(equipeId -> {
                Equipe equipe = equipeRepository.findById(equipeId)
                        .orElseThrow(() -> ApiException.notFound("Équipe introuvable."));
                User assignePar = users.findById(request.getAssigneParId())
                        .orElseThrow(() -> ApiException.notFound("Utilisateur assignant introuvable."));
                ProjectEquipe projectEquipe = projetEquipeMapper.mapToEntity(savedProjet, equipe, assignePar);
                projectTeams.save(projectEquipe);
                savedProjet.getAffectationsEquipe().add(projectEquipe);
            });
        }
        if (request.getEmployeesIds() != null) {
            request.getEmployeesIds().forEach(userId -> {
                User utilisateur = users.findById(userId)
                        .orElseThrow(() -> ApiException.notFound("Utilisateur à affecter introuvable."));
                User assignePar = users.findById(request.getAssigneParId())
                        .orElseThrow(() -> ApiException.notFound("Utilisateur assignant introuvable."));
                ProjetEmployee projectEmployee = projetEmployeeMapper.mapToEntity(savedProjet, utilisateur, assignePar);
                projectEmployees.save(projectEmployee);
                savedProjet.getAffectationsEmployes().add(projectEmployee);
            });
        }
        return projetResponseMapper.mapToResponse(savedProjet);
    }

    public ProjetResponse updateProjet(Long projetId, UpdateProjectRequest request) {
        Project projet = projectRepositoryForCrud().findById(projetId)
                .orElseThrow(() -> ApiException.notFound("Projet introuvable."));
        projetMapper.updateEntityFromRequest(projet, request);
        AvisClient avisClient = avisClientMapper.mapToEntity(request, projet);
        if (avisClient != null) avisClientRepository.save(avisClient);
        return projetResponseMapper.mapToResponse(projectRepositoryForCrud().save(projet));
    }

    public StatutProjet[] getListeStatuts() {
        return StatutProjet.values();
    }

    public ProjetResponse changeStatutProjet(Long projetId, StatutProjet nouveauStatut) {
        Project projet = projectRepositoryForCrud().findById(projetId)
                .orElseThrow(() -> ApiException.notFound("Projet introuvable."));
        projet.setStatut(nouveauStatut);
        return projetResponseMapper.mapToResponse(projectRepositoryForCrud().save(projet));
    }

    private ProjectRepository projectRepositoryForCrud() {
        return projects;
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
