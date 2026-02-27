package com.example.smartlibrary.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.smartlibrary.dto.AssignRoleRequest;
import com.example.smartlibrary.dto.AuthResponse;
import com.example.smartlibrary.dto.LoginRequest;
import com.example.smartlibrary.dto.RegisterRequest;
import com.example.smartlibrary.dto.UserResponse;
import com.example.smartlibrary.exception.BusinessException;
import com.example.smartlibrary.exception.UnauthorizedException;
import com.example.smartlibrary.model.User;
import com.example.smartlibrary.model.UserRole;
import com.example.smartlibrary.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerShouldCreateReaderForRegularEmail() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Aruzhan");
        request.setEmail("aruzhan@example.com");
        request.setPassword("123456");

        when(userRepository.existsByEmailIgnoreCase("aruzhan@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId("u1");
            return u;
        });

        AuthResponse response = authService.register(request);

        assertNotNull(response.getToken());
        assertEquals("u1", response.getUserId());
        assertEquals(UserRole.READER, response.getRole());
    }

    @Test
    void registerShouldFailWhenEmailAlreadyExists() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Aruzhan");
        request.setEmail("aruzhan@example.com");
        request.setPassword("123456");
        when(userRepository.existsByEmailIgnoreCase("aruzhan@example.com")).thenReturn(true);

        assertThrows(BusinessException.class, () -> authService.register(request));
    }

    @Test
    void loginShouldReturnSessionForValidCredentials() {
        LoginRequest request = new LoginRequest();
        request.setEmail("reader@example.com");
        request.setPassword("secret123");

        User user = new User("Reader", "reader@example.com",
                new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("secret123"),
                UserRole.READER, Instant.now());
        user.setId("u2");
        when(userRepository.findByEmailIgnoreCase("reader@example.com")).thenReturn(Optional.of(user));

        AuthResponse response = authService.login(request);

        assertEquals("u2", response.getUserId());
        assertEquals(UserRole.READER, response.getRole());
        assertNotNull(response.getToken());
    }

    @Test
    void requireAnyRoleShouldFailForMissingToken() {
        assertThrows(UnauthorizedException.class, () -> authService.requireAnyRole("", UserRole.ADMIN));
    }

    @Test
    void assignRoleShouldUpdateTargetRoleForSuperAdmin() {
        User superAdmin = new User("Owner", "blebpio@gmail.com", "hash", UserRole.SUPER_ADMIN, Instant.now());
        superAdmin.setId("sa");
        User target = new User("N", "n@example.com", "hash", UserRole.READER, Instant.now());
        target.setId("u3");

        when(userRepository.findByEmailIgnoreCase("blebpio@gmail.com")).thenReturn(Optional.of(superAdmin));
        when(userRepository.findById("sa")).thenReturn(Optional.of(superAdmin));
        when(userRepository.findById("u3")).thenReturn(Optional.of(target));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        LoginRequest login = new LoginRequest();
        login.setEmail("blebpio@gmail.com");
        login.setPassword("admin123");
        superAdmin.setPasswordHash(new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("admin123"));
        AuthResponse session = authService.login(login);

        AssignRoleRequest req = new AssignRoleRequest();
        req.setRole(UserRole.ADMIN);
        UserResponse response = authService.assignRole(session.getToken(), "u3", req);

        assertEquals(UserRole.ADMIN, response.getRole());
        verify(userRepository).save(target);
    }

    @Test
    void listUsersShouldReturnMappedResponsesForSuperAdmin() {
        User superAdmin = new User("Owner", "blebpio@gmail.com", "hash", UserRole.SUPER_ADMIN, Instant.now());
        superAdmin.setId("sa");
        superAdmin.setPasswordHash(new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("admin123"));
        User user = new User("Aruzhan", "aruzhan@example.com", "hash", UserRole.READER, Instant.now());
        user.setId("u4");

        when(userRepository.findByEmailIgnoreCase("blebpio@gmail.com")).thenReturn(Optional.of(superAdmin));
        when(userRepository.findById("sa")).thenReturn(Optional.of(superAdmin));
        when(userRepository.findAll()).thenReturn(List.of(superAdmin, user));

        LoginRequest login = new LoginRequest();
        login.setEmail("blebpio@gmail.com");
        login.setPassword("admin123");
        AuthResponse session = authService.login(login);

        List<UserResponse> users = authService.listUsers(session.getToken());

        assertEquals(2, users.size());
        assertEquals("u4", users.get(1).getId());
    }
}
