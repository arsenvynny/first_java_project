package controller;

import domain.Order;
import lombok.RequiredArgsConstructor;
import manager.RepairOrderManager;
import org.springframework.web.bind.annotation.*;
import service.OrderService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final RepairOrderManager repairOrderManager;
    private final OrderService orderService;


    @PostMapping
    public Order createOrder(@RequestBody Order order) {

        return repairOrderManager.createOrder(order.getCar().getId(), order.getPriority());
    }

    @GetMapping("/{id}")
    public Order findById(@PathVariable Long id) {

        return orderService.findById(id);
    }

    @DeleteMapping("/{id}")
    public void deleteOrder(@PathVariable Long id) {

        orderService.delete(id);
    }

    @GetMapping
    public List<Order> findAll() {

        return orderService.findAll();
    }
}
