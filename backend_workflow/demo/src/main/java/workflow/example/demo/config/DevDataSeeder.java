package workflow.example.demo.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import workflow.example.demo.model.entity.Client;
import workflow.example.demo.model.entity.Conversation;
import workflow.example.demo.model.entity.DemandeConge;
import workflow.example.demo.model.entity.Entreprise;
import workflow.example.demo.model.entity.Equipe;
import workflow.example.demo.model.entity.Message;
import workflow.example.demo.model.entity.NiveauRisqueProjet;
import workflow.example.demo.model.entity.Presence;
import workflow.example.demo.model.entity.PrioriteTache;
import workflow.example.demo.model.entity.Project;
import workflow.example.demo.model.entity.ProjectEquipe;
import workflow.example.demo.model.entity.ProjetEmployee;
import workflow.example.demo.model.entity.RapportJournalier;
import workflow.example.demo.model.entity.Reunion;
import workflow.example.demo.model.entity.Role;
import workflow.example.demo.model.entity.SecteurActivitee;
import workflow.example.demo.model.entity.StatutConge;
import workflow.example.demo.model.entity.StatutPresence;
import workflow.example.demo.model.entity.StatutProjet;
import workflow.example.demo.model.entity.StatutRapport;
import workflow.example.demo.model.entity.StatutTache;
import workflow.example.demo.model.entity.Tache;
import workflow.example.demo.model.entity.TypeConge;
import workflow.example.demo.model.entity.TypeConversation;
import workflow.example.demo.model.entity.User;
import workflow.example.demo.repository.ClientRepository;
import workflow.example.demo.repository.ConversationRepository;
import workflow.example.demo.repository.DemandeCongeRepository;
import workflow.example.demo.repository.EntrepriseRepository;
import workflow.example.demo.repository.EquipeRepository;
import workflow.example.demo.repository.MessageRepository;
import workflow.example.demo.repository.PresenceRepository;
import workflow.example.demo.repository.ProjectEmployeeRepository;
import workflow.example.demo.repository.ProjectEquipeRepository;
import workflow.example.demo.repository.ProjectRepository;
import workflow.example.demo.repository.RapportJournalierRepository;
import workflow.example.demo.repository.ReunionRepository;
import workflow.example.demo.repository.TacheRepository;
import workflow.example.demo.repository.UserRepository;

@Component
@Profile("dev")
public class DevDataSeeder implements CommandLineRunner {

    private final EntrepriseRepository entrepriseRepository;
    private final UserRepository userRepository;
    private final EquipeRepository equipeRepository;
    private final ClientRepository clientRepository;
    private final ProjectRepository projectRepository;
    private final ProjectEquipeRepository projectEquipeRepository;
    private final ProjectEmployeeRepository projectEmployeeRepository;
    private final TacheRepository tacheRepository;
    private final DemandeCongeRepository demandeCongeRepository;
    private final RapportJournalierRepository rapportJournalierRepository;
    private final PresenceRepository presenceRepository;
    private final ReunionRepository reunionRepository;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final PasswordEncoder passwordEncoder;

