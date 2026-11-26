package workflow.example.demo;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import workflow.example.demo.exception.ApiException;
import workflow.example.demo.model.dto.api.ApiDtos.ConversationResponse;
import workflow.example.demo.model.dto.api.ApiDtos.MessageResponse;
import workflow.example.demo.model.dto.api.ApiDtos.TeamMemberResponse;
import workflow.example.demo.model.entity.*;
import workflow.example.demo.model.security.CustomUserDetails;
import workflow.example.demo.repository.*;
import workflow.example.demo.service.MessagingService;
import workflow.example.demo.service.PresenceService;
import workflow.example.demo.service.TeamService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PresenceAndMessagingTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private PresenceService presenceService;
    @Autowired private TeamService teamService;
    @Autowired private MessagingService messagingService;
    @Autowired private EntrepriseRepository entrepriseRepository;
    @Autowired private EquipeRepository equipeRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PresenceRepository presenceRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private Entreprise companyA;
    private Entreprise companyB;
    private Equipe teamAlpha;
    private User chefAlpha;
    private User empOnTime;
    private User empNoCheckIn;
    private User outsiderUser;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();

        companyA = new Entreprise();
        companyA.setNom("TestCorp A");
        companyA.setSecteurActivitee(SecteurActivitee.INFORMATIQUE);
        companyA.setDateCreation(LocalDate.now());
        companyA = entrepriseRepository.save(companyA);

        companyB = new Entreprise();
        companyB.setNom("OtherCorp B");
        companyB.setSecteurActivitee(SecteurActivitee.INFORMATIQUE);
        companyB.setDateCreation(LocalDate.now());
        companyB = entrepriseRepository.save(companyB);

        chefAlpha = createUser("chef.test@a.tn", "Amine", "Trabelsi", Role.CHEF, companyA, null);
        teamAlpha = new Equipe();
        teamAlpha.setNomEquipe("Alpha Test");
        teamAlpha.setCouleur("#7c5cff");
        teamAlpha.setEntreprise(companyA);
        teamAlpha.setChefEquipe(chefAlpha);
        teamAlpha = equipeRepository.save(teamAlpha);

        chefAlpha.setEquipe(teamAlpha);
        chefAlpha = userRepository.save(chefAlpha);

        empOnTime = createUser("sara@a.tn", "Sara", "BenAli", Role.EMPLOYEE, companyA, teamAlpha);
        empNoCheckIn = createUser("karim@a.tn", "Karim", "Mansouri", Role.EMPLOYEE, companyA, teamAlpha);
        outsiderUser = createUser("bob@b.tn", "Bob", "Outside", Role.EMPLOYEE, companyB, null);
    }

    @Test
    void arrivalTimeThresholdsResolvePresentRetardAndAbsentCorrectly() {
        assertEquals(StatutPresence.PRESENT, presenceService.resolveStatusForArrival(LocalTime.of(8, 30)));
        assertEquals(StatutPresence.RETARD, presenceService.resolveStatusForArrival(LocalTime.of(8, 31)));
        assertEquals(StatutPresence.RETARD, presenceService.resolveStatusForArrival(LocalTime.of(9, 30)));
        assertEquals(StatutPresence.ABSENT, presenceService.resolveStatusForArrival(LocalTime.of(9, 31)));
    }

    @Test
    void lateCheckInAndMissingCheckInNotifyChefAndUpdateTeamStatus() {
        LocalDate today = LocalDate.now();

        // 1. Sara pointe à 08:20 -> PRESENT, Karim ne pointe pas
        presenceService.recordCheckIn(empOnTime, today, LocalTime.of(8, 20));

        // Évaluation à 09:00 -> Karim pas encore pointé -> notif chef avec son nom + "en retard"
        presenceService.evaluateTeamAttendance(teamAlpha, today, LocalTime.of(9, 0));
        // Deuxième évaluation le même jour -> pas de doublon
        presenceService.evaluateTeamAttendance(teamAlpha, today, LocalTime.of(9, 15));

        List<Notification> chefNotifs = notificationRepository.findByDestinataireIdOrderByDateCreationDesc(chefAlpha.getId());
        assertEquals(1, chefNotifs.size());
        assertTrue(chefNotifs.get(0).getContenu().contains("Karim Mansouri"));
        assertTrue(chefNotifs.get(0).getContenu().toLowerCase().contains("en retard"));

        assertEquals("Présent", presenceService.resolveMemberDisplayStatus(
                empOnTime, LocalTime.of(9, 0),
                presenceRepository.findByUtilisateurIdAndDate(empOnTime.getId(), today), false));
        assertEquals("En retard", presenceService.resolveMemberDisplayStatus(
                empNoCheckIn, LocalTime.of(9, 0),
                presenceRepository.findByUtilisateurIdAndDate(empNoCheckIn.getId(), today), false));

        // 2. Après 09:30 (ex: 09:45), Karim n'a toujours pas pointé -> marqué ABSENT
        presenceService.evaluateTeamAttendance(teamAlpha, today, LocalTime.of(9, 45));
        Optional<Presence> karimPresence = presenceRepository.findByUtilisateurIdAndDate(empNoCheckIn.getId(), today);
        assertTrue(karimPresence.isPresent());
        assertEquals(StatutPresence.ABSENT, karimPresence.get().getStatut());
        assertEquals("Absent", presenceService.resolveMemberDisplayStatus(
                empNoCheckIn, LocalTime.of(9, 45), karimPresence, false));

        // 3. Mon équipe reflète le statut calculé pour chaque employé
        authenticateAs(chefAlpha);
        List<TeamMemberResponse> teamMembers = teamService.chefTeamMembers();
        TeamMemberResponse saraRow = teamMembers.stream()
                .filter(m -> m.id().equals(empOnTime.getId())).findFirst().orElseThrow();
        assertEquals("Présent", saraRow.status());
    }

    @Test
    void instantMessagingSupportsTeamChatDirectChatUnreadCountsAndTenantIsolation() {
        // Employé envoie un message dans le salon d'équipe créé automatiquement
        authenticateAs(empOnTime);
        List<ConversationResponse> empConvs = messagingService.getConversationsForCurrentUser();
        assertEquals(1, empConvs.size());
        Long teamConvId = empConvs.get(0).id();

        MessageResponse sent = messagingService.sendMessage(teamConvId, "Bonjour tout le monde !");
        assertTrue(sent.me());

        // Le chef voit le message comme non lu (unread = 1) puis le marque comme lu (unread = 0)
        authenticateAs(chefAlpha);
        List<ConversationResponse> chefConvs = messagingService.getConversationsForCurrentUser();
        assertEquals(1, chefConvs.size());
        assertEquals(1, chefConvs.get(0).unread());
        assertFalse(chefConvs.get(0).messages().get(0).me());

        messagingService.markConversationAsRead(teamConvId);
        List<ConversationResponse> chefConvsAfterRead = messagingService.getConversationsForCurrentUser();
        assertEquals(0, chefConvsAfterRead.get(0).unread());

        // Discussion directe 1-à-1 réutilisée sans doublon
        ConversationResponse direct1 = messagingService.openOrCreateDirectConversation(empOnTime.getId());
        ConversationResponse direct2 = messagingService.openOrCreateDirectConversation(empOnTime.getId());
        assertEquals(direct1.id(), direct2.id());
        assertEquals("Sara BenAli", direct1.title());

        // Isolation multi-entreprise : impossible de démarrer une discussion avec un utilisateur d'une autre entreprise
        assertThrows(ApiException.class, () -> messagingService.openOrCreateDirectConversation(outsiderUser.getId()));
    }

    @Test
    void messagingAndWebsocketEndpointsEnforceAuthentication() throws Exception {
        mockMvc.perform(get("/api/messages/conversations"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/ws/chat"))
                .andExpect(status().isUnauthorized());
    }

    private void authenticateAs(User user) {
        CustomUserDetails details = new CustomUserDetails(user);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities()));
    }

    private User createUser(
            String email, String firstName, String lastName,
            Role role, Entreprise company, Equipe team) {
        User u = new User();
        u.setEmail(email);
        u.setUsername(email);
        u.setFirstName(firstName);
        u.setLastName(lastName);
        u.setPassword(passwordEncoder.encode("Password@2026"));
        u.setRole(role);
        u.setEntreprise(company);
        u.setEquipe(team);
        u.setNomPoste(role.name());
        u.setActif(true);
        return userRepository.save(u);
    }
}
