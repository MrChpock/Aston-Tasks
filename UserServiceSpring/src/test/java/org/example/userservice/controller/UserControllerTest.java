package org.example.userservice.controller;

import org.example.userservice.dto.UserRequest;
import org.example.userservice.dto.UserResponse;
import org.example.userservice.exception.EmailAlreadyExistsException;
import org.example.userservice.exception.UserNotFoundException;
import org.example.userservice.services.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
class UserControllerTest {

    private static final String VALID_JSON = """
            {"name": "Иван", "email": "ivan@mail.com", "age": 25}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;


    private UserResponse ivan() {
        return new UserResponse(1L, "Иван", "ivan@mail.com", 25, LocalDateTime.of(2026, 1, 1, 12, 0));
    }

    private ResultActions postJson(String json) throws Exception {
        return mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private ResultActions putJson(long id, String json) throws Exception {
        return mockMvc.perform(put("/api/users/" + id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    //post

    @Test
    void createUser_validData_returns201AndUser() throws Exception {
        when(userService.createUser(any(UserRequest.class))).thenReturn(ivan());

        postJson(VALID_JSON)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Иван"))
                .andExpect(jsonPath("$.email").value("ivan@mail.com"))
                .andExpect(jsonPath("$.age").value(25))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void createUser_emptyName_returns400() throws Exception {
        postJson("""
                {"name": "", "email": "ivan@mail.com", "age": 25}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Имя не может быть пустым"));

        verifyNoInteractions(userService);   // до сервиса запрос не дошёл
    }

    @Test
    void createUser_invalidEmail_returns400() throws Exception {
        postJson("""
                {"name": "Иван", "email": "ivan", "age": 25}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Некорректный email"));

        verifyNoInteractions(userService);
    }

    @Test
    void createUser_negativeAge_returns400() throws Exception {
        postJson("""
                {"name": "Иван", "email": "ivan@mail.com", "age": -1}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Возраст должен быть от 0 до 120"));

        verifyNoInteractions(userService);
    }

    @Test
    void createUser_ageOver120_returns400() throws Exception {
        postJson("""
                {"name": "Иван", "email": "ivan@mail.com", "age": 121}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Возраст должен быть от 0 до 120"));

        verifyNoInteractions(userService);
    }

    @Test
    void createUser_missingAge_returns400() throws Exception {
        postJson("""
                {"name": "Иван", "email": "ivan@mail.com"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Возраст обязателен"));

        verifyNoInteractions(userService);
    }

    @Test
    void createUser_bodyIsNotJson_returns400() throws Exception {
        postJson("это не JSON")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(userService);
    }

    @Test
    void createUser_emailAlreadyExists_returns409() throws Exception {
        when(userService.createUser(any(UserRequest.class))).thenThrow(new EmailAlreadyExistsException());

        postJson(VALID_JSON)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Пользователь с таким email уже существует"));
    }

    //get

    @Test
    void getUserById_userExists_returns200AndUser() throws Exception {
        when(userService.getUserById(1L)).thenReturn(ivan());

        mockMvc.perform(get("/api/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Иван"));
    }

    @Test
    void getUserById_userNotFound_returns404() throws Exception {
        when(userService.getUserById(999L)).thenThrow(new UserNotFoundException(999L));

        mockMvc.perform(get("/api/users/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Пользователь с id=999 не найден"));
    }

    @Test
    void getUserById_idIsNotNumber_returns400() throws Exception {
        mockMvc.perform(get("/api/users/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Некорректное значение параметра: id"));

        verifyNoInteractions(userService);
    }

    @Test
    void getAllUsers_twoUsers_returns200AndList() throws Exception {
        UserResponse petr = new UserResponse(2L, "Пётр", "petr@mail.com", 30, LocalDateTime.of(2026, 1, 2, 12, 0));
        when(userService.getAllUsers()).thenReturn(List.of(ivan(), petr));

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Иван"))
                .andExpect(jsonPath("$[1].name").value("Пётр"));
    }

    @Test
    void getAllUsers_noUsers_returns200AndEmptyList() throws Exception {
        when(userService.getAllUsers()).thenReturn(List.of());

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    //put

    @Test
    void updateUser_validData_returns200AndUser() throws Exception {
        when(userService.updateUser(eq(1L), any(UserRequest.class))).thenReturn(ivan());

        putJson(1, VALID_JSON)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Иван"));
    }

    @Test
    void updateUser_userNotFound_returns404() throws Exception {
        when(userService.updateUser(eq(999L), any(UserRequest.class))).thenThrow(new UserNotFoundException(999L));

        putJson(999, VALID_JSON)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Пользователь с id=999 не найден"));
    }

    @Test
    void updateUser_invalidData_returns400() throws Exception {
        putJson(1, """
                {"name": "", "email": "ivan@mail.com", "age": 25}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Имя не может быть пустым"));

        verifyNoInteractions(userService);
    }

    @Test
    void updateUser_emailTakenByAnother_returns409() throws Exception {
        when(userService.updateUser(eq(1L), any(UserRequest.class))).thenThrow(new EmailAlreadyExistsException());

        putJson(1, VALID_JSON)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Пользователь с таким email уже существует"));
    }

    //delete

    @Test
    void deleteUser_userExists_returns204() throws Exception {
        mockMvc.perform(delete("/api/users/1"))
                .andExpect(status().isNoContent());

        verify(userService).deleteUser(1L);
    }

    @Test
    void deleteUser_userNotFound_returns404() throws Exception {
        doThrow(new UserNotFoundException(999L)).when(userService).deleteUser(999L);

        mockMvc.perform(delete("/api/users/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Пользователь с id=999 не найден"));
    }
}