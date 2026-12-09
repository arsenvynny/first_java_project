package mapper;

import domain.Order;
import dto.response.OrderResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** There is no toEntity: an order is created by RepairOrderManager from carId and priority. */
@Component
@RequiredArgsConstructor
public class OrderMapper {

    private final CarMapper carMapper;
    private final MechanicMapper mechanicMapper;
    private final WorkMapper workMapper;
    private final EventMapper eventMapper;

    public OrderResponseDTO toDto(Order order) {
        return new OrderResponseDTO(
                order.getId(),
                order.getStatus(),
                order.getPriority(),
                carMapper.toDto(order.getCar()),
                mechanicMapper.toDto(order.getMechanic()),
                order.getWorks().stream().map(workMapper::toDto).toList(),
                order.getEvents().stream().map(eventMapper::toDto).toList(),
                order.getFinalCost(),
                order.getCompletedAt(),
                order.getVersion()
        );
    }
}
