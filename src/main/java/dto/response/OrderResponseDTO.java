package dto.response;

import domain.OrderStatus;
import domain.Priority;
import dto.EventDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderResponseDTO {

    private Long id;
    private OrderStatus status;
    private Priority priority;
    private CarResponseDTO car;
    /** Null until a mechanic is assigned. */
    private MechanicResponseDTO mechanic;
    private List<WorkResponseDTO> works;
    private List<EventDTO> events;
    /** Null until the order is completed or cancelled. */
    private BigDecimal finalCost;
    private LocalDateTime completedAt;
    /** Needed by clients for optimistic locking. */
    private Long version;
}
