package com.zaphire2.userservice.service;

import com.zaphire2.userservice.dto.AuthResponse;
import com.zaphire2.userservice.dto.LoginRequest;
import com.zaphire2.userservice.dto.RegisterRequest;
import com.zaphire2.userservice.dto.UpdateProfileRequest;
import com.zaphire2.userservice.dto.UserProfileResponse;
import com.zaphire2.userservice.entity.User;
import com.zaphire2.userservice.enums.Role;
import com.zaphire2.userservice.exception.UnauthorizedActionException;
import com.zaphire2.userservice.repository.UserRepository;
import com.zaphire2.userservice.security.JwtUtil;
import com.zaphire2.userservice.service.impl.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private UserServiceImpl userService;

    private User mockUser;
    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(
                userService, "adminSecretKey", "ZapcomAdmin@2024");

        mockUser = new User();
        mockUser.setId(1L);
        mockUser.setName("Diya");
        mockUser.setEmail("diya@gmail.com");
        mockUser.setPassword("encodedPassword");
        mockUser.setRole(Role.JOB_SEEKER);

        registerRequest = new RegisterRequest();
        registerRequest.setName("Diya");
        registerRequest.setEmail("diya@gmail.com");
        registerRequest.setPassword("password123");
        registerRequest.setRole(Role.JOB_SEEKER);

        loginRequest = new LoginRequest();
        loginRequest.setEmail("diya@gmail.com");
        loginRequest.setPassword("password123");
    }

    @Test
    void register_ReturnsRichAuthResponse_ForJobSeeker() {
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> {
                    User user = invocation.getArgument(0);
                    user.setId(1L);
                    return user;
                });
        when(jwtUtil.generateToken("diya@gmail.com", "JOB_SEEKER"))
                .thenReturn("mockToken");

        AuthResponse response = userService.register(registerRequest);

        assertEquals("mockToken", response.getToken());
        assertEquals("Diya", response.getName());
        assertNull(response.getCompanyName());
        assertEquals("Registered successfully", response.getMessage());
        verify(rabbitTemplate, times(1))
                .convertAndSend(any(String.class), any(String.class), any(Object.class));
    }

    @Test
    void register_RejectsRecruiterWithoutCompanyName() {
        registerRequest.setRole(Role.RECRUITER);
        when(userRepository.existsByEmail(anyString())).thenReturn(false);

        assertThrows(UnauthorizedActionException.class, () ->
                userService.register(registerRequest));
    }

    @Test
    void register_RejectsAdminWithWrongSecret() {
        registerRequest.setRole(Role.ADMIN);
        registerRequest.setAdminSecretKey("wrong-key");
        when(userRepository.existsByEmail(anyString())).thenReturn(false);

        assertThrows(UnauthorizedActionException.class, () ->
                userService.register(registerRequest));
    }

    @Test
    void login_ReturnsProfileFields_ForRecruiter() {
        mockUser.setRole(Role.RECRUITER);
        mockUser.setCompanyName("ZapHire");

        when(userRepository.findByEmail("diya@gmail.com"))
                .thenReturn(Optional.of(mockUser));
        when(passwordEncoder.matches("password123", "encodedPassword"))
                .thenReturn(true);
        when(jwtUtil.generateToken("diya@gmail.com", "RECRUITER"))
                .thenReturn("mockToken");

        AuthResponse response = userService.login(loginRequest);

        assertEquals("RECRUITER", response.getRole());
        assertEquals("Diya", response.getName());
        assertEquals("ZapHire", response.getCompanyName());
    }

    @Test
    void updateProfile_MarksCandidateProfileComplete() {
        UpdateProfileRequest request = new UpdateProfileRequest();
        request.setPhoneNumber("9876543210");
        request.setCity("Hyderabad");
        request.setSkills("Java, Spring Boot");
        request.setYearsOfExperience(3);

        when(userRepository.findByEmail("diya@gmail.com"))
                .thenReturn(Optional.of(mockUser));
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserProfileResponse response = userService.updateProfile(
                "diya@gmail.com", request);

        assertEquals("Hyderabad", response.getCity());
        assertTrue(response.getProfileCompleted());
    }
}
