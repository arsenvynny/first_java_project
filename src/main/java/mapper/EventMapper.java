package mapper;

import domain.Event;
import dto.response.EventResponseDTO;

public final class EventMapper {

    private EventMapper() {
    }

    public static EventResponseDTO toDto(Event event) {
        return new EventResponseDTO(event.getId(), event.getType(), event.getDescription(), event.getTime());
    }
}
