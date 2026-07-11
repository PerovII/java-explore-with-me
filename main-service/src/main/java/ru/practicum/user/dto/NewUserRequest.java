package ru.practicum.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class NewUserRequest {
    @NotBlank(message = "Имя пользователя не должно быть пустым")
    @Size(min = 2, max = 250, message = "Имя пользователя должно быть от 2 до 250 символов")
    private String name;

    @NotBlank(message = "Email пользователя не должен быть пустым")
    @Email(message = "Email пользователя должен быть корректным")
    @Size(min = 6, max = 254, message = "Email пользователя должен быть от 6 до 254 символов")
    private String email;
}
