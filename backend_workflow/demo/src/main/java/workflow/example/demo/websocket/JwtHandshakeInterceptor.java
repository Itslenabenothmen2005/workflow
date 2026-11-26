package workflow.example.demo.websocket;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

import workflow.example.demo.model.entity.User;
import workflow.example.demo.model.security.CustomUserDetails;
import workflow.example.demo.model.security.CustomUserDetailsService;
import workflow.example.demo.service.JwtService;

/**
 * Intercepteur WebSocket validant le JWT lors du handshake HTTP initial (?token=...).
 * Associe l'identifiant utilisateur et l'entreprise aux attributs de la session WebSocket.
 */
@Component
public class JwtHandshakeInterceptor implements HandshakeInterceptor {

    public static final String ATTR_USER_ID = "wsUserId";
    public static final String ATTR_EMAIL = "wsEmail";
    public static final String ATTR_COMPANY_ID = "wsCompanyId";

    private static final Logger log = LoggerFactory.getLogger(JwtHandshakeInterceptor.class);

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    public JwtHandshakeInterceptor(JwtService jwtService, CustomUserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    public boolean beforeHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Map<String, Object> attributes) {
        String token = extractToken(request);
        if (token == null || token.isBlank()) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }
        try {
            String email = jwtService.extractUsername(token);
            if (email == null) {
                response.setStatusCode(HttpStatus.UNAUTHORIZED);
                return false;
            }
            UserDetails details = userDetailsService.loadUserByUsername(email);
            if (!jwtService.isTokenValid(token, details) || !(details instanceof CustomUserDetails custom)) {
                response.setStatusCode(HttpStatus.UNAUTHORIZED);
                return false;
            }
            User user = custom.getUser();
            attributes.put(ATTR_USER_ID, user.getId());
            attributes.put(ATTR_EMAIL, user.getEmail());
            if (user.getEntreprise() != null) {
                attributes.put(ATTR_COMPANY_ID, user.getEntreprise().getId());
            }
            return true;
        } catch (Exception ex) {
            log.debug("Handshake WebSocket refusé (JWT invalide) : {}", ex.getMessage());
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }
    }

    @Override
    public void afterHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Exception exception) {
        // Rien à faire après le handshake
    }

    private String extractToken(ServerHttpRequest request) {
        String queryToken = UriComponentsBuilder.fromUri(request.getURI())
                .build()
                .getQueryParams()
                .getFirst("token");
        if (queryToken != null && !queryToken.isBlank()) {
            return queryToken.trim();
        }
        String authHeader = request.getHeaders().getFirst("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7).trim();
        }
        return null;
    }
}
