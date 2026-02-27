package com.example.smartlibrary.service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.smartlibrary.dto.AssignRoleRequest;
import com.example.smartlibrary.dto.AuthResponse;
import com.example.smartlibrary.dto.LoginRequest;
import com.example.smartlibrary.dto.RegisterRequest;
import com.example.smartlibrary.dto.UserResponse;
import com.example.smartlibrary.exception.BusinessException;
import com.example.smartlibrary.exception.NotFoundException;
import com.example.smartlibrary.exception.UnauthorizedException;
import com.example.smartlibrary.model.User;
import com.example.smartlibrary.model.UserRole;
import com.example.smartlibrary.repository.UserRepository;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final String SUPER_ADMIN_EMAIL = "blebpio@gmail.com";

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final Map<String, String> tokenToUserId = new ConcurrentHashMap<>();

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public AuthResponse register(RegisterRequest request) {
        validateRegisterRequest(request);

        String normalizedEmail = request.getEmail().trim().toLowerCase();
        log.info("Пайдаланушыны тіркеу: email={}", normalizedEmail);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            log.warn("Тіркеу қабылданбады, email бұрыннан бар: {}", normalizedEmail);
            throw new BusinessException("Бұл email бойынша аккаунт бұрыннан бар");
        }

        UserRole role = isSuperAdminEmail(normalizedEmail) ? UserRole.SUPER_ADMIN : UserRole.READER;
        User user = new User(
                request.getName().trim(),
                normalizedEmail,
                passwordEncoder.encode(request.getPassword()),
                role,
                Instant.now());

        User saved = userRepository.save(user);
        log.info("Пайдаланушы тіркелді: id={}, role={}", saved.getId(), saved.getRole());
        return issueSession(saved);
    }

    public AuthResponse login(LoginRequest request) {
        if (request == null || request.getEmail() == null || request.getEmail().isBlank() || request.getPassword() == null
                || request.getPassword().isBlank()) {
            throw new BusinessException("Email және құпиясөз міндетті");
        }

        String normalizedEmail = request.getEmail().trim().toLowerCase();
        log.info("Кіру әрекеті: email={}", normalizedEmail);
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Email немесе құпиясөз қате"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new UnauthorizedException("Email немесе құпиясөз қате");
        }

        if (isSuperAdminEmail(normalizedEmail) && user.getRole() != UserRole.SUPER_ADMIN) {
            user.setRole(UserRole.SUPER_ADMIN);
            user = userRepository.save(user);
            log.info("Рөл SUPER_ADMIN деңгейіне көтерілді: userId={}", user.getId());
        }

        log.info("Сәтті кіру: userId={}, role={}", user.getId(), user.getRole());
        return issueSession(user);
    }

    public List<UserResponse> listUsers(String token) {
        User requester = requireAuthenticatedUser(token);
        requireSuperAdmin(requester);
        return userRepository.findAll().stream().map(this::toUserResponse).toList();
    }

    public UserResponse me(String token) {
        return toUserResponse(requireAuthenticatedUser(token));
    }

    public UserResponse assignRole(String token, String userId, AssignRoleRequest request) {
        User requester = requireAuthenticatedUser(token);
        requireSuperAdmin(requester);

        if (request == null || request.getRole() == null) {
            throw new BusinessException("role міндетті");
        }
        if (request.getRole() != UserRole.ADMIN && request.getRole() != UserRole.LIBRARIAN) {
            throw new BusinessException("SUPER_ADMIN тек ADMIN немесе LIBRARIAN рөлін тағайындай алады");
        }

        User target = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пайдаланушы табылмады: " + userId));

        if (isSuperAdminEmail(target.getEmail())) {
            throw new BusinessException("Бұл аккаунттың SUPER_ADMIN рөлін өзгертуге болмайды");
        }

        target.setRole(request.getRole());
        return toUserResponse(userRepository.save(target));
    }

    private AuthResponse issueSession(User user) {
        String token = UUID.randomUUID().toString();
        tokenToUserId.put(token, user.getId());
        log.info("Сессия ашылды: userId={}", user.getId());
        return new AuthResponse(token, user.getId(), user.getName(), user.getEmail(), user.getRole());
    }

    public User requireAuthenticatedUser(String token) {
        if (token == null || token.isBlank()) {
            throw new UnauthorizedException("X-Auth-Token тақырыбы міндетті");
        }

        String userId = tokenToUserId.get(token);
        if (userId == null) {
            throw new UnauthorizedException("Токен жарамсыз немесе мерзімі өткен");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("Токенге байланысты пайдаланушы табылмады"));
        return migrateMemberRoleIfNeeded(user);
    }

    public User requireAnyRole(String token, UserRole... allowedRoles) {
        User user = requireAuthenticatedUser(token);
        for (UserRole allowedRole : allowedRoles) {
            if (user.getRole() == allowedRole) {
                return user;
            }
        }
        throw new UnauthorizedException("Бұл әрекетке рұқсатыңыз жоқ");
    }

    private void requireSuperAdmin(User requester) {
        if (requester.getRole() != UserRole.SUPER_ADMIN) {
            throw new UnauthorizedException("Бұл әрекетті тек SUPER_ADMIN орындай алады");
        }
    }

    private void validateRegisterRequest(RegisterRequest request) {
        if (request == null) {
            throw new BusinessException("Тіркелу деректері міндетті");
        }
        if (request.getName() == null || request.getName().isBlank()) {
            throw new BusinessException("Аты міндетті");
        }
        if (request.getEmail() == null || request.getEmail().isBlank()) {
            throw new BusinessException("Email міндетті");
        }
        if (!request.getEmail().contains("@")) {
            throw new BusinessException("Email форматы қате");
        }
        if (request.getPassword() == null || request.getPassword().isBlank()) {
            throw new BusinessException("Құпиясөз міндетті");
        }
        if (request.getPassword().length() < 6) {
            throw new BusinessException("Құпиясөз кемінде 6 таңбадан тұруы керек");
        }
    }

    private boolean isSuperAdminEmail(String email) {
        return SUPER_ADMIN_EMAIL.equalsIgnoreCase(email);
    }

    private User migrateMemberRoleIfNeeded(User user) {
        if (user.getRole() == UserRole.MEMBER) {
            user.setRole(UserRole.READER);
            return userRepository.save(user);
        }
        return user;
    }

    private UserResponse toUserResponse(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}
