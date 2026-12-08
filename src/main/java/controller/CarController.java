package controller;

import domain.Car;
import lombok.RequiredArgsConstructor;
import manager.RepairOrderManager;
import org.springframework.web.bind.annotation.*;
import service.CarService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/cars")
@RequiredArgsConstructor
public class CarController {

    private final RepairOrderManager repairOrderManager;
    private final CarService carService;

    @PostMapping
    public Car createCar(@RequestBody Car car) {
        return repairOrderManager.createCar(car, car.getOwner().getId());
    }

    @GetMapping("/{id}")
    public Car findById(@PathVariable Long id) {
        return carService.findById(id);
    }

    @DeleteMapping("/{id}")
    public void deleteCar(@PathVariable Long id) {
        carService.delete(id);
    }

    @GetMapping
    public List<Car> findAll() {
        return carService.findAll();
    }
}
