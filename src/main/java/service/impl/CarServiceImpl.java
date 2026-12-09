package service.impl;

import jakarta.persistence.EntityNotFoundException;
import domain.Car;
import dto.request.CarUpdateRequestDTO;
import dto.response.CarResponseDTO;
import lombok.RequiredArgsConstructor;
import mapper.CarMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import repository.CarRepository;
import service.CarService;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class CarServiceImpl implements CarService {
    private final CarRepository carRepository;
    private final CarMapper carMapper;

    @Override
    public Car create(Car car) {
        stripNames(car);
        return carRepository.save(car);
    }

    @Override
    @Transactional(readOnly = true)
    public Car findById(Long id) {
        return carRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Car with id " + id + " does not exist"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Car> findAll() {
        return carRepository.findAll();
    }

    @Override
    public CarResponseDTO update(CarUpdateRequestDTO request) {
        Car car = findById(request.id());

        car.setMark(request.mark().strip());
        car.setModel(request.model().strip());
        car.setYear(request.year());

        carRepository.save(car);

        return carMapper.toDto(car);
    }

    @Override
    public void delete(Long id) {
        Car car = findById(id);
        carRepository.delete(car);
    }

    private static void stripNames(Car car) {
        car.setMark(car.getMark().strip());
        car.setModel(car.getModel().strip());
    }
}
