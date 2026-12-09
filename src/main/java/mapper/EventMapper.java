package mapper;

import domain.Event;
import dto.response.EventResponseDTO;
import org.springframework.stereotype.Component;

@Component
public class EventMapper {

    public EventResponseDTO toDto(Event event) {
        return new EventResponseDTO(event.getId(), event.getType(), event.getDescription(), event.getTime());
    }
}
