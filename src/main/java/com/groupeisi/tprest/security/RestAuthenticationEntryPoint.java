package com.groupeisi.tprest.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/** 401 JSON : token absent, invalide, expiré ou compte supprimé. */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final JsonErrorWriter writer;

    public RestAuthenticationEntryPoint(JsonErrorWriter writer) {
        this.writer = writer;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException ex)
            throws IOException {
        Object detail = request.getAttribute(JwtAuthenticationFilter.AUTH_ERROR_ATTRIBUTE);
        String message = detail != null ? detail.toString() : "Authentification requise";
        response.setHeader("WWW-Authenticate", "Bearer");
        writer.write(request, response, HttpServletResponse.SC_UNAUTHORIZED, message);
    }
}
