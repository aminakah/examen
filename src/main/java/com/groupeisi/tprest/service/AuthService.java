package com.groupeisi.tprest.service;

import com.groupeisi.tprest.dto.LoginRequest;
import com.groupeisi.tprest.dto.LoginResponse;
import com.groupeisi.tprest.entity.User;
import com.groupeisi.tprest.exception.InvalidCredentialsException;
import com.groupeisi.tprest.repository.UserRepository;
import com.groupeisi.tprest.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    // même temps de réponse si l'email est inconnu
    private final String dummyHash;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.dummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        Optional<User> user = userRepository.findByEmail(request.email());
        String hash = user.map(User::getPasswordHash).orElse(dummyHash);
        boolean matches;
        try {
            matches = passwordEncoder.matches(request.password(), hash);
        } catch (IllegalArgumentException e) {
            matches = false;
        }
        if (user.isEmpty() || !matches) {
            throw new InvalidCredentialsException();
        }
        return LoginResponse.bearer(jwtService.generateToken(user.get().getId()), jwtService.getTtlSeconds());
    }
}
