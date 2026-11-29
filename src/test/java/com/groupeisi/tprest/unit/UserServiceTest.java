package com.groupeisi.tprest.unit;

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
import com.groupeisi.tprest.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceTest {

    private UserRepository repository;
    private PasswordEncoder encoder;
    private UserService service;

    @BeforeEach
    void setUp() {
        repository = mock(UserRepository.class);
        encoder = new BCryptPasswordEncoder(4);
        service = new UserService(repository, encoder);
        when(repository.saveAndFlush(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void registerAlwaysAssignsUserRoleAndHashesPassword() {
        UserResponse r = service.register(new RegisterRequest("Awa", "awa@example.com", "  secret pass "));
        assertThat(r.role()).isEqualTo(Role.USER);
        verify(repository).saveAndFlush(org.mockito.ArgumentMatchers.argThat(u ->
                u.getPasswordHash().startsWith("$2") && encoder.matches("  secret pass ", u.getPasswordHash())));
    }

    @Test
    void createRejectsDuplicateEmail() {
        when(repository.existsByEmail("awa@example.com")).thenReturn(true);
        assertThatThrownBy(() -> service.create(new UserCreateRequest("Awa", "AWA@example.com", "password1", Role.ADMIN)))
                .isInstanceOf(EmailAlreadyUsedException.class);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void updateWithoutPasswordKeepsExistingHash() {
        User existing = new User("Awa", "awa@example.com", "$2a$10$hashExistantInchange", Role.USER);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        service.update(1L, new UserUpdateRequest("Awa Diop", "awa@example.com", Role.ADMIN));
        assertThat(existing.getPasswordHash()).isEqualTo("$2a$10$hashExistantInchange");
        assertThat(existing.getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    void updateWithPasswordHashesNewValue() {
        User existing = new User("Awa", "awa@example.com", "$2a$10$ancien", Role.USER);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        UserUpdateRequest req = new UserUpdateRequest("Awa", "awa@example.com", Role.USER);
        req.setPassword("nouveau mot de passe");
        service.update(1L, req);
        assertThat(encoder.matches("nouveau mot de passe", existing.getPasswordHash())).isTrue();
    }

    @Test
    void updateWithExplicitNullPasswordIsRejectedWithoutChange() {
        User existing = new User("Awa", "awa@example.com", "$2a$10$ancien", Role.USER);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        UserUpdateRequest req = new UserUpdateRequest("Autre", "awa@example.com", Role.ADMIN);
        req.setPassword(null);
        assertThatThrownBy(() -> service.update(1L, req)).isInstanceOf(FieldValidationException.class);
        assertThat(existing.getName()).isEqualTo("Awa");
        assertThat(existing.getRole()).isEqualTo(Role.USER);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void updateRejectsEmailOfAnotherAccountButAllowsOwnEmail() {
        User existing = new User("Awa", "awa@example.com", "$2a$10$x", Role.USER);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(repository.existsByEmailAndIdNot("autre@example.com", 1L)).thenReturn(true);
        assertThatThrownBy(() -> service.update(1L, new UserUpdateRequest("Awa", "AUTRE@example.com", Role.USER)))
                .isInstanceOf(EmailAlreadyUsedException.class);
        service.update(1L, new UserUpdateRequest("Awa", "awa@example.com", Role.USER));
        verify(repository).saveAndFlush(existing);
    }

    @Test
    void updateOfMissingUserIs404() {
        when(repository.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.update(9L, new UserUpdateRequest("Awa", "a@example.com", Role.USER)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void bootstrapDoesNothingWhenAdminExists() {
        when(repository.existsByRole(Role.ADMIN)).thenReturn(true);
        assertThat(service.bootstrapAdmin(new UserCreateRequest("Admin", "admin@example.com", "password1", Role.ADMIN))).isFalse();
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void bootstrapStopsWhenEmailAlreadyTaken() {
        when(repository.existsByRole(Role.ADMIN)).thenReturn(false);
        when(repository.existsByEmail("admin@example.com")).thenReturn(true);
        assertThatThrownBy(() -> service.bootstrapAdmin(
                new UserCreateRequest("Admin", "admin@example.com", "password1", Role.ADMIN)))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("déjà utilisé");
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void bootstrapCreatesAdminWhenNoneExists() {
        assertThat(service.bootstrapAdmin(new UserCreateRequest("Admin", "admin@example.com", "password1", Role.ADMIN))).isTrue();
        verify(repository).saveAndFlush(org.mockito.ArgumentMatchers.argThat(u -> u.getRole() == Role.ADMIN));
    }
}