    public DevDataSeeder(
            EntrepriseRepository entrepriseRepository,
            UserRepository userRepository,
            EquipeRepository equipeRepository,
            ClientRepository clientRepository,
            ProjectRepository projectRepository,
            ProjectEquipeRepository projectEquipeRepository,
            ProjectEmployeeRepository projectEmployeeRepository,
            TacheRepository tacheRepository,
            DemandeCongeRepository demandeCongeRepository,
            RapportJournalierRepository rapportJournalierRepository,
            PresenceRepository presenceRepository,
            ReunionRepository reunionRepository,
            ConversationRepository conversationRepository,
            MessageRepository messageRepository,
            PasswordEncoder passwordEncoder) {
        this.entrepriseRepository = entrepriseRepository;
        this.userRepository = userRepository;
        this.equipeRepository = equipeRepository;
        this.clientRepository = clientRepository;
        this.projectRepository = projectRepository;
        this.projectEquipeRepository = projectEquipeRepository;
        this.projectEmployeeRepository = projectEmployeeRepository;
        this.tacheRepository = tacheRepository;
        this.demandeCongeRepository = demandeCongeRepository;
        this.rapportJournalierRepository = rapportJournalierRepository;
        this.presenceRepository = presenceRepository;
        this.reunionRepository = reunionRepository;
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (entrepriseRepository.findFirstByNom("Atlas Numérique").isPresent()) {
            return;
        }

        LocalDate today = LocalDate.now();
        Entreprise company = entrepriseRepository.findFirstByNom("Atlas Numérique")
                .orElseGet(() -> {
                    Entreprise ent = new Entreprise();
                    ent.setNom("Atlas Numérique");
                    ent.setSecteurActivitee(SecteurActivitee.INFORMATIQUE);
                    ent.setDateCreation(today);
                    return entrepriseRepository.save(ent);
                });

        User ceo = createUser("ceo@atlas-numerique.tn", "Yassine", "Belhadj",
                "AtlasCeo@2026", Role.CEO, company, null, "CEO");
        User chefOne = createUser("amine.trabelsi@atlas-numerique.tn", "Amine", "Trabelsi",
                "AtlasChef@2026", Role.CHEF, company, null, "Chef d'équipe");
        User chefTwo = createUser("sarra.benyoussef@atlas-numerique.tn", "Sarra", "Ben Youssef",
                "AtlasChef@2026", Role.CHEF, company, null, "Chef d'équipe");

        Equipe alpha = createTeam("Alpha", "#8b6cff", company, chefOne);
        Equipe atlas = createTeam("Atlas", "#4cc9f0", company, chefTwo);
        chefOne.setEquipe(alpha);
        chefTwo.setEquipe(atlas);
        userRepository.saveAll(List.of(chefOne, chefTwo));

        User[] employees = {
                createUser("yasmine.kefi@atlas-numerique.tn", "Yasmine", "Kefi",
                        "AtlasEmploye@2026", Role.EMPLOYEE, company, alpha, "Salarié"),
                createUser("oussama.benamor@atlas-numerique.tn", "Oussama", "Ben Amor",
                        "AtlasEmploye@2026", Role.EMPLOYEE, company, alpha, "Salarié"),
                createUser("aymen.khelifi@atlas-numerique.tn", "Aymen", "Khelifi",
                        "AtlasEmploye@2026", Role.STAGIAIRE, company, alpha, "Stagiaire"),
                createUser("mariem.dridi@atlas-numerique.tn", "Mariem", "Dridi",
                        "AtlasEmploye@2026", Role.FREELANCE, company, atlas, "Freelance"),
                createUser("hedi.sassi@atlas-numerique.tn", "Hedi", "Sassi",
                        "AtlasEmploye@2026", Role.EMPLOYEE, company, atlas, "Salarié")
        };
        userRepository.saveAll(List.of(employees));

        Client clientOne = createClient("Groupe Médina Foods", "Agroalimentaire", "Tunis", company);
        Client clientTwo = createClient("Sahel Logistique", "Logistique", "Sousse", company);
        Client clientThree = createClient("École Supérieure de Nabeul", "Éducation", "Nabeul", company);

        Project projectOne = createProject("Refonte du portail RH", clientOne, company,
                StatutProjet.EN_COURS, 64, NiveauRisqueProjet.MOYEN, today.minusDays(45), today.plusDays(30));
        Project projectTwo = createProject("Application Livraison Express", clientTwo, company,
                StatutProjet.EN_COURS, 38, NiveauRisqueProjet.ELEVE, today.minusDays(30), today.plusDays(10));
        Project projectThree = createProject("Plateforme e-learning", clientThree, company,
                StatutProjet.EN_COURS, 82, NiveauRisqueProjet.FAIBLE, today.minusDays(60), today.plusDays(45));

        assignTeam(projectOne, alpha, ceo);
        assignTeam(projectTwo, atlas, ceo);
        assignTeam(projectThree, alpha, ceo);

        assignEmployee(projectOne, employees[0], ceo, today.minusDays(10));
        assignEmployee(projectOne, employees[2], ceo, today.minusDays(9));
        assignEmployee(projectTwo, employees[3], ceo, today.minusDays(8));
        assignEmployee(projectTwo, employees[4], ceo, today.minusDays(7));
        assignEmployee(projectThree, employees[1], ceo, today.minusDays(6));

        Tache taskOne = createTask("Préparer le briefing sprint", projectOne, employees[0], chefOne,
                StatutTache.EN_COURS, PrioriteTache.MOYENNE, today.plusDays(3));
        createTask("Valider l'intégration du back-office", projectOne, employees[2], chefOne,
                StatutTache.A_FAIRE, PrioriteTache.URGENTE, today.plusDays(2));
        createTask("Suivre le plan de recette", projectTwo, employees[4], chefTwo,
                StatutTache.EN_REVISION, PrioriteTache.HAUTE, today.plusDays(5));
        createTask("Livrer le lot e-learning", projectThree, employees[1], chefOne,
                StatutTache.FAIT, PrioriteTache.BASSE, today.minusDays(1));
        createTask("Préparer les tests utilisateurs", projectThree, employees[0], chefOne,
                StatutTache.EN_COURS, PrioriteTache.MOYENNE, today.plusDays(8));

        createLeave(employees[0], TypeConge.ANNUEL, today.plusDays(14), today.plusDays(18),
                StatutConge.EN_ATTENTE, "Vacances");
        createLeave(employees[2], TypeConge.PERSONNEL, today.plusDays(20), today.plusDays(21),
                StatutConge.VALIDE, "Raison personnelle");

        createReport(employees[0], projectOne, today, StatutRapport.A_VALIDER,
                List.of(taskOne.getTitre()), List.of("Validation API attendue"));
        createReport(employees[1], projectThree, today.minusDays(1), StatutRapport.VALIDE,
                List.of("Livrer le lot e-learning"), List.of());

        for (int index = 0; index < employees.length - 1; index++) {
            Presence presence = new Presence();
            presence.setUtilisateur(employees[index]);
            presence.setDate(today);
            if (index == 1) {
                presence.setHeureArrivee(LocalTime.of(9, 12));
                presence.setStatut(StatutPresence.RETARD);
            } else if (index == 3) {
                presence.setHeureArrivee(LocalTime.of(9, 45));
                presence.setStatut(StatutPresence.ABSENT);
            } else {
                presence.setHeureArrivee(LocalTime.of(8, 15 + index * 5));
                presence.setStatut(StatutPresence.PRESENT);
            }
            presenceRepository.save(presence);
        }

        createMeeting("Point équipe Alpha", today.plusDays(1), LocalTime.of(9, 30), 45,
                projectOne, chefOne, List.of(chefOne, employees[0], employees[2]));
        createMeeting("Synthèse projet", today.plusDays(2), LocalTime.of(14, 0), 60,
                projectTwo, chefTwo, List.of(chefTwo, employees[3], employees[4]));

        createTeamChat(company, alpha, List.of(chefOne, employees[0], employees[1], employees[2]),
                chefOne, "Bonjour l'équipe Alpha, bon démarrage de sprint !");
        createTeamChat(company, atlas, List.of(chefTwo, employees[3], employees[4]),
                chefTwo, "Bonjour l'équipe Atlas, point à 14h aujourd'hui.");
    }

