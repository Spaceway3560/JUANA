package ke.co.juana.web.dto;

import jakarta.validation.constraints.NotBlank;

public record ProfileUpdateRequest(
        @NotBlank String fullName,
        @NotBlank String university,
        @NotBlank String course,
        @NotBlank String yearOfStudy,
        String bio,
        String interestsCsv
) {
}
