package com.zaphire2.userservice.service.impl;

import com.zaphire2.userservice.dto.*;
import com.zaphire2.userservice.entity.User;
import com.zaphire2.userservice.enums.Role;
import com.zaphire2.userservice.exception.DuplicateEmailException;
import com.zaphire2.userservice.exception.InvalidCredentialsException;
import com.zaphire2.userservice.exception.UnauthorizedActionException;
import com.zaphire2.userservice.repository.UserRepository;
import com.zaphire2.userservice.security.JwtUtil;
import com.zaphire2.userservice.service.UserService;
import com.zaphire2.userservice.event.UserRegisteredEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.zaphire2.userservice.config.RabbitMQConfig;
import com.zaphire2.userservice.event.UserDeletedEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.util.StringUtils;

@Service
public class UserServiceImpl implements UserService {

    private static final Logger log =
            LoggerFactory.getLogger(UserServiceImpl.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final RabbitTemplate rabbitTemplate;

    @Value("${admin.secret.key}")
    private String adminSecretKey;

    public UserServiceImpl(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil,
                       RabbitTemplate rabbitTemplate) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        log.info("Registering user: {}", request.getEmail());

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateEmailException(
                    "Email already registered: "
                            + request.getEmail());
        }

        Role role = request.getRole() != null
                ? request.getRole() : Role.JOB_SEEKER;

        if (role == Role.ADMIN) {
            if (request.getAdminSecretKey() == null
                    || !request.getAdminSecretKey()
                    .equals(adminSecretKey)) {
                throw new UnauthorizedActionException(
                        "Invalid admin secret key");
            }
        }

