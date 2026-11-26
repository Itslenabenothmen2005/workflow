package workflow.example.demo.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import workflow.example.demo.exception.ApiException;
import workflow.example.demo.model.dto.api.ApiDtos.ChatUserResponse;
import workflow.example.demo.model.dto.api.ApiDtos.ConversationResponse;
import workflow.example.demo.model.dto.api.ApiDtos.MessageResponse;
import workflow.example.demo.model.entity.*;
import workflow.example.demo.model.security.TenantAccessService;
import workflow.example.demo.repository.ConversationLectureRepository;
import workflow.example.demo.repository.ConversationRepository;
import workflow.example.demo.repository.EquipeRepository;
import workflow.example.demo.repository.MessageRepository;
import workflow.example.demo.repository.UserRepository;
import workflow.example.demo.websocket.ChatWebSocketRegistry;

/**
 * Service complet de messagerie instantanée :
 * - Synchronisation automatique des salons d'équipe
 * - Création / réutilisation des conversations directes (1-à-1) au sein de l'entreprise
 * - Persistance des messages et suivi des lectures par utilisateur
 * - Diffusion temps réel via WebSocket (messages, accusés de lecture, frappe)
 */
@Service
public class MessagingService {

    private final TenantAccessService tenant;
    private final ConversationRepository conversations;
    private final MessageRepository messages;
    private final ConversationLectureRepository readStates;
    private final UserRepository users;
    private final EquipeRepository teams;
    private final ChatWebSocketRegistry wsRegistry;

    public MessagingService(
            TenantAccessService tenant,
            ConversationRepository conversations,
            MessageRepository messages,
            ConversationLectureRepository readStates,
            UserRepository users,
            EquipeRepository teams,
            ChatWebSocketRegistry wsRegistry) {
        this.tenant = tenant;
        this.conversations = conversations;
        this.messages = messages;
        this.readStates = readStates;
        this.users = users;
        this.teams = teams;
        this.wsRegistry = wsRegistry;
    }

    @Transactional
    public Conversation ensureTeamConversation(Equipe teamRef) {
        if (teamRef == null || teamRef.getId() == null) {
            return null;
        }
        Equipe team = teams.findById(teamRef.getId()).orElse(null);
        if (team == null || team.getEntreprise() == null) {
            return null;
        }

        List<Conversation> existingList = conversations.findByEquipeId(team.getId());
        Conversation conv = existingList.isEmpty() ? new Conversation() : existingList.get(0);
        if (conv.getId() == null) {
            conv.setType(TypeConversation.EQUIPE);
            conv.setEquipe(team);
            conv.setEntreprise(team.getEntreprise());
            conv.setTitre("Équipe " + team.getNomEquipe());
            conv.setDerniereActivite(LocalDateTime.now());
        } else {
            if (conv.getEntreprise() == null) {
                conv.setEntreprise(team.getEntreprise());
            }
            if (conv.getTitre() == null || conv.getTitre().isBlank()) {
                conv.setTitre("Équipe " + team.getNomEquipe());
            }
        }

        Map<Long, User> uniqueParticipants = new LinkedHashMap<>();
        if (team.getChefEquipe() != null && team.getChefEquipe().isActif()) {
            uniqueParticipants.put(team.getChefEquipe().getId(), team.getChefEquipe());
        }
        for (User member : users.findByEntrepriseIdAndEquipeId(team.getEntreprise().getId(), team.getId())) {
            if (member.isActif()) {
                uniqueParticipants.put(member.getId(), member);
            }
        }
        conv.setParticipants(new ArrayList<>(uniqueParticipants.values()));
        return conversations.save(conv);
    }

    @Transactional(readOnly = true)
    public List<ChatUserResponse> listAvailableContacts() {
        User current = reloadCurrentUser();
        Long companyId = companyIdOf(current);
        return users.findByEntrepriseId(companyId).stream()
                .filter(User::isActif)
                .filter(u -> !u.getId().equals(current.getId()))
                .sorted(Comparator.comparing(this::fullName, String.CASE_INSENSITIVE_ORDER))
                .map(this::toChatUser)
                .toList();
    }