    private void createTeamChat(
            Entreprise company,
            Equipe team,
            List<User> participants,
            User author,
            String welcomeText) {
        Conversation conv = new Conversation();
        conv.setType(TypeConversation.EQUIPE);
        conv.setTitre("Équipe " + team.getNomEquipe());
        conv.setEntreprise(company);
        conv.setEquipe(team);
        conv.setParticipants(participants);
        conv.setDerniereActivite(LocalDateTime.now().minusMinutes(5));
        conv = conversationRepository.save(conv);

        Message msg = new Message();
        msg.setConversation(conv);
        msg.setExpediteur(author);
        msg.setContenu(welcomeText);
        msg.setDateEnvoi(LocalDateTime.now().minusMinutes(5));
        messageRepository.save(msg);
    }

    private User createUser(
            String email, String firstName, String lastName, String password,
            Role role, Entreprise company, Equipe team, String profile) {
        User user = new User();
        user.setUsername(email);
        user.setEmail(email);
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(role);
        user.setEntreprise(company);
        user.setEquipe(team);
        user.setNomPoste(profile != null ? profile : "Collaborateur");
        user.setDateEmbauche(java.sql.Date.valueOf(LocalDate.now().minusMonths(6)));
        user.setDateNaissance(java.sql.Date.valueOf(LocalDate.of(1992, 5, 14)));
        user.setTelephone("+216 71 000 000");
        user.setAdresse("Tunis, Tunisie");
        user.setPhotoProfil("");
        user.setDerniereConnexion(LocalDateTime.now());
        user.setActif(true);
        return userRepository.save(user);
    }

