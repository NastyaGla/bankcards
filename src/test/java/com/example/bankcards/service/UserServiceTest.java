package com.example.bankcards.service;

import com.example.bankcards.dto.UserResponse;
import com.example.bankcards.entity.Role;
import com.example.bankcards.entity.User;
import com.example.bankcards.exception.NotFoundException;
import com.example.bankcards.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("testuser");
        testUser.setPassword("encodedPass");
        testUser.setEnabled(true);
        testUser.setRole(Role.USER);
    }

    @Test
    void testCreateUserSuccess() {
        when(userRepository.existsByUsername("testuser")).thenReturn(false);
        when(passwordEncoder.encode("password")).thenReturn("encodedPass");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User user = userService.createUser("testuser", "password", Role.USER);

        assertEquals("testuser", user.getUsername());
        assertEquals("encodedPass", user.getPassword());
        assertTrue(user.isEnabled());
        assertEquals(Role.USER, user.getRole());
    }

    @Test
    void testCreateUserAlreadyExists() {
        when(userRepository.existsByUsername("testuser")).thenReturn(true);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> userService.createUser("testuser", "password", Role.USER));
        assertEquals("User already exists", ex.getMessage());
    }

    @Test
    void testGetByUserIdSuccess() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));

        User user = userService.getByUserId(1L);
        assertEquals("testuser", user.getUsername());
    }

    @Test
    void testGetByUserIdNotFound() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> userService.getByUserId(1L));
        assertEquals("User not found: 1", ex.getMessage());
    }

    @Test
    void testGetByUserNameSuccess() {
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));

        User user = userService.getByUserName("testuser");
        assertEquals(1L, user.getId());
    }

    @Test
    void testGetByUserNameNotFound() {
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> userService.getByUserName("testuser"));
        assertEquals("User not found: testuser", ex.getMessage());
    }

    @Test
    void testGetAllUsers() {
        User anotherUser = new User();
        anotherUser.setId(2L);
        anotherUser.setUsername("other");
        anotherUser.setRole(Role.ADMIN);

        when(userRepository.findAll()).thenReturn(List.of(testUser, anotherUser));

        List<UserResponse> responses = userService.getAllUsers();

        assertEquals(2, responses.size());
        assertEquals("testuser", responses.get(0).getUsername());
        assertEquals(Role.ADMIN, responses.get(1).getRole());
    }

    @Test
    void testDeleteUserSuccess() {
        when(userRepository.existsById(1L)).thenReturn(true);

        userService.deleteUser(1L);
    }

    @Test
    void testDeleteUserNotFound() {
        when(userRepository.existsById(1L)).thenReturn(false);

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> userService.deleteUser(1L));
        assertEquals("User not found: 1", ex.getMessage());
    }

    @Test
    void testBlockUserSuccess() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));

        userService.blockUser(1L);

        assertFalse(testUser.isEnabled());
    }

    @Test
    void testBlockUserNotFound() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> userService.blockUser(1L));
        assertEquals("User not found: 1", ex.getMessage());
    }

    @Test
    void testUnblockUserSuccess() {
        testUser.setEnabled(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));

        userService.unblockUser(1L);

        assertTrue(testUser.isEnabled());
    }

    @Test
    void testUnblockUserNotFound() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> userService.unblockUser(1L));
        assertEquals("User not found: 1", ex.getMessage());
    }
}
