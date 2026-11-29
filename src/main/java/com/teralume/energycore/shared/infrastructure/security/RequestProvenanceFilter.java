package com.teralume.energycore.shared.infrastructure.security;

import com.teralume.energycore.shared.infrastructure.configuration.CorsConfig;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Verifies the origin of browser writes. Ambiguous browser requests use Spring's CSRF token. */
final class RequestProvenanceFilter extends OncePerRequestFilter {
    private static final String FETCH_SITE = "Sec-Fetch-Site";

    private final CorsConfig origins;
    private final RequestMatcher publicAuthentication;

    RequestProvenanceFilter(CorsConfig origins, RequestMatcher publicAuthentication) {
        this.origins = origins;
        this.publicAuthentication = publicAuthentication;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !CsrfFilter.DEFAULT_CSRF_MATCHER.matches(request);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        response.addHeader(HttpHeaders.VARY, "Origin, Sec-Fetch-Site");
        if (hasVerifiedProvenance(request)) {
            CsrfFilter.skipRequest(request);
        }
        chain.doFilter(request, response);
    }

    private boolean hasVerifiedProvenance(HttpServletRequest request) {
        String origin = request.getHeader(HttpHeaders.ORIGIN);
        if (origin != null) {
            return !"null".equals(origin) && (origins.explicitlyAllowsOrigin(origin) || !CorsUtils.isCorsRequest(request));
        }
        String site = request.getHeader(FETCH_SITE);
        if (site != null) {
            return "same-origin".equals(site);
        }
        // A cookie or referrer without a verifiable origin must pass Spring's token check.
        if (request.getHeader(HttpHeaders.COOKIE) != null || request.getHeader(HttpHeaders.REFERER) != null) {
            return false;
        }
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        return publicAuthentication.matches(request)
                || (authorization != null && authorization.startsWith("Bearer ") && authorization.length() > 7);
    }
}
