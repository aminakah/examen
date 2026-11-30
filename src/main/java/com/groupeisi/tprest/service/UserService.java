package com.groupeisi.tprest.service;

import com.groupeisi.tprest.dto.RegisterRequest;
import com.groupeisi.tprest.dto.UserCreateRequest;
import com.groupeisi.tprest.dto.UserResponse;
import com.groupeisi.tprest.dto.UserUpdateRequest;
import com.groupeisi.tprest.entity.Role;
import com.groupeisi.tprest.entity.User;
import com.groupeisi.tprest.exception.EmailAlreadyUsedException;
import com.groupeisi.tprest.exception.FieldValidationException;
import com.groupeisi.tprest.exception.ResourceNotFoundException;
import com.groupeisi.tprest.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class UserService {

    private static final String USER = "Utilisateur";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UserResponse register(RegisterRequest request) {
        return UserResponse.from(createAccount(request.name(), request.email(), request.password(), Role.USER));
    }

    public UserResponse create(UserCreateRequest request) {
        return UserResponse.from(createAccount(request.name(), request.email(), request.password(), request.role()));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAll() {
        return userRepository.findAll(Sort.by("id")).stream().map(UserResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        return UserResponse.from(getOrThrow(id));
    }

    public UserResponse update(Long id, UserUpdateRequest request) {
        if (request.isPasswordProvided() && request.getPassword() == null) {
            throw new FieldValidationException("password", "Le mot de passe ne peut pas être null lorsqu'il est fourni");
        }
        User user = getOrThrow(id);
        if (userRepository.existsByEmailAndIdNot(request.getEmail(), id)) {
            throw new EmailAlreadyUsedException();
        }
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setRole(request.getRole());
        if (request.isPasswordProvided()) {
            user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }
        return UserResponse.from(userRepository.saveAndFlush(user));
    }

    public void delete(Long id) {
        User user = getOrThrow(id);
        userRepository.delete(user);
    }

    public boolean bootstrapAdmin(UserCreateRequest request) {
        if (userRepository.existsByRole(Role.ADMIN)) {
            return false;
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalStateException("Initialisation ADMIN arrêtée : l'email choisi est déjà utilisé par un compte "
                    + "existant. Aucun compte n'a été promu ni modifié. Choisissez un autre BOOTSTRAP_ADMIN_EMAIL.");
        }
        createAccount(request.name(), request.email(), request.password(), Role.ADMIN);
        return true;
    }

    private User createAccount(String name, String email, String rawPassword, Role role) {
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyUsedException();
        }
        User user = new User(name, email, passwordEncoder.encode(rawPassword), role);
        return userRepository.saveAndFlush(user);
    }

    private User getOrThrow(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException(USER, id));
    }
}
