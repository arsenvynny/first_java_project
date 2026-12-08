package controller;

import mapper.OrderMapper;
import mapper.WorkMapper;
import dto.request.AssignMechanicRequestDTO;
import dto.request.OrderRequestDTO;
import dto.request.WorkRequestDTO;
import dto.response.OrderResponseDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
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
public class OrderController {

    private final RepairOrderManager repairOrderManager;
    private final OrderService orderService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponseDTO createOrder(@Valid @RequestBody OrderRequestDTO request) {
        return OrderMapper.toDto(repairOrderManager.createOrder(request.carId(), request.priority()));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public OrderResponseDTO findById(@PathVariable Long id) {
        return OrderMapper.toDto(orderService.findById(id));
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<OrderResponseDTO> findAll() {
        return orderService.findAll().stream().map(OrderMapper::toDto).toList();
    }

    @DeleteMapping("/{id}")
    public void deleteOrder(@PathVariable Long id) {
        orderService.delete(id);
    }

    // Repair workflow steps: each one changes the order and returns its new state.

    @PostMapping("/{id}/diagnose")
    public OrderResponseDTO diagnose(@PathVariable Long id) {
        repairOrderManager.diagnose(id);
        return findOrder(id);
    }

    @PostMapping("/{id}/works")
    public OrderResponseDTO addWorks(@PathVariable Long id,
                                     @RequestBody @NotEmpty(message = "At least one work item is required")
                                     List<@Valid WorkRequestDTO> works) {
        repairOrderManager.addWorks(id, works.stream().map(WorkMapper::toEntity).toList());
        return findOrder(id);
    }

    @PostMapping("/{id}/approve")
    public OrderResponseDTO approve(@PathVariable Long id) {
        repairOrderManager.approve(id);
        return findOrder(id);
    }

    @PostMapping("/{id}/mechanic")
    public OrderResponseDTO assignMechanic(@PathVariable Long id,
                                           @Valid @RequestBody AssignMechanicRequestDTO request) {
        repairOrderManager.assignMechanic(id, request.mechanicId());
        return findOrder(id);
    }

    @PostMapping("/{id}/start")
    public OrderResponseDTO start(@PathVariable Long id) {
        repairOrderManager.makeInProgress(id);
        return findOrder(id);
    }

    @PostMapping("/{id}/complete")
    public OrderResponseDTO complete(@PathVariable Long id) {
        repairOrderManager.complete(id);
        return findOrder(id);
    }

    @PostMapping("/{id}/cancel")
    public OrderResponseDTO cancel(@PathVariable Long id) {
        repairOrderManager.cancel(id);
        return findOrder(id);
    }

    private OrderResponseDTO findOrder(Long id) {
        return OrderMapper.toDto(orderService.findById(id));
    }
}