    @Transactional
    public List<ConversationResponse> getConversationsForCurrentUser() {
        User current = reloadCurrentUser();
        return getConversationsForUser(current.getId());
    }

    @Transactional
    public List<ConversationResponse> getConversationsForUser(Long userId) {
        User current = users.findById(userId)
                .orElseThrow(() -> ApiException.notFound("Utilisateur introuvable."));
        if (current.getEquipe() != null) {
            ensureTeamConversation(current.getEquipe());
        }
        if (current.getEquipeDirigee() != null) {
            ensureTeamConversation(current.getEquipeDirigee());
        }

        Long teamId = current.getEquipe() != null ? current.getEquipe().getId() : null;
        Long companyId = companyIdOf(current);
        List<Conversation> raw = conversations.findForUser(current.getId(), teamId);

        return raw.stream()
                .filter(c -> companyId.equals(resolveConversationCompanyId(c)))
                .map(c -> toConversationForUser(c, current))
                .sorted(Comparator.comparing(
                        ConversationResponse::lastActivity,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Transactional
    public ConversationResponse openOrCreateDirectConversation(Long recipientId) {
        if (recipientId == null) {
            throw ApiException.badRequest("Le destinataire est obligatoire.", Map.of("recipientId", "Requis"));
        }
        User current = reloadCurrentUser();
        if (current.getId().equals(recipientId)) {
            throw ApiException.badRequest("Vous ne pouvez pas démarrer une conversation avec vous-même.", Map.of());
        }
        User recipient = users.findById(recipientId)
                .orElseThrow(() -> ApiException.notFound("Utilisateur introuvable."));
        tenant.requireSameCompany(recipient.getEntreprise());
        if (!recipient.isActif()) {
            throw ApiException.badRequest("Ce compte utilisateur est inactif.", Map.of());
        }

        Conversation existing = conversations.findDirectBetween(current.getId(), recipient.getId()).stream()
                .filter(c -> c.getParticipants().size() == 2)
                .findFirst()
                .orElse(null);

        if (existing != null) {
            return toConversationForUser(existing, current);
        }

        Conversation created = new Conversation();
        created.setType(TypeConversation.DIRECTE);
        created.setEntreprise(current.getEntreprise());
        created.setTitre(null);
        created.setDerniereActivite(LocalDateTime.now());
        created.setParticipants(new ArrayList<>(List.of(current, recipient)));
        created = conversations.save(created);

        wsRegistry.sendToUser(recipient.getId(), "CONVERSATION_NEW", toConversationForUser(created, recipient));
        return toConversationForUser(created, current);
    }

    @Transactional
    public MessageResponse sendMessage(Long conversationId, String rawText) {
        User current = reloadCurrentUser();
        return sendMessageAsUser(current.getId(), conversationId, rawText);
    }

    @Transactional
    public MessageResponse sendMessageAsUser(Long userId, Long conversationId, String rawText) {
        if (rawText == null || rawText.trim().isEmpty()) {
            throw ApiException.badRequest("Le message ne peut pas être vide.", Map.of("text", "Message vide"));
        }
        String text = rawText.trim();
        if (text.length() > 3000) {
            throw ApiException.badRequest("Le message dépasse 3000 caractères.", Map.of("text", "Trop long"));
        }

        User sender = users.findById(userId)
                .orElseThrow(() -> ApiException.notFound("Utilisateur introuvable."));
        Conversation conv = conversations.findById(conversationId)
                .orElseThrow(() -> ApiException.notFound("Conversation introuvable."));

        assertCanAccess(sender, conv);

        LocalDateTime now = LocalDateTime.now();
        Message message = new Message();
        message.setConversation(conv);
        message.setExpediteur(sender);
        message.setContenu(text);
        message.setDateEnvoi(now);
        message = messages.save(message);

        conv.setDerniereActivite(now);
        conversations.save(conv);

        upsertReadState(conv, sender, now);

        Set<Long> participantIds = collectParticipantIds(conv);
        for (Long participantId : participantIds) {
            MessageResponse recipientDto = toMessageForViewer(message, participantId);
            wsRegistry.sendToUser(participantId, "MESSAGE_NEW", recipientDto);
        }

        return toMessageForViewer(message, sender.getId());
    }

    @Transactional
    public void markConversationAsRead(Long conversationId) {
        User current = reloadCurrentUser();
        markAsReadAsUser(current.getId(), conversationId);
    }

    @Transactional
    public void markAsReadAsUser(Long userId, Long conversationId) {
        User user = users.findById(userId)
                .orElseThrow(() -> ApiException.notFound("Utilisateur introuvable."));
        Conversation conv = conversations.findById(conversationId)
                .orElseThrow(() -> ApiException.notFound("Conversation introuvable."));
        assertCanAccess(user, conv);

        LocalDateTime now = LocalDateTime.now();
        upsertReadState(conv, user, now);

        wsRegistry.sendToUser(userId, "CONVERSATION_READ", Map.of(
                "conversationId", conversationId,
                "userId", userId,
                "readAt", now.toString()));
    }

    @Transactional(readOnly = true)
    public void notifyTyping(Long userId, Long conversationId, boolean typing) {
        User user = users.findById(userId).orElse(null);
        Conversation conv = conversations.findById(conversationId).orElse(null);
        if (user == null || conv == null || !hasAccess(user, conv)) {
            return;
        }
        Set<Long> targets = collectParticipantIds(conv);
        targets.remove(userId);
        wsRegistry.sendToUsers(targets, "TYPING", Map.of(
                "conversationId", conversationId,
                "userId", userId,
                "userName", fullName(user),
                "typing", typing));
    }

    private void upsertReadState(Conversation conv, User user, LocalDateTime timestamp) {
        ConversationLecture state = readStates
                .findByConversationIdAndUtilisateurId(conv.getId(), user.getId())
                .orElseGet(() -> {
                    ConversationLecture created = new ConversationLecture();
                    created.setConversation(conv);
                    created.setUtilisateur(user);
                    return created;
                });
        state.setDernierLecture(timestamp);
        readStates.save(state);
    }

    private void assertCanAccess(User user, Conversation conv) {
        if (!hasAccess(user, conv)) {
            throw ApiException.forbidden("Vous n'avez pas accès à cette conversation.");
        }
    }

    private boolean hasAccess(User user, Conversation conv) {
        Long userCompany = companyIdOf(user);
        Long convCompany = resolveConversationCompanyId(conv);
        if (userCompany == null || !userCompany.equals(convCompany)) {
            return false;
        }
        if (conv.getEquipe() != null && user.getEquipe() != null
                && conv.getEquipe().getId().equals(user.getEquipe().getId())) {
            return true;
        }
        return conv.getParticipants().stream().anyMatch(p -> p.getId().equals(user.getId()));
    }

    private Set<Long> collectParticipantIds(Conversation conv) {
        Set<Long> ids = new LinkedHashSet<>();
        for (User participant : conv.getParticipants()) {
            if (participant != null && participant.getId() != null) {
                ids.add(participant.getId());
            }
        }
        if (conv.getEquipe() != null && conv.getEntreprise() != null) {
            if (conv.getEquipe().getChefEquipe() != null) {
                ids.add(conv.getEquipe().getChefEquipe().getId());
            }
            users.findByEntrepriseIdAndEquipeId(conv.getEntreprise().getId(), conv.getEquipe().getId())
                    .forEach(m -> ids.add(m.getId()));
        }
        return ids;
    }

    private ConversationResponse toConversationForUser(Conversation conv, User viewer) {
        List<Message> all = messages.findByConversationIdOrderByDateEnvoiAsc(conv.getId());
        List<MessageResponse> mapped = all.stream()
                .map(m -> toMessageForViewer(m, viewer.getId()))
                .toList();

        LocalDateTime lastRead = readStates
                .findByConversationIdAndUtilisateurId(conv.getId(), viewer.getId())
                .map(ConversationLecture::getDernierLecture)
                .orElse(null);

        int unread = (int) all.stream()
                .filter(m -> !m.getExpediteur().getId().equals(viewer.getId()))
                .filter(m -> lastRead == null || m.getDateEnvoi().isAfter(lastRead))
                .count();

        String preview = mapped.isEmpty() ? "Aucun message pour le moment" : mapped.get(mapped.size() - 1).text();
        LocalDateTime lastActivity = mapped.isEmpty()
                ? conv.getDerniereActivite()
                : mapped.get(mapped.size() - 1).time();

        String title = resolveConversationTitle(conv, viewer);
        List<ChatUserResponse> memberDetails = conv.getParticipants().stream()
                .map(this::toChatUser)
                .toList();
        List<String> participantNames = memberDetails.stream()
                .map(ChatUserResponse::name)
                .toList();

        return new ConversationResponse(
                conv.getId(),
                title,
                conv.getType() == null ? "EQUIPE" : conv.getType().name(),
                preview,
                lastActivity,
                unread,
                conv.getEquipe() == null ? null : conv.getEquipe().getId(),
                participantNames,
                memberDetails,
                mapped);
    }

    private String resolveConversationTitle(Conversation conv, User viewer) {
        if (conv.getType() == TypeConversation.DIRECTE) {
            return conv.getParticipants().stream()
                    .filter(p -> !p.getId().equals(viewer.getId()))
                    .map(this::fullName)
                    .findFirst()
                    .orElse(conv.getTitre() != null ? conv.getTitre() : "Discussion directe");
        }
        if (conv.getTitre() != null && !conv.getTitre().isBlank()) {
            return conv.getTitre();
        }
        if (conv.getEquipe() != null) {
            return "Équipe " + conv.getEquipe().getNomEquipe();
        }
        if (conv.getProjet() != null) {
            return "Projet " + conv.getProjet().getTitre();
        }
        return "Conversation";
    }

    private MessageResponse toMessageForViewer(Message m, Long viewerId) {
        User sender = m.getExpediteur();
        return new MessageResponse(
                m.getId(),
                m.getConversation().getId(),
                sender.getId(),
                fullName(sender),
                sender.getRole(),
                Objects.equals(sender.getId(), viewerId),
                m.getContenu(),
                m.getDateEnvoi());
    }

    private ChatUserResponse toChatUser(User u) {
        return new ChatUserResponse(
                u.getId(),
                fullName(u),
                u.getEmail(),
                u.getRole(),
                u.getEquipe() == null ? null : u.getEquipe().getNomEquipe(),
                wsRegistry.isOnline(u.getId()));
    }

    private Long companyIdOf(User user) {
        if (user.getEntreprise() != null) {
            return user.getEntreprise().getId();
        }
        throw ApiException.forbidden("Aucune entreprise associée au compte.");
    }

    private Long resolveConversationCompanyId(Conversation conv) {
        if (conv.getEntreprise() != null) return conv.getEntreprise().getId();
        if (conv.getEquipe() != null && conv.getEquipe().getEntreprise() != null) return conv.getEquipe().getEntreprise().getId();
        if (conv.getProjet() != null && conv.getProjet().getEntreprise() != null) return conv.getProjet().getEntreprise().getId();
        return conv.getParticipants().stream()
                .map(User::getEntreprise)
                .filter(Objects::nonNull)
                .map(Entreprise::getId)
                .findFirst()
                .orElse(null);
    }

    private User reloadCurrentUser() {
        User current = tenant.currentUser();
        return users.findById(current.getId()).orElse(current);
    }

    private String fullName(User u) {
        return ((u.getFirstName() == null ? "" : u.getFirstName()) + " "
                + (u.getLastName() == null ? "" : u.getLastName())).trim();
    }
}
