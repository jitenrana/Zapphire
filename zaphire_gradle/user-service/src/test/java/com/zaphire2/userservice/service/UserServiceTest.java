package com.zaphire2.userservice.service;

import com.zaphire2.userservice.dto.AuthResponse;
import com.zaphire2.userservice.dto.LoginRequest;
import com.zaphire2.userservice.dto.RegisterRequest;
import com.zaphire2.userservice.entity.User;
import com.zaphire2.userservice.enums.Role;
import com.zaphire2.userservice.exception.DuplicateEmailException;
import com.zaphire2.userservice.exception.InvalidCredentialsException;
import com.zaphire2.userservice.exception.UnauthorizedActionException;
import com.zaphire2.userservice.repository.UserRepository;
import com.zaphire2.userservice.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {


    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private com.zaphire2.userservice.service.UserService userService;

    private User mockUser;
    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(userService,
                "adminSecretKey", "ZapcomAdmin@2024");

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

    // ─── Register tests ──────────────────────────────────────────────

    @Test
    void register_Success_WhenJobSeekerRegisters() {
        when(userRepository.existsByEmail(anyString()))
                .thenReturn(false);
        when(passwordEncoder.encode(anyString()))
                .thenReturn("encodedPassword");
        when(userRepository.save(any(User.class)))
                .thenReturn(mockUser);
        when(jwtUtil.generateToken(anyString(), anyString()))
                .thenReturn("mockToken");

        AuthResponse response = userService.register(registerRequest);

        assertNotNull(response);
        assertEquals("diya@gmail.com", response.getEmail());
        assertEquals("JOB_SEEKER", response.getRole());
        assertEquals("mockToken", response.getToken());
        assertEquals("Registered successfully", response.getMessage());
        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    void register_Success_WhenRoleIsNull_DefaultsToJobSeeker() {
        registerRequest.setRole(null);
        when(userRepository.existsByEmail(anyString()))
                .thenReturn(false);
        when(passwordEncoder.encode(anyString()))
                .thenReturn("encodedPassword");
        when(userRepository.save(any(User.class)))
                .thenReturn(mockUser);
        when(jwtUtil.generateToken(anyString(), anyString()))
                .thenReturn("mockToken");

        AuthResponse response = userService.register(registerRequest);

        assertNotNull(response);
        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    void register_ThrowsDuplicate_WhenEmailAlreadyExists() {
        when(userRepository.existsByEmail("diya@gmail.com"))
                .thenReturn(true);

        assertThrows(DuplicateEmailException.class, () ->
                userService.register(registerRequest));

        verify(userRepository, never()).save(any());
    }

    @Test
    void register_Success_WhenAdminRegistersWithCorrectKey() {
        registerRequest.setRole(Role.ADMIN);
        registerRequest.setAdminSecretKey("ZapcomAdmin@2024");

        User adminUser = new User();
        adminUser.setId(2L);
        adminUser.setEmail("admin@zaphire.com");
        adminUser.setRole(Role.ADMIN);
        adminUser.setPassword("encoded");

        when(userRepository.existsByEmail(anyString()))
                .thenReturn(false);
        when(passwordEncoder.encode(anyString()))
                .thenReturn("encoded");
        when(userRepository.save(any(User.class)))
                .thenReturn(adminUser);
        when(jwtUtil.generateToken(anyString(), anyString()))
                .thenReturn("adminToken");

        AuthResponse response = userService.register(registerRequest);

        assertNotNull(response);
        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    void register_ThrowsUnauthorized_WhenAdminKeyWrong() {
        registerRequest.setRole(Role.ADMIN);
        registerRequest.setAdminSecretKey("wrongKey");

        when(userRepository.existsByEmail(anyString()))
                .thenReturn(false);

        assertThrows(UnauthorizedActionException.class, () ->
                userService.register(registerRequest));

        verify(userRepository, never()).save(any());
    }

    @Test
    void register_ThrowsUnauthorized_WhenAdminKeyMissing() {
        registerRequest.setRole(Role.ADMIN);
        registerRequest.setAdminSecretKey(null);

        when(userRepository.existsByEmail(anyString()))
                .thenReturn(false);

        assertThrows(UnauthorizedActionException.class, () ->
                userService.register(registerRequest));

        verify(userRepository, never()).save(any());
    }

    // ─── Login tests ─────────────────────────────────────────────────

    @Test
    void login_Success_WhenCredentialsAreCorrect() {
        when(userRepository.findByEmail("diya@gmail.com"))
                .thenReturn(Optional.of(mockUser));
        when(passwordEncoder.matches("password123",
                "encodedPassword")).thenReturn(true);
        when(jwtUtil.generateToken(anyString(), anyString()))
                .thenReturn("mockToken");

        AuthResponse response = userService.login(loginRequest);

        assertNotNull(response);
        assertEquals("diya@gmail.com", response.getEmail());
        assertEquals("mockToken", response.getToken());
        assertEquals("Login successful", response.getMessage());
    }

    @Test
    void login_ThrowsException_WhenEmailNotFound() {
        when(userRepository.findByEmail("diya@gmail.com"))
                .thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class, () ->
                userService.login(loginRequest));

        verify(jwtUtil, never())
                .generateToken(anyString(), anyString());
    }

    @Test
    void login_ThrowsException_WhenPasswordWrong() {
        when(userRepository.findByEmail("diya@gmail.com"))
                .thenReturn(Optional.of(mockUser));
        when(passwordEncoder.matches(anyString(), anyString()))
                .thenReturn(false);

        assertThrows(InvalidCredentialsException.class, () ->
                userService.login(loginRequest));

        verify(jwtUtil, never())
                .generateToken(anyString(), anyString());
    }

    @Test
    void login_Success_WhenAdminLogsIn() {
        User adminUser = new User();
        adminUser.setId(2L);
        adminUser.setEmail("admin@zaphire.com");
        adminUser.setPassword("encodedAdminPass");
        adminUser.setRole(Role.ADMIN);

        LoginRequest adminLogin = new LoginRequest();
        adminLogin.setEmail("admin@zaphire.com");
        adminLogin.setPassword("admin123");

        when(userRepository.findByEmail("admin@zaphire.com"))
                .thenReturn(Optional.of(adminUser));
        when(passwordEncoder.matches("admin123",
                "encodedAdminPass")).thenReturn(true);
        when(jwtUtil.generateToken(anyString(), anyString()))
                .thenReturn("adminToken");

        AuthResponse response = userService.login(adminLogin);

        assertNotNull(response);
        assertEquals("ADMIN", response.getRole());
        assertEquals("adminToken", response.getToken());
    }
}