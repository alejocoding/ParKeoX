package com.ParkeoX.ParkeoX.security.activity;

import com.ParkeoX.ParkeoX.constants.ActivityConstants;
import com.ParkeoX.ParkeoX.models.ActivityLog;
import com.ParkeoX.ParkeoX.services.activityLog.IActivityLogService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

/**
 * Registra en activity_log toda accion de escritura (POST/PUT/PATCH/DELETE) hecha sobre la API.
 * Se instancia en SecurityConfig (no es @Component) para que corra dentro de la cadena de Spring Security,
 * despues de JwtFilter, cuando ya se conoce al usuario autenticado.
 * No guarda el cuerpo de la peticion para no persistir contrasenas ni datos sensibles.
 */
@RequiredArgsConstructor
public class ActivityLogFilter extends OncePerRequestFilter {

    private static final Set<String> LOGGED_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");
    private static final String AUTH_PREFIX = "/auth";
    private static final String ACTIVITY_LOG_PREFIX = "/basics/activity-logs";

    // Subrutas que representan una accion de negocio propia en lugar de un CRUD generico.
    private static final Map<String, String> CUSTOM_ACTIONS = Map.of(
            "close", "CLOSE",
            "renewal-request", "RENEWAL_REQUEST",
            "resolve", "RESOLVE"
    );
    private static final Set<String> GROUP_SEGMENTS = Set.of("basics", "advanced");

    private final IActivityLogService activityLogService;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !LOGGED_METHODS.contains(request.getMethod())
                // El login y la recuperacion de contrasena se registran de forma explicita en sus servicios.
                || path.startsWith(AUTH_PREFIX)
                || path.startsWith(ACTIVITY_LOG_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        boolean failed = false;
        try {
            filterChain.doFilter(request, response);
        } catch (ServletException | IOException | RuntimeException e) {
            failed = true;
            throw e;
        } finally {
            logActivity(request, response, failed);
        }
    }

    private void logActivity(HttpServletRequest request, HttpServletResponse response, boolean failed) {
        try {
            // Si la peticion termino en excepcion, el contenedor aun no fijo el 500 en la respuesta.
            int status = failed && response.getStatus() < HttpServletResponse.SC_BAD_REQUEST
                    ? HttpServletResponse.SC_INTERNAL_SERVER_ERROR
                    : response.getStatus();
            String email = authenticatedEmail();

            // Peticiones anonimas rechazadas por seguridad: solo ruido (bots, tokens vencidos), no actividad de usuarios.
            if (email == null && (status == HttpServletResponse.SC_UNAUTHORIZED || status == HttpServletResponse.SC_FORBIDDEN)) {
                return;
            }

            String path = request.getRequestURI();
            String[] segments = resourceSegments(path);

            activityLogService.record(ActivityLog.builder()
                    .userEmail(email)
                    .action(resolveAction(request.getMethod(), segments))
                    .resource(segments.length > 0 ? segments[0] : null)
                    .method(request.getMethod())
                    .path(truncate(path, 500))
                    .statusCode(status)
                    .success(status < 400)
                    .ipAddress(clientIp(request))
                    .userAgent(truncate(request.getHeader("User-Agent"), 500))
                    .details(truncate(request.getQueryString(), 500))
                    .build());
        } catch (Exception e) {
            logger.error("No se pudo registrar la actividad de " + request.getMethod() + " " + request.getRequestURI(), e);
        }
    }

    private String authenticatedEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return auth.getName();
    }

    // "/advanced/ticket/close/5" -> ["ticket", "close", "5"]
    private String[] resourceSegments(String path) {
        String[] raw = path.replaceFirst("^/+", "").split("/");
        int start = raw.length > 0 && GROUP_SEGMENTS.contains(raw[0]) ? 1 : 0;
        String[] segments = new String[Math.max(raw.length - start, 0)];
        System.arraycopy(raw, start, segments, 0, segments.length);
        return segments;
    }

    private String resolveAction(String method, String[] segments) {
        for (int i = 1; i < segments.length; i++) {
            String custom = CUSTOM_ACTIONS.get(segments[i]);
            if (custom != null) {
                return custom;
            }
        }
        return switch (method) {
            case "POST" -> ActivityConstants.CREATE;
            case "DELETE" -> ActivityConstants.DELETE;
            default -> ActivityConstants.UPDATE;
        };
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private String truncate(String value, int max) {
        if (value == null || value.length() <= max) {
            return value;
        }
        return value.substring(0, max);
    }
}
