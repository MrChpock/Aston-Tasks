package org.example.userservice.services;

import org.example.userservice.dao.UserDao;
import org.example.userservice.entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserDao userDao;

    @InjectMocks
    private UserService userService;

    //createUser

    @Test
    @DisplayName("createUser: имя и email приводятся к общему виду и передаются в DAO")
    void createUser_validData_savesTrimmedNameAndLowercasedEmail() {
        User result = userService.createUser("  Иван  ", "  IVAN@Mail.COM ", 25);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userDao).create(captor.capture());
        User saved = captor.getValue();

        assertEquals("Иван", saved.getName());
        assertEquals("ivan@mail.com", saved.getEmail());
        assertEquals(25, saved.getAge());
        assertSame(saved, result);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 120})
    @DisplayName("createUser: граничные значения возраста")
    void createUser_boundaryAge_isAccepted(int age) {
        userService.createUser("Иван", "ivan@mail.com", age);

        verify(userDao).create(any(User.class));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t"})
    @DisplayName("createUser: пустое имя вызывает ошибку")
    void createUser_blankName_throwsAndDoesNotCallDao(String name) {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> userService.createUser(name, "ivan@mail.com", 25));

        assertEquals("Имя не может быть пустым", ex.getMessage());
        verifyNoInteractions(userDao);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "ivan", "ivan@", "@mail.com", "ivan@mail", "ivan@mail.c", "iv an@mail.com"})
    @DisplayName("createUser: некорректный email вызывает ошибку")
    void createUser_invalidEmail_throwsAndDoesNotCallDao(String email) {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> userService.createUser("Иван", email, 25));

        assertEquals("Некорректный email", ex.getMessage());
        verifyNoInteractions(userDao);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 121, 1000})
    @DisplayName("createUser: возраст за границами диапозона 0-120 вызывает ошибку")
    void createUser_invalidAge_throwsAndDoesNotCallDao(int age) {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> userService.createUser("Иван", "ivan@mail.com", age));

        assertEquals("Возраст должен быть от 0 до 120", ex.getMessage());
        verifyNoInteractions(userDao);
    }

    @Test
    @DisplayName("createUser: дубликат email")
    void createUser_daoThrows_exceptionIsPropagated() {
        doThrow(new RuntimeException("Пользователь с таким email уже существует"))
                .when(userDao).create(any(User.class));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> userService.createUser("Иван", "ivan@mail.com", 25));

        assertEquals("Пользователь с таким email уже существует", ex.getMessage());
    }

    //updateUser

    @Test
    @DisplayName("updateUser: пользователь найден, поля меняются, DAO.update вызывается")
    void updateUser_userExists_updatesFieldsAndReturnsTrue() {
        User existing = new User("Старое Имя", "old@mail.com", 20);
        when(userDao.findById(1L)).thenReturn(existing);

        boolean result = userService.updateUser(1L, "  Новое Имя ", " NEW@Mail.com ", 30);

        assertTrue(result);
        assertEquals("Новое Имя", existing.getName());
        assertEquals("new@mail.com", existing.getEmail());
        assertEquals(30, existing.getAge());
        verify(userDao).update(existing);
    }

    @Test
    @DisplayName("updateUser: пользователь не найден, возвращается false, DAO.update не вызывается")
    void updateUser_userNotFound_returnsFalseAndDoesNotUpdate() {
        when(userDao.findById(999L)).thenReturn(null);

        boolean result = userService.updateUser(999L, "Имя", "a@b.com", 20);

        assertFalse(result);
        verify(userDao, never()).update(any(User.class));
    }

    @Test
    @DisplayName("updateUser: дубликат email")
    void updateUser_daoThrows_exceptionIsPropagated() {
        User existing = new User("Иван", "ivan@mail.com", 25);
        when(userDao.findById(1L)).thenReturn(existing);
        doThrow(new RuntimeException("Пользователь с таким email уже существует"))
                .when(userDao).update(existing);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> userService.updateUser(1L, "Иван", "other@mail.com", 25));

        assertEquals("Пользователь с таким email уже существует", ex.getMessage());
    }

    //getUserById

    @Test
    @DisplayName("getUserById: возвращает пользователя")
    void getUserById_userExists_returnsUser() {
        User user = new User("Иван", "ivan@mail.com", 25);
        when(userDao.findById(1L)).thenReturn(user);

        assertSame(user, userService.getUserById(1L));
    }

    @Test
    @DisplayName("getUserById: если пользователя нет, возвращается null")
    void getUserById_userNotFound_returnsNull() {
        when(userDao.findById(999L)).thenReturn(null);

        assertNull(userService.getUserById(999L));
    }

    //getAllUsers

    @Test
    @DisplayName("getAllUsers: возвращает список")
    void getAllUsers_returnsListFromDao() {
        List<User> users = List.of(
                new User("Иван", "ivan@mail.com", 25),
                new User("Пётр", "petr@mail.com", 30));
        when(userDao.findAll()).thenReturn(users);

        assertEquals(users, userService.getAllUsers());
    }

    @Test
    @DisplayName("getAllUsers: пустой список, если пользователей нет")
    void getAllUsers_noUsers_returnsEmptyList() {
        when(userDao.findAll()).thenReturn(List.of());

        assertTrue(userService.getAllUsers().isEmpty());
    }

    //deleteUser

    @Test
    @DisplayName("deleteUser: возвращает true, если DAO удалил пользователя")
    void deleteUser_userExists_returnsTrue() {
        when(userDao.delete(1L)).thenReturn(true);

        assertTrue(userService.deleteUser(1L));
    }

    @Test
    @DisplayName("deleteUser: возвращает false, если пользователя нет")
    void deleteUser_userNotFound_returnsFalse() {
        when(userDao.delete(999L)).thenReturn(false);

        assertFalse(userService.deleteUser(999L));
    }
}