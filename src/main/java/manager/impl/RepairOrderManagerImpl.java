package manager.impl;

import jakarta.persistence.EntityNotFoundException;
import domain.*;
import dto.request.AssignMechanicRequestDTO;
import dto.request.CarRequestDTO;
import dto.request.OrderRequestDTO;
import dto.request.WorkRequestDTO;
import dto.response.CarResponseDTO;
import dto.response.OrderResponseDTO;
import dto.response.WorkResponseDTO;
import lombok.RequiredArgsConstructor;
import manager.RepairOrderManager;
import mapper.CarMapper;
import mapper.OrderMapper;
import mapper.WorkMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pricing.OrderPriceInfo;
import pricing.PricePolicy;
import repository.ClientRepository;
import service.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Required fields of the request DTOs are checked by @Valid in the controllers,
 * so this class only checks the rules of the repair workflow (order status, mechanic, works).
 */
@Service
@RequiredArgsConstructor
@Transactional
public class RepairOrderManagerImpl implements RepairOrderManager {
    private final PricePolicy pricePolicy;
    private final CarService carService;
    private final ClientRepository clientRepository;
    private final EventService eventService;
    private final MechanicService mechanicService;
    private final OrderService orderService;
    private final WorkService workService;
    private final CarMapper carMapper;
    private final OrderMapper orderMapper;
    private final WorkMapper workMapper;

    @Override
    public CarResponseDTO createCar(CarRequestDTO request) {
        Car car = carMapper.toEntity(request);
        car.setOwner(getExistingClient(request.ownerId()));
        return carMapper.toDto(carService.create(car));
    }

    @Override
    public OrderResponseDTO createOrder(OrderRequestDTO request) {
        Order order = new Order();
        order.setCar(carService.findById(request.carId()));
        order.setPriority(request.priority());
        Order createdOrder = orderService.create(order);
        addEvent(createdOrder, "Repair order created", EventType.CREATED_ORDER);
        return orderMapper.toDto(createdOrder);
    }

    @Override
    public OrderResponseDTO addWorks(Long orderId, List<WorkRequestDTO> works) {
        Order order = orderService.findById(orderId);
        if (order.getStatus() != OrderStatus.DIAGNOSED) {
            throw new IllegalStateException("Work cannot be added to this order in its current status");
        }

        works.stream()
                .map(workMapper::toEntity)
                .map(workService::create)
                .forEach(saved -> {
                    saved.setOrder(order);
                    order.getWorks().add(saved);
                    addEvent(order, "Work " + saved.getId() + " added to repair order", EventType.WORK_ADDED);
                });
        return orderMapper.toDto(order);
    }

    @Override
    public OrderResponseDTO diagnose(Long orderId) {
        Order order = orderService.findById(orderId);
        if (order.getStatus() != OrderStatus.CREATED) {
            throw new IllegalStateException("Diagnosis can only be performed on newly created orders");
        }
        order.setStatus(OrderStatus.DIAGNOSED);
        addEvent(order, "Diagnosis completed", EventType.DIAGNOSED_COMPLETED);
        return orderMapper.toDto(order);
    }

    @Override
    public OrderResponseDTO approve(Long orderId) {
        Order order = orderService.findById(orderId);
        if (order.getStatus() != OrderStatus.DIAGNOSED) {
            throw new IllegalStateException("Only diagnosed orders can be approved");
        }
        if (order.getWorks().isEmpty()) {
            throw new IllegalStateException("At least one work item is required for approval");
        }
        order.setStatus(OrderStatus.APPROVED);
        addEvent(order, "Repair order approved", EventType.APPROVED_ORDER);
        return orderMapper.toDto(order);
    }

    @Override
    public OrderResponseDTO assignMechanic(Long orderId, AssignMechanicRequestDTO request) {
        Order order = orderService.findById(orderId);
        if (order.getStatus() != OrderStatus.APPROVED) {
            throw new IllegalStateException("A mechanic can only be assigned to an approved order");
        }
        if (order.getMechanic() != null) {
            throw new IllegalStateException("A mechanic has already been assigned");
        }

        Mechanic mechanic = mechanicService.findById(request.mechanicId());
        if (!mechanic.isAvailable()) {
            throw new IllegalStateException("The mechanic is busy");
        }
        order.getWorks().stream()
                .filter(work -> !mechanic.getSpecializationList().contains(work.getSpecialization()))
                .findFirst()
                .ifPresent(work -> {
                    throw new IllegalStateException("The mechanic does not have the required specialization");
                });

        order.setMechanic(mechanic);
        mechanic.setAvailable(false);
        addEvent(order, "Mechanic assigned", EventType.MECHANIC_ASSIGNED);
        return orderMapper.toDto(order);
    }

