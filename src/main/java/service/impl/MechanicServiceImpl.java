package service.impl;

import jakarta.persistence.EntityNotFoundException;
import domain.Mechanic;
import dto.request.MechanicUpdateRequestDTO;
import dto.response.MechanicResponseDTO;
import lombok.RequiredArgsConstructor;
import mapper.MechanicMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import repository.MechanicRepository;
import service.MechanicService;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class MechanicServiceImpl implements MechanicService {
    private final MechanicRepository repository;
    private final MechanicMapper mechanicMapper;

    @Override
    public Mechanic create(Mechanic mechanic) {
        stripName(mechanic);
        checkSpecializationsAreUnique(mechanic);
        return repository.save(mechanic);
    }

    @Override
    public MechanicResponseDTO update(MechanicUpdateRequestDTO request) {
        Mechanic mechanic = findById(request.id());

        mechanic.setName(request.name().strip());
        mechanic.setSpecializationList(new ArrayList<>(request.specializations()));
        checkSpecializationsAreUnique(mechanic);

        repository.save(mechanic);

        return mechanicMapper.toDto(mechanic);
    }

    @Override
    @Transactional(readOnly = true)
    public Mechanic findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Mechanic with id " + id + " does not exist"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Mechanic> findAll() {
        return repository.findAll();
    }

    @Override
    public void delete(Long id) {
        repository.delete(findById(id));
    }

    /** Removes spaces around the name before it is saved. */
    private static void stripName(Mechanic mechanic) {
        mechanic.setName(mechanic.getName().strip());
    }

    /** Not covered by MechanicRequestDTO: the same specialization must not be listed twice. */
    private static void checkSpecializationsAreUnique(Mechanic mechanic) {
        if (mechanic.getSpecializationList().stream().distinct().count()
                != mechanic.getSpecializationList().size()) {
            throw new IllegalArgumentException("Mechanic specializations must be unique");
        }
    }
}
