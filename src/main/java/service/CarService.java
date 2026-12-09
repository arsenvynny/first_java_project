package service;

import dto.request.CarUpdateRequestDTO;
import dto.response.CarResponseDTO;
import domain.Car;

import java.util.List;

public interface CarService {
    Car create(Car car);

    Car findById(Long id);

    List<Car> findAll();

    CarResponseDTO update(CarUpdateRequestDTO request);

    void delete(Long id);
}
