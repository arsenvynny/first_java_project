package service;

import dto.request.OrderUpdateRequestDTO;
import dto.response.OrderResponseDTO;
import domain.Order;

import java.util.List;

public interface OrderService {
    Order create(Order order);

    Order findById(Long id);

    List<Order> findAll();

    OrderResponseDTO update(OrderUpdateRequestDTO request);

    void delete(Long id);

    Order save(Order order);
}
