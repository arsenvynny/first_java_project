package controller;

import mapper.MechanicMapper;
import dto.request.MechanicRequestDTO;
import dto.response.MechanicResponseDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import service.MechanicService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/mechanics")
@RequiredArgsConstructor
@Transactional
public class MechanicController {

    private final MechanicService mechanicService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MechanicResponseDTO createMechanic(@Valid @RequestBody MechanicRequestDTO request) {
        return MechanicMapper.toDto(mechanicService.create(MechanicMapper.toEntity(request)));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public MechanicResponseDTO findById(@PathVariable Long id) {
        return MechanicMapper.toDto(mechanicService.findById(id));
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<MechanicResponseDTO> findAll() {
        return mechanicService.findAll().stream().map(MechanicMapper::toDto).toList();
    }

    @DeleteMapping("/{id}")
    public void deleteMechanic(@PathVariable Long id) {
        mechanicService.delete(id);
    }
}
