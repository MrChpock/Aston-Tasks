package org.example.userservice.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record UserRequest(

        @NotBlank(message = "Имя не может быть пустым")
        String name,

        @NotNull(message = "Email обязателен")
        @Pattern(regexp = "^[^@\\s]+@[^@\\s]+\\.[a-zA-Z]{2,}$", message = "Некорректный email")
        String email,

        @NotNull(message = "Возраст обязателен")
        @Min(value = 0, message = "Возраст должен быть от 0 до 120")
        @Max(value = 120, message = "Возраст должен быть от 0 до 120")
        Integer age
) {
}