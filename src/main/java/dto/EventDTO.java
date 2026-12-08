package dto;

import domain.EventType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Events are recorded by the workflow, so this DTO is used in responses only. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EventDTO {

    private Long id;
    private EventType type;
    private String description;
    private LocalDateTime time;
    private Long orderId;
}
