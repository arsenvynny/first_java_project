package controller;

import mapper.CarMapper;
import dto.request.CarRequestDTO;
import dto.response.CarResponseDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import manager.RepairOrderManager;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import service.CarService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/cars")
@RequiredArgsConstructor
@Transactional
public class CarController {

    private final RepairOrderManager repairOrderManager;
    private final CarService carService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CarResponseDTO createCar(@Valid @RequestBody CarRequestDTO request) {
        return CarMapper.toDto(repairOrderManager.createCar(CarMapper.toEntity(request), request.ownerId()));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public CarResponseDTO findById(@PathVariable Long id) {
        return CarMapper.toDto(carService.findById(id));
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<CarResponseDTO> findAll() {
        return carService.findAll().stream().map(CarMapper::toDto).toList();
    }

    @DeleteMapping("/{id}")
    public void deleteCar(@PathVariable Long id) {
        carService.delete(id);
    }
}
