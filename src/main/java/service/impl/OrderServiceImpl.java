package service.impl;

import jakarta.persistence.EntityNotFoundException;
import domain.Order;
import domain.OrderStatus;
import dto.request.OrderUpdateRequestDTO;
import dto.response.OrderResponseDTO;
import lombok.RequiredArgsConstructor;
import mapper.OrderMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import repository.OrderRepository;
import repository.WorkRepository;
import service.OrderService;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class OrderServiceImpl implements OrderService {
    private final OrderRepository orderRepository;
    private final WorkRepository workRepository;
    private final OrderMapper orderMapper;

    @Override
    public Order create(Order order) {
        return orderRepository.save(order);
    }

    @Override
    public OrderResponseDTO update(OrderUpdateRequestDTO request) {
        Order order = findById(request.id());
        if (order.getStatus() == OrderStatus.COMPLETED || order.getStatus() == OrderStatus.CANCELLED) {
            throw new IllegalStateException("A completed or cancelled order cannot be changed");
        }

        order.setPriority(request.priority());

        orderRepository.save(order);

        return orderMapper.toDto(order);
    }

    @Override
    @Transactional(readOnly = true)
    public Order findById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Order with id " + id + " does not exist"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Order> findAll() {
        return orderRepository.findAll();
    }

    @Override
    public void delete(Long id) {
        Order order = findById(id);
        order.getWorks().forEach(work -> work.setOrder(null));
        workRepository.saveAll(order.getWorks());
        orderRepository.delete(order);
    }

    @Override
    public Order save(Order order) {
        return orderRepository.save(order);
    }

}