        if (role == Role.RECRUITER
                && !StringUtils.hasText(request.getCompanyName())) {
            throw new UnauthorizedActionException(
                    "Recruiters must provide a company name");
        }

        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(
                request.getPassword()));
        user.setRole(role);
        user.setCompanyName(request.getCompanyName());
        user.setPhoneNumber(request.getPhoneNumber());
        user.setTitle(request.getTitle());
        user.setCity(request.getCity());
        user.setSkills(request.getSkills());
        user.setYearsOfExperience(request.getYearsOfExperience());
        user.setProfileCompleted(isProfileCompleted(user));

        userRepository.save(user);
        log.info("User registered: {}", user.getEmail());
        publishUserRegisteredEvent(user);

        String token = jwtUtil.generateToken(
                user.getEmail(), user.getRole().name());
        return new AuthResponse(token, user.getEmail(),
                user.getRole().name(), user.getName(),
                user.getCompanyName(), "Registered successfully");
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        log.info("Login attempt: {}", request.getEmail());

        User user = userRepository
                .findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new InvalidCredentialsException(
                                "Invalid email or password"));

        if (!passwordEncoder.matches(
                request.getPassword(), user.getPassword())) {
            throw new InvalidCredentialsException(
                    "Invalid email or password");
        }

        log.info("Login successful: {}", user.getEmail());
        String token = jwtUtil.generateToken(
                user.getEmail(), user.getRole().name());
        return new AuthResponse(token, user.getEmail(),
                user.getRole().name(), user.getName(),
                user.getCompanyName(), "Login successful");
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserResponse> getAllUsers(String role,
                                          int page, int size) {
        log.info("Admin fetching all users page: {} size: {}",
                page, size);

        if (!"ADMIN".equals(role)) {
            throw new UnauthorizedActionException(
                    "Only admins can view all users");
        }

        Pageable pageable = PageRequest.of(page, size,
                Sort.by("id").descending());
        return userRepository.findAll(pageable)
                .map(this::toUserResponse);
    }

    @Override
    @Transactional
    public void deleteUser(String email, String role) {
        log.info("Admin deleting user: {}", email);

        if (!"ADMIN".equals(role)) {
            throw new UnauthorizedActionException(
                    "Only admins can delete users");
        }

        if (!userRepository.existsByEmail(email)) {
            throw new RuntimeException(
                    "User not found: " + email);
        }

        userRepository.deleteByEmail(email);
        log.info("User deleted from DB: {}", email);

        // Publish event to delete all applications
        try {
            UserDeletedEvent event = new UserDeletedEvent(email);
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.EXCHANGE,
                    RabbitMQConfig.USER_DELETED_ROUTING_KEY,
                    event);
            log.info("UserDeletedEvent published for: {}", email);
        } catch (Exception e) {
            log.error("Failed to publish UserDeletedEvent: {}",
                    e.getMessage());
        }
    }

    @Override
    public UserProfileResponse getProfile(String email) {
        log.info("Fetching profile for user: {}", email);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException(
                        "User not found: " + email));

        log.info("Profile fetched successfully for: {}", email);
        return UserProfileResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole().name())
                .companyName(user.getCompanyName())
                .phoneNumber(user.getPhoneNumber())
                .title(user.getTitle())
                .city(user.getCity())
                .bio(user.getBio())
                .skills(user.getSkills())
                .yearsOfExperience(user.getYearsOfExperience())
                .profileCompleted(user.getProfileCompleted())
                .build();
    }

    @Override
    @Transactional
    public UserProfileResponse updateProfile(
            String email,
            UpdateProfileRequest request) {
        log.info("Updating profile for user: {}", email);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException(
                        "User not found: " + email));

        if (StringUtils.hasText(request.getName())) {
            user.setName(request.getName());
        }
        if (request.getCompanyName() != null) {
            user.setCompanyName(request.getCompanyName());
        }
        if (request.getPhoneNumber() != null) {
            user.setPhoneNumber(request.getPhoneNumber());
        }
        if (request.getTitle() != null) {
            user.setTitle(request.getTitle());
        }
        if (request.getCity() != null) {
            user.setCity(request.getCity());
        }
        if (request.getBio() != null) {
            user.setBio(request.getBio());
        }
        if (request.getSkills() != null) {
            user.setSkills(request.getSkills());
        }
        if (request.getYearsOfExperience() != null) {
            user.setYearsOfExperience(request.getYearsOfExperience());
        }

        user.setProfileCompleted(isProfileCompleted(user));
        User saved = userRepository.save(user);
        return toProfileResponse(saved);
    }

    private UserResponse toUserResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole().name(),
                user.getCompanyName(),
                user.getTitle(),
                user.getCity(),
                user.getProfileCompleted());
    }

    private UserProfileResponse toProfileResponse(User user) {
        return UserProfileResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole().name())
                .companyName(user.getCompanyName())
                .phoneNumber(user.getPhoneNumber())
                .title(user.getTitle())
                .city(user.getCity())
                .bio(user.getBio())
                .skills(user.getSkills())
                .yearsOfExperience(user.getYearsOfExperience())
                .profileCompleted(user.getProfileCompleted())
                .build();
    }

    private boolean isProfileCompleted(User user) {
        boolean hasContact = StringUtils.hasText(user.getPhoneNumber())
                && StringUtils.hasText(user.getCity());
        boolean hasRoleSpecificDetails =
                user.getRole() == Role.RECRUITER
                        ? StringUtils.hasText(user.getCompanyName())
                        : StringUtils.hasText(user.getSkills())
                        || user.getYearsOfExperience() != null;
        return hasContact && hasRoleSpecificDetails;
    }

    private void publishUserRegisteredEvent(User user) {
        try {
            UserRegisteredEvent event = new UserRegisteredEvent(
                    user.getEmail(),
                    user.getName(),
                    user.getRole().name(),
                    user.getCompanyName()
            );
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.EXCHANGE,
                    RabbitMQConfig.USER_REGISTERED_ROUTING_KEY,
                    event);
            log.info("UserRegisteredEvent published for: {}",
                    user.getEmail());
        } catch (Exception e) {
            log.error("Failed to publish UserRegisteredEvent: {}",
                    e.getMessage());
        }
    }
}