    private Equipe createTeam(String name, String color, Entreprise company, User chef) {
        Equipe team = new Equipe();
        team.setNomEquipe(name);
        team.setDescription("Équipe " + name);
        team.setCouleur(color);
        team.setEntreprise(company);
        team.setChefEquipe(chef);
        return equipeRepository.save(team);
    }

    private Client createClient(String name, String sector, String city, Entreprise company) {
        Client client = new Client();
        client.setNom(name);
        client.setSecteur(sector);
        client.setVille(city);
        client.setEntreprise(company);
        return clientRepository.save(client);
    }

    private Project createProject(
            String title, Client client, Entreprise company, StatutProjet status,
            int progress, NiveauRisqueProjet risk, LocalDate start, LocalDate end) {
        Project project = new Project();
        project.setTitre(title);
        project.setDescription("Projet de démonstration");
        project.setClient(client);
        project.setEntreprise(company);
        project.setStatut(status);
        project.setProgression(progress);
        project.setNiveauRisque(risk);
        project.setDateDebut(start);
        project.setDateFin(end);
        return projectRepository.save(project);
    }

    private void assignTeam(Project project, Equipe team, User assignedBy) {
        ProjectEquipe assignment = new ProjectEquipe();
        assignment.setProjet(project);
        assignment.setEquipe(team);
        assignment.setAssignePar(assignedBy);
        projectEquipeRepository.save(assignment);
        project.getAffectationsEquipe().add(assignment);
    }

    private void assignEmployee(Project project, User employee, User assignedBy, LocalDate assignedOn) {
        ProjetEmployee assignment = new ProjetEmployee();
        assignment.setProjet(project);
        assignment.setUtilisateur(employee);
        assignment.setAssignePar(assignedBy);
        assignment.setDateAssignation(assignedOn);
        projectEmployeeRepository.save(assignment);
        project.getAffectationsEmployes().add(assignment);
    }

    private Tache createTask(
            String title, Project project, User assignee, User owner,
            StatutTache status, PrioriteTache priority, LocalDate dueDate) {
        Tache task = new Tache();
        task.setTitre(title);
        task.setDescription("Description pour " + title);
        task.setProjet(project);
        task.setAssignes(List.of(assignee));
        task.setCreePar(owner);
        task.setStatut(status);
        task.setPriorite(priority);
        task.setDateDebut(LocalDate.now().minusDays(2));
        task.setDateFinPrevue(dueDate);
        task.setTempsEstime(8);
        task.setTempsPasse(status == StatutTache.FAIT ? 8 : 3);
        return tacheRepository.save(task);
    }

    private void createLeave(
            User employee, TypeConge type, LocalDate start, LocalDate end,
            StatutConge status, String reason) {
        DemandeConge leave = new DemandeConge();
        leave.setUtilisateur(employee);
        leave.setType(type);
        leave.setDateDebut(start);
        leave.setDateFin(end);
        leave.setStatut(status);
        leave.setMotif(reason);
        demandeCongeRepository.save(leave);
    }

    private void createReport(
            User author, Project project, LocalDate date, StatutRapport status,
            List<String> tasks, List<String> problems) {
        RapportJournalier report = new RapportJournalier();
        report.setAuteur(author);
        report.setProjet(project);
        report.setDate(date);
        report.setStatutValidation(status);
        report.setContenu("Compte rendu de démonstration");
        report.setTachesRealisees(tasks);
        report.setProblemes(problems);
        rapportJournalierRepository.save(report);
    }

    private void createMeeting(
            String title, LocalDate date, LocalTime time, int duration,
            Project project, User organizer, List<User> participants) {
        Reunion meeting = new Reunion();
        meeting.setTitre(title);
        meeting.setDescription("Réunion de suivi");
        meeting.setDate(date);
        meeting.setHeure(time);
        meeting.setDureeMinutes(duration);
        meeting.setLieu("Salle Atlas");
        meeting.setProjet(project);
        meeting.setOrganisateur(organizer);
        meeting.setParticipants(participants);
        reunionRepository.save(meeting);
    }
}
