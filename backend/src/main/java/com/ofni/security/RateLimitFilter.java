package com.ofni.security;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rate limiting global por IP y endpoint.
 * - Login: 5 intentos por minuto (protección contra fuerza bruta)
 * - Upload de imágenes: 10 por minuto por IP
 * - Resto de API: 100 por minuto por IP
 */
@Component
@Order(1)
public class RateLimitFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);

    // Ventana de 60 segundos
    private static final long WINDOW_MS = 60_000;

    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
        throws IOException, ServletException {

        var httpReq = (HttpServletRequest) request;
        var path = httpReq.getRequestURI();
        var ip = httpReq.getRemoteAddr();
        var key = ip + ":" + path;

        var now = System.currentTimeMillis();
        var record = attempts.compute(key, (k, v) -> {
            if (v == null || now > v.windowEnd()) {
                return new Attempts(1, now + WINDOW_MS);
            }
            return new Attempts(v.count() + 1, v.windowEnd());
        });

        int maxAttempts;
        if (path.equals("/api/auth/login") && "POST".equalsIgnoreCase(httpReq.getMethod())) {
            maxAttempts = 5;
        } else if (path.startsWith("/api/cloths") && "POST".equalsIgnoreCase(httpReq.getMethod())) {
            maxAttempts = 10; // upload de imágenes
        } else if (path.startsWith("/api/")) {
            maxAttempts = 100; // resto de API
        } else {
            maxAttempts = 1000; // otros
        }

        if (record.count() > maxAttempts) {
            log.warn("Rate limit exceeded for IP: {} path: {}", ip, path);
            ((HttpServletResponse) response).setStatus(429);
            response.getWriter().write("{\"error\":\"Demasiados intentos. Espera un minuto.\"}");
            return;
        }

        chain.doFilter(request, response);
    }

    private record Attempts(int count, long windowEnd) {}
}
