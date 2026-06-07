package ke.co.juana.web.dto;

import java.time.LocalDateTime;

public record MessageResponse(
        Long id,
        Long senderId,
        String senderName,
        Long recipientId,
        String recipientName,
        String body,
        LocalDateTime sentAt,
        boolean read
) {
}
