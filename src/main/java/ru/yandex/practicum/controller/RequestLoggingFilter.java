package ru.yandex.practicum.controller;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NullMarked;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.util.Objects;

@Slf4j
@Component
@NullMarked
class RequestLoggingFilter extends OncePerRequestFilter {
    static final String VERIFIED = "hmac.verified";
    static final String ERROR_CODE = "hmac.errorCode";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        chain.doFilter(request, response);
        int status = response.getStatus();
        String route = Objects.toString(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE), "unknown");
        Object error = request.getAttribute(ERROR_CODE);
        if (status >= 500) {
            log.error("route={} status={} error={}", route, status, error);
        } else if (status >= 400) {
            log.warn("route={} status={} error={}", route, status, error);
        } else if (request.getAttribute(VERIFIED) instanceof Boolean ok) {
            log.info("route={} status={} ok={}", route, status, ok);
        } else {
            log.info("route={} status={}", route, status);
        }
    }
}
