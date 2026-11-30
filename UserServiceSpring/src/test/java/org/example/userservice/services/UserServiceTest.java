package org.example.userservice.services;

import org.example.userservice.dto.UserRequest;
import org.example.userservice.dto.UserResponse;
import org.example.userservice.entity.User;
import org.example.userservice.exception.EmailAlreadyExistsException;
import org.example.userservice.exception.UserNotFoundException;
import org.example.userservice.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    //createUser

    @Test
    void createUser_validData_savesTrimmedNameAndLowercasedEmail() {
        when(userRepository.existsByEmail("ivan@mail.com")).thenReturn(false);

        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse result = userService.createUser(new UserRequest("  Иван  ", "IVAN@Mail.COM", 25));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertEquals("Иван", saved.getName());
        assertEquals("ivan@mail.com", saved.getEmail());
        assertEquals(25, saved.getAge());
        assertEquals("Иван", result.name());
        assertEquals("ivan@mail.com", result.email());
    }

    @Test
    void createUser_emailAlreadyExists_throwsAndDoesNotSave() {
        when(userRepository.existsByEmail("ivan@mail.com")).thenReturn(true);

        assertThrows(EmailAlreadyExistsException.class,
                () -> userService.createUser(new UserRequest("Иван", "ivan@mail.com", 25)));

        verify(userRepository, never()).save(any(User.class));
    }

    //getUserById

    @Test
    void getUserById_userExists_returnsResponse() {
        User user = new User("Иван", "ivan@mail.com", 25);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserResponse result = userService.getUserById(1L);

        assertEquals("Иван", result.name());
        assertEquals("ivan@mail.com", result.email());
        assertEquals(25, result.age());
    }

    @Test
    void getUserById_userNotFound_throwsException() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> userService.getUserById(999L));
    }

    //getAllUsers

    @Test
    void getAllUsers_twoUsers_returnsTwoResponses() {
        when(userRepository.findAll()).thenReturn(List.of(
                new User("Иван", "ivan@mail.com", 25),
                new User("Пётр", "petr@mail.com", 30)));

        List<UserResponse> result = userService.getAllUsers();

        assertEquals(2, result.size());
        assertEquals("Иван", result.get(0).name());
        assertEquals("Пётр", result.get(1).name());
    }

    @Test
    void getAllUsers_noUsers_returnsEmptyList() {
        when(userRepository.findAll()).thenReturn(List.of());

        assertTrue(userService.getAllUsers().isEmpty());
    }

    //updateUser

    @Test
    void updateUser_userExists_changesFields() {
        User existing = new User("Старое имя", "old@mail.com", 20);
        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.existsByEmailAndIdNot("new@mail.com", 1L)).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse result = userService.updateUser(1L, new UserRequest("  Новое имя ", "NEW@Mail.com", 30));

        assertEquals("Новое имя", existing.getName());
        assertEquals("new@mail.com", existing.getEmail());
        assertEquals(30, existing.getAge());
        assertEquals("Новое имя", result.name());
    }

    @Test
    void updateUser_userNotFound_throwsAndDoesNotSave() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> userService.updateUser(999L, new UserRequest("Имя", "a@b.com", 20)));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void updateUser_emailTakenByAnother_throwsAndDoesNotSave() {
        User existing = new User("Иван", "ivan@mail.com", 25);
        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.existsByEmailAndIdNot("petr@mail.com", 1L)).thenReturn(true);

        assertThrows(EmailAlreadyExistsException.class,
                () -> userService.updateUser(1L, new UserRequest("Иван", "petr@mail.com", 25)));

        verify(userRepository, never()).save(any(User.class));
    }

    //deleteUser

    @Test
    void deleteUser_userExists_deletesById() {
        when(userRepository.existsById(1L)).thenReturn(true);

        userService.deleteUser(1L);

        verify(userRepository).deleteById(1L);
    }

    @Test
    void deleteUser_userNotFound_throwsAndDoesNotDelete() {
        when(userRepository.existsById(999L)).thenReturn(false);

        assertThrows(UserNotFoundException.class, () -> userService.deleteUser(999L));

        verify(userRepository, never()).deleteById(any(Long.class));
    }
}