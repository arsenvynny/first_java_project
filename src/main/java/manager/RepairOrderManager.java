package manager;

import dto.request.AssignMechanicRequestDTO;
import dto.request.CarRequestDTO;
import dto.request.OrderRequestDTO;
import dto.request.WorkRequestDTO;
import dto.response.CarResponseDTO;
import dto.response.OrderResponseDTO;
import dto.response.WorkResponseDTO;

import java.math.BigDecimal;
import java.util.List;

public interface RepairOrderManager {
    CarResponseDTO createCar(CarRequestDTO request);

    OrderResponseDTO createOrder(OrderRequestDTO request);

    OrderResponseDTO addWorks(Long orderId, List<WorkRequestDTO> works);

    OrderResponseDTO diagnose(Long orderId);

    OrderResponseDTO approve(Long orderId);

    OrderResponseDTO assignMechanic(Long orderId, AssignMechanicRequestDTO request);

    OrderResponseDTO makeInProgress(Long orderId);

    WorkResponseDTO markWorkDone(Long workId);

    OrderResponseDTO complete(Long orderId);

    OrderResponseDTO cancel(Long orderId);

    BigDecimal getTotalOrderPrice(Long orderId);

    BigDecimal getCommercialOrderPrice(Long orderId);
}
