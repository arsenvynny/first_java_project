package manager;

import domain.Car;
import domain.Order;
import domain.Priority;
import domain.Work;

import java.math.BigDecimal;
import java.util.List;

public interface RepairOrderManager {
    Car createCar(Car car, Long ownerId);

    Order createOrder(Long carId, Priority priority);

    void addWorks(Long orderId, List<Work> works);

    void diagnose(Long orderId);

    void approve(Long orderId);

    void assignMechanic(Long orderId, Long mechanicId);

    void makeInProgress(Long orderId);

    void markWorkDone(Long workId);

    void complete(Long orderId);

    void cancel(Long orderId);

    BigDecimal getTotalOrderPrice(Long orderId);

    BigDecimal getCommercialOrderPrice(Long orderId);
}