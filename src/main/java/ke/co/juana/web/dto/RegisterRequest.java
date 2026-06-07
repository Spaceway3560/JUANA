package ke.co.juana.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record RegisterRequest(
        @NotBlank String fullName,
        @Email @NotBlank String email,
        @NotBlank String password,
        @NotBlank String university,
        @NotBlank String course,
        @NotBlank String yearOfStudy,
        String bio,
        String interestsCsv
) {
}
