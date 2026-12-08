package service.impl;

import domain.Car;
import lombok.RequiredArgsConstructor;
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

    @Override
    public Car create(Car car) {
        stripNames(car);
        return carRepository.save(car);
    }

    @Override
    @Transactional(readOnly = true)
    public Car findById(Long id) {
        return carRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Car with id " + id + " does not exist"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Car> findAll() {
        return carRepository.findAll();
    }

    @Override
    public Car update(Car car) {
        stripNames(car);
        if (car.getId() == null || !carRepository.existsById(car.getId())) {
            throw new IllegalArgumentException("A persisted car must be specified for update");
        }
        return carRepository.save(car);
    }

    @Override
    public void delete(Long id) {
        Car car = findById(id);
        carRepository.delete(car);
    }

    /** Removes spaces around the make and model before they are saved. */
    private static void stripNames(Car car) {
        car.setMark(car.getMark().strip());
        car.setModel(car.getModel().strip());
    }
}
