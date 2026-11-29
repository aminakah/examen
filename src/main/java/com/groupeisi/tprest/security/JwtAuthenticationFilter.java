package com.groupeisi.tprest.security;

import com.groupeisi.tprest.repository.UserRepository;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Lit "Authorization: Bearer <token>", vérifie le JWT puis recharge le compte en base pour
 * appliquer son rôle ACTUEL (compte supprimé => non authentifié => 401 ; rôle rétrogradé
 * => droits perdus dès la requête suivante). Aucune session n'est créée. Le token n'est jamais journalisé.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    /** Attribut de requête lu par l'entry point pour préciser le message 401. */
    public static final String AUTH_ERROR_ATTRIBUTE = "tp.auth.error";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null) {
            authenticate(request, header);
        }
        chain.doFilter(request, response);
    }

    private void authenticate(HttpServletRequest request, String header) {
        if (!header.startsWith(BEARER_PREFIX)) {
            request.setAttribute(AUTH_ERROR_ATTRIBUTE, "Schéma d'authentification attendu : Bearer");
            return;
        }
        String token = header.substring(BEARER_PREFIX.length()).strip();
        try {
            Long userId = jwtService.extractUserId(token);
            userRepository.findById(userId).ifPresentOrElse(user -> {
                AuthenticatedUser principal = new AuthenticatedUser(user.getId(), user.getEmail(), user.getRole());
                var authentication = new UsernamePasswordAuthenticationToken(
                        principal, null, List.of(new SimpleGrantedAuthority(user.getRole().authority())));
                SecurityContext context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(authentication);
                SecurityContextHolder.setContext(context);
            }, () -> request.setAttribute(AUTH_ERROR_ATTRIBUTE, "Le compte associé au token n'existe plus"));
        } catch (ExpiredJwtException e) {
            request.setAttribute(AUTH_ERROR_ATTRIBUTE, "Token expiré");
        } catch (JwtException | IllegalArgumentException e) {
            request.setAttribute(AUTH_ERROR_ATTRIBUTE, "Token invalide");
        }
    }
}
