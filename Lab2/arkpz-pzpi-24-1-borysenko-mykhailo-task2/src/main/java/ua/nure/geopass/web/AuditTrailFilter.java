package ua.nure.geopass.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import ua.nure.geopass.domain.AuditLog;
import ua.nure.geopass.repository.AuditLogRepository;

/** Records write requests without retaining request bodies, secrets, or personal payload data. */
@Slf4j
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
@RequiredArgsConstructor
public class AuditTrailFilter extends OncePerRequestFilter {
    private final AuditLogRepository auditLogs;
    private final JwtDecoder jwtDecoder;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        try {
            chain.doFilter(request, response);
        } finally {
            boolean export = "GET".equals(request.getMethod())
                    && request.getRequestURI().equals("/api/v1/admin/exports");
            if ((isWrite(request.getMethod()) || export) && shouldAudit(request.getRequestURI())) {
                try {
                    AuditLog entry = new AuditLog();
                    entry.setId(UUID.randomUUID());
                    entry.setAction(export ? "EXPORT" : request.getMethod());
                    entry.setResourcePath(request.getRequestURI().substring(0,
                            Math.min(request.getRequestURI().length(), 512)));
                    entry.setHttpStatus(response.getStatus());
                    entry.setRequestId(response.getHeader(RequestLoggingFilter.HEADER));
                    entry.setOccurredAt(Instant.now());
                    identifyActor(request.getHeader("Authorization"), entry);
                    auditLogs.save(entry);
                } catch (RuntimeException ex) {
                    // Audit persistence failures are logged without leaking request content or keys.
                    log.error("Unable to persist audit event for {}", request.getRequestURI(), ex);
                }
            }
        }
    }

    private void identifyActor(String authorization, AuditLog entry) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return;
        }
        try {
            var jwt = jwtDecoder.decode(authorization.substring(7));
            entry.setActorId(UUID.fromString(jwt.getSubject()));
            entry.setActorRole(jwt.getClaimAsString("role"));
        } catch (RuntimeException ignored) {
            // Rejected or malformed credentials remain auditable as anonymous requests.
        }
    }

    private static boolean isWrite(String method) {
        return "POST".equals(method) || "PUT".equals(method)
                || "PATCH".equals(method) || "DELETE".equals(method);
    }

    private static boolean shouldAudit(String path) {
        return path.startsWith("/api/v1/") && !path.equals("/api/v1/auth/login");
    }
}


