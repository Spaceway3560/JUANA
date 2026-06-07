package ke.co.juana.web.dto;

import java.time.LocalDateTime;

public record CampusEventResponse(
        Long id,
        String title,
        String description,
        String university,
        String location,
        LocalDateTime scheduledAt,
        String organizerName,
        int attendeeCount,
        boolean attending
) {
}
