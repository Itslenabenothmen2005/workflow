package workflow.example.demo.websocket;

import java.io.IOException;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import tools.jackson.databind.ObjectMapper;

/**
 * Registre thread-safe des sessions WebSocket actives, indexées par utilisateur et entreprise.
 * Permet de diffuser instantanément messages, notifications, statuts de présence et frappe.
 */
@Component
public class ChatWebSocketRegistry {

    private static final Logger log = LoggerFactory.getLogger(ChatWebSocketRegistry.class);

    private final Map<Long, Set<WebSocketSession>> sessionsByUser = new ConcurrentHashMap<>();
    private final Map<String, Long> userBySessionId = new ConcurrentHashMap<>();
    private final Map<Long, Long> companyByUser = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;

    public ChatWebSocketRegistry(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public boolean register(Long userId, Long companyId, WebSocketSession session) {
        boolean firstSession = sessionsByUser
                .computeIfAbsent(userId, id -> ConcurrentHashMap.newKeySet())
                .isEmpty();
        sessionsByUser.get(userId).add(session);
        userBySessionId.put(session.getId(), userId);
        if (companyId != null) {
            companyByUser.put(userId, companyId);
        }
        return firstSession;
    }

    public Long unregister(WebSocketSession session) {
        Long userId = userBySessionId.remove(session.getId());
        if (userId == null) {
            return null;
        }
        Set<WebSocketSession> userSessions = sessionsByUser.get(userId);
        if (userSessions != null) {
            userSessions.remove(session);
            if (userSessions.isEmpty()) {
                sessionsByUser.remove(userId);
                companyByUser.remove(userId);
                return userId;
            }
        }
        return null;
    }

    public boolean isOnline(Long userId) {
        if (userId == null) return false;
        Set<WebSocketSession> sessions = sessionsByUser.get(userId);
        return sessions != null && sessions.stream().anyMatch(WebSocketSession::isOpen);
    }

    public Set<Long> onlineUserIdsForCompany(Long companyId) {
        if (companyId == null) return Set.of();
        Set<Long> result = ConcurrentHashMap.newKeySet();
        companyByUser.forEach((uid, cid) -> {
            if (companyId.equals(cid) && isOnline(uid)) {
                result.add(uid);
            }
        });
        return result;
    }

    public void sendToUser(Long userId, String type, Object payload) {
        if (userId == null) return;
        Set<WebSocketSession> userSessions = sessionsByUser.get(userId);
        if (userSessions == null || userSessions.isEmpty()) return;

        String json = serializeFrame(type, payload);
        if (json == null) return;
        TextMessage message = new TextMessage(json);

        for (WebSocketSession session : userSessions) {
            sendSafe(session, message);
        }
    }

    public void sendToUsers(Collection<Long> userIds, String type, Object payload) {
        if (userIds == null || userIds.isEmpty()) return;
        String json = serializeFrame(type, payload);
        if (json == null) return;
        TextMessage message = new TextMessage(json);

        userIds.stream().distinct().forEach(uid -> {
            Set<WebSocketSession> userSessions = sessionsByUser.get(uid);
            if (userSessions != null) {
                for (WebSocketSession session : userSessions) {
                    sendSafe(session, message);
                }
            }
        });
    }

    public void broadcastToCompany(Long companyId, String type, Object payload) {
        if (companyId == null) return;
        sendToUsers(onlineUserIdsForCompany(companyId), type, payload);
    }

    private String serializeFrame(String type, Object payload) {
        try {
            Map<String, Object> envelope = new LinkedHashMap<>();
            envelope.put("type", type);
            envelope.put("payload", payload);
            return objectMapper.writeValueAsString(envelope);
        } catch (Exception ex) {
            log.warn("Erreur sérialisation trame WebSocket {}: {}", type, ex.getMessage());
            return null;
        }
    }

    private void sendSafe(WebSocketSession session, TextMessage message) {
        if (session == null || !session.isOpen()) return;
        try {
            synchronized (session) {
                if (session.isOpen()) {
                    session.sendMessage(message);
                }
            }
        } catch (IOException | IllegalStateException ex) {
            log.debug("Impossible d'envoyer le message WebSocket à la session {}: {}", session.getId(), ex.getMessage());
        }
    }
}
