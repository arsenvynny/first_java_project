package controller;

import mapper.MechanicMapper;
import dto.request.MechanicRequestDTO;
import dto.request.MechanicUpdateRequestDTO;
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
    private final MechanicMapper mechanicMapper;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MechanicResponseDTO createMechanic(@Valid @RequestBody MechanicRequestDTO request) {
        return mechanicMapper.toDto(mechanicService.create(mechanicMapper.toEntity(request)));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public MechanicResponseDTO findById(@PathVariable Long id) {
        return mechanicMapper.toDto(mechanicService.findById(id));
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<MechanicResponseDTO> findAll() {
        return mechanicService.findAll().stream().map(mechanicMapper::toDto).toList();
    }

    @PutMapping
    public MechanicResponseDTO updateMechanic(@Valid @RequestBody MechanicUpdateRequestDTO request) {
        return mechanicService.update(request);
    }

    @DeleteMapping("/{id}")
    public void deleteMechanic(@PathVariable Long id) {
        mechanicService.delete(id);
    }
}
