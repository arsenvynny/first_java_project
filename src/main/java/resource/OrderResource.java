package resource;

import mapper.OrderMapper;
import dto.request.AssignMechanicRequestDTO;
import dto.request.OrderUpdateRequestDTO;
import dto.request.OrderRequestDTO;
import dto.request.WorkRequestDTO;
import dto.response.OrderPriceResponseDTO;
import dto.response.OrderResponseDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import manager.RepairOrderManager;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import service.OrderService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Transactional
public class OrderResource {

    private final RepairOrderManager repairOrderManager;
    private final OrderService orderService;
    private final OrderMapper orderMapper;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponseDTO createOrder(@Valid @RequestBody OrderRequestDTO request) {
        return repairOrderManager.createOrder(request);
    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    @Transactional(readOnly = true)
    public OrderResponseDTO findById(@PathVariable Long id) {
        return orderMapper.toDto(orderService.findById(id));
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    @Transactional(readOnly = true)
    public List<OrderResponseDTO> findAll() {
        return orderService.findAll().stream().map(orderMapper::toDto).toList();
    }

    @PutMapping
    @ResponseStatus(HttpStatus.OK)
    public OrderResponseDTO updateOrder(@Valid @RequestBody OrderUpdateRequestDTO request) {
        return orderService.update(request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteOrder(@PathVariable Long id) {
        orderService.delete(id);
    }

    // Repair workflow steps: each one changes the order and returns its new state.

    @GetMapping("/{id}/price")
    @ResponseStatus(HttpStatus.OK)
    @Transactional(readOnly = true)
    public OrderPriceResponseDTO getPrice(@PathVariable Long id) {
        return new OrderPriceResponseDTO(id, repairOrderManager.getCommercialOrderPrice(id));
    }

    @PostMapping("/{id}/diagnose")
    @ResponseStatus(HttpStatus.OK)
    public OrderResponseDTO diagnose(@PathVariable Long id) {
        return repairOrderManager.diagnose(id);
    }

    @PostMapping("/{id}/works")
    @ResponseStatus(HttpStatus.OK)
    public OrderResponseDTO addWorks(@PathVariable Long id,
                                     @RequestBody @NotEmpty(message = "At least one work item is required")
                                     List<@NotNull @Valid WorkRequestDTO> works) {
        return repairOrderManager.addWorks(id, works);
    }

    @PostMapping("/{id}/approve")
    @ResponseStatus(HttpStatus.OK)
    public OrderResponseDTO approve(@PathVariable Long id) {
        return repairOrderManager.approve(id);
    }

    @PostMapping("/{id}/mechanic")
    @ResponseStatus(HttpStatus.OK)
    public OrderResponseDTO assignMechanic(@PathVariable Long id,
                                           @Valid @RequestBody AssignMechanicRequestDTO request) {
        return repairOrderManager.assignMechanic(id, request);
    }

    @PostMapping("/{id}/start")
    @ResponseStatus(HttpStatus.OK)
    public OrderResponseDTO start(@PathVariable Long id) {
        return repairOrderManager.makeInProgress(id);
    }

    @PostMapping("/{id}/complete")
    @ResponseStatus(HttpStatus.OK)
    public OrderResponseDTO complete(@PathVariable Long id) {
        return repairOrderManager.complete(id);
    }

    @PostMapping("/{id}/cancel")
    @ResponseStatus(HttpStatus.OK)
    public OrderResponseDTO cancel(@PathVariable Long id) {
        return repairOrderManager.cancel(id);
    }
}
