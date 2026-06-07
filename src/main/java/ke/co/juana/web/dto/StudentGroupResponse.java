package ke.co.juana.web.dto;

import java.time.LocalDateTime;

public record StudentGroupResponse(
        Long id,
        String name,
        String description,
        String university,
        String createdByName,
        int memberCount,
        boolean joined,
        LocalDateTime createdAt
) {
}
