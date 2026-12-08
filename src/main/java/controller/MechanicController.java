package controller;

import domain.Mechanic;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import service.MechanicService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/mechanics")
@RequiredArgsConstructor
public class MechanicController {

    private final MechanicService mechanicService;

    @PostMapping
    public Mechanic createMechanic(@RequestBody Mechanic mechanic) {

        return mechanicService.create(mechanic);
    }

    @GetMapping("/{id}")
    public Mechanic findById(@PathVariable Long id) {

        return mechanicService.findById(id);
    }

    @DeleteMapping("/{id}")
    public void deleteMechanic(@PathVariable Long id) {

        mechanicService.delete(id);
    }

    @GetMapping
    public List<Mechanic> findAll() {

        return mechanicService.findAll();
    }
}
