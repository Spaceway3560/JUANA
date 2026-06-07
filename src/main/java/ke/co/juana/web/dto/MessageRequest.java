package ke.co.juana.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record MessageRequest(
        @NotNull Long senderId,
        @NotNull Long recipientId,
        @NotBlank String body
) {
}
