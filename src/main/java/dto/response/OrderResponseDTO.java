package dto.response;

import domain.OrderStatus;
import domain.Priority;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponseDTO(
        Long id,
        OrderStatus status,
        Priority priority,
        CarResponseDTO car,
        MechanicResponseDTO mechanic,
        List<WorkResponseDTO> works,
        List<EventResponseDTO> events,
        BigDecimal finalCost,
        LocalDateTime completedAt,
        Long version
) {
}
