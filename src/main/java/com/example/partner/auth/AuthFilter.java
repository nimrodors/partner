package com.example.partner.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class AuthFilter extends OncePerRequestFilter {


    private static final Logger logger = LoggerFactory.getLogger(AuthFilter.class);

    private JwtUtilValidateToken jwtUtilValidateToken;

    public AuthFilter(JwtUtilValidateToken jwtUtilValidateToken) {
        this.jwtUtilValidateToken = jwtUtilValidateToken;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");
        String token = null;

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7);
        }

        if (token == null || !jwtUtilValidateToken.validateToken(token)) {
            logger.warn("Invalid or missing JWT token for request: {}", request.getRequestURI());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("errorCode", 90000);
            error.put("message", "Unauthorized access: Invalid or missing JWT token");
            new ObjectMapper().writeValue(response.getWriter(), error);
            return;
        } else {
            logger.debug("JWT authentication successful for request: {}", request.getRequestURI());
            filterChain.doFilter(request, response);
        }
    }
}
