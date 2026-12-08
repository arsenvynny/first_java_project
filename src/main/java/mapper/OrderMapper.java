package mapper;

import domain.Order;
import dto.response.OrderResponseDTO;

/** There is no toEntity: an order is created by RepairOrderManager from carId and priority. */
public final class OrderMapper {

    private OrderMapper() {
    }

    public static OrderResponseDTO toDto(Order order) {
        return new OrderResponseDTO(
                order.getId(),
                order.getStatus(),
                order.getPriority(),
                CarMapper.toDto(order.getCar()),
                order.getMechanic() == null ? null : MechanicMapper.toDto(order.getMechanic()),
                order.getWorks().stream().map(WorkMapper::toDto).toList(),
                order.getEvents().stream().map(EventMapper::toDto).toList(),
                order.getFinalCost(),
                order.getCompletedAt(),
                order.getVersion()
        );
    }
}