    @Override
    public OrderResponseDTO makeInProgress(Long orderId) {
        Order order = orderService.findById(orderId);
        if (order.getStatus() != OrderStatus.APPROVED) {
            throw new IllegalStateException("Only approved orders can be started");
        }
        if (order.getMechanic() == null) {
            throw new IllegalStateException("A mechanic must be assigned before work can start");
        }
        order.setStatus(OrderStatus.IN_PROGRESS);
        addEvent(order, "Work started", EventType.START_WORKS);
        return orderMapper.toDto(order);
    }

    @Override
    public WorkResponseDTO markWorkDone(Long workId) {
        Work work = workService.findById(workId);
        Order order = work.getOrder();
        if (order == null || order.getStatus() != OrderStatus.IN_PROGRESS) {
            throw new IllegalStateException("Work can only be completed while its order is in progress");
        }
        if (work.isCompleted()) {
            throw new IllegalStateException("This work item has already been completed");
        }
        work.setCompleted(true);
        return workMapper.toDto(work);
    }

    @Override
    public OrderResponseDTO complete(Long orderId) {
        Order order = orderService.findById(orderId);
        if (order.getStatus() != OrderStatus.IN_PROGRESS) {
            throw new IllegalStateException("Only in-progress orders can be completed");
        }
        if (order.getWorks().stream().anyMatch(work -> !work.isCompleted())) {
            throw new IllegalStateException("Not all work items have been completed");
        }

        order.getMechanic().setAvailable(true);
        order.setStatus(OrderStatus.COMPLETED);
        order.setFinalCost(getCommercialOrderPrice(order));
        order.setCompletedAt(LocalDateTime.now());
        addEvent(order, "Repair order completed", EventType.COMPLETED_ALL_WORKS);
        return orderMapper.toDto(order);
    }

    @Override
    public OrderResponseDTO cancel(Long orderId) {
        Order order = orderService.findById(orderId);
        if (order.getStatus() == OrderStatus.COMPLETED || order.getStatus() == OrderStatus.CANCELLED) {
            throw new IllegalStateException("This order cannot be cancelled");
        }

        List<Work> completedWorks = order.getWorks().stream()
                .filter(Work::isCompleted)
                .toList();
        order.getWorks().stream()
                .filter(work -> !work.isCompleted())
                .toList()
                .forEach(work -> {
                    order.getWorks().remove(work);
                    work.setOrder(null);
                    workService.delete(work.getId());
                });
        if (completedWorks.isEmpty()) {
            order.setFinalCost(BigDecimal.ZERO);
        } else {
            order.setFinalCost(getCommercialOrderPrice(order, completedWorks));
        }

        order.setStatus(OrderStatus.CANCELLED);
        if (order.getMechanic() != null) {
            order.getMechanic().setAvailable(true);
        }
        addEvent(order, "Repair order cancelled", EventType.CANCELLED_ORDER);
        return orderMapper.toDto(order);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getTotalOrderPrice(Long orderId) {
        Order order = orderService.findById(orderId);
        return getWorkPrice(order).add(getPartsPrice(order));
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getCommercialOrderPrice(Long orderId) {
        return getCommercialOrderPrice(orderService.findById(orderId));
    }

    private BigDecimal getWorkPrice(Order order) {
        return order.getWorks().stream()
                .map(Work::getWorkCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal getPartsPrice(Order order) {
        return order.getWorks().stream()
                .map(Work::getAutoPartsCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal getCommercialOrderPrice(Order order) {
        return getCommercialOrderPrice(order, order.getWorks());
    }

    private BigDecimal getCommercialOrderPrice(Order order, List<Work> works) {
        BigDecimal workPrice = works.stream()
                .map(Work::getWorkCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal partsPrice = works.stream()
                .map(Work::getAutoPartsCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return pricePolicy.getTotalPrice(
                new OrderPriceInfo(workPrice, partsPrice, order.getPriority() == Priority.URGED));
    }

    private void addEvent(Order order, String description, EventType type) {
        Event event = eventService.record(order, type, description);
        order.getEvents().add(event);
    }

    /** ClientService returns DTOs, but the car needs the Client entity as its owner. */
    private Client getExistingClient(Long clientId) {
        return clientRepository.findById(clientId)
                .orElseThrow(() -> new EntityNotFoundException("Client with id " + clientId + " does not exist"));
    }
}
