package workflow.example.demo.websocket;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import workflow.example.demo.service.MessagingService;

/**
 * Gestionnaire WebSocket temps réel pour la messagerie instantanée :
 * - Statut en ligne/hors ligne par entreprise
 * - Réception/envoi de messages instantanés (SEND_MESSAGE -> MESSAGE_NEW)
 * - Indicateur de frappe en direct (TYPING)
 * - Accusés de lecture (MARK_READ)
 */
@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(ChatWebSocketHandler.class);

    private final ChatWebSocketRegistry registry;
    private final MessagingService messagingService;
    private final ObjectMapper objectMapper;

    public ChatWebSocketHandler(
            ChatWebSocketRegistry registry,
            MessagingService messagingService,
            ObjectMapper objectMapper) {
        this.registry = registry;
        this.messagingService = messagingService;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Long userId = (Long) session.getAttributes().get(JwtHandshakeInterceptor.ATTR_USER_ID);
        Long companyId = (Long) session.getAttributes().get(JwtHandshakeInterceptor.ATTR_COMPANY_ID);
        if (userId == null) {
            return;
        }
        boolean firstSession = registry.register(userId, companyId, session);
        registry.sendToUser(userId, "CONNECTED", Map.of(
                "userId", userId,
                "onlineUserIds", registry.onlineUserIdsForCompany(companyId)));
        if (firstSession && companyId != null) {
            registry.broadcastToCompany(companyId, "USER_ONLINE", Map.of("userId", userId));
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        Long userId = (Long) session.getAttributes().get(JwtHandshakeInterceptor.ATTR_USER_ID);
        if (userId == null) {
            return;
        }
        try {
            JsonNode root = objectMapper.readTree(message.getPayload());
            String type = root.path("type").asText("");
            JsonNode payload = root.path("payload");

            switch (type) {
                case "PING" -> registry.sendToUser(userId, "PONG", Map.of("ts", System.currentTimeMillis()));
                case "SEND_MESSAGE" -> {
                    long conversationId = payload.path("conversationId").asLong(0);
                    String text = payload.path("text").asText("");
                    if (conversationId > 0 && !text.isBlank()) {
                        messagingService.sendMessageAsUser(userId, conversationId, text);
                    }
                }
                case "TYPING" -> {
                    long conversationId = payload.path("conversationId").asLong(0);
                    boolean typing = payload.path("typing").asBoolean(false);
                    if (conversationId > 0) {
                        messagingService.notifyTyping(userId, conversationId, typing);
                    }
                }
                case "MARK_READ" -> {
                    long conversationId = payload.path("conversationId").asLong(0);
                    if (conversationId > 0) {
                        messagingService.markAsReadAsUser(userId, conversationId);
                    }
                }
                default -> log.debug("Type de message WebSocket ignoré : {}", type);
            }
        } catch (Exception ex) {
            log.debug("Erreur traitement message WebSocket: {}", ex.getMessage());
            registry.sendToUser(userId, "ERROR", Map.of("message", ex.getMessage() == null ? "Erreur WebSocket" : ex.getMessage()));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long companyId = (Long) session.getAttributes().get(JwtHandshakeInterceptor.ATTR_COMPANY_ID);
        Long wentOfflineUserId = registry.unregister(session);
        if (wentOfflineUserId != null && companyId != null) {
            registry.broadcastToCompany(companyId, "USER_OFFLINE", Map.of("userId", wentOfflineUserId));
        }
    }
}
