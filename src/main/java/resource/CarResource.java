package resource;

import dto.request.CarRequestDTO;
import dto.request.CarUpdateRequestDTO;
import dto.response.CarResponseDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import manager.RepairOrderManager;
import mapper.CarMapper;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import service.CarService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/cars")
@RequiredArgsConstructor
@Transactional
public class CarResource {

    private final RepairOrderManager repairOrderManager;
    private final CarService carService;
    private final CarMapper carMapper;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CarResponseDTO createCar(@Valid @RequestBody CarRequestDTO request) {
        return repairOrderManager.createCar(request);
    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    @Transactional(readOnly = true)
    public CarResponseDTO findById(@PathVariable Long id) {

        return carMapper.toDto(carService.findById(id));
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    @Transactional(readOnly = true)
    public List<CarResponseDTO> findAll() {
        return carService.findAll()
                .stream()
                .map(carMapper::toDto)
                .toList();
    }

    @PutMapping
    @ResponseStatus(HttpStatus.OK)
    public CarResponseDTO updateCar(@Valid @RequestBody CarUpdateRequestDTO request) {
        return carService.update(request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCar(@PathVariable Long id) {

        carService.delete(id);
    }
}
