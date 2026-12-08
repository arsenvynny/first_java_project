package dto.response;

import domain.EventType;

import java.time.LocalDateTime;

/** Events are recorded by the workflow, so there is no request DTO for them. */
public record EventResponseDTO(
        Long id,
        EventType type,
        String description,
        LocalDateTime time
) {
}
