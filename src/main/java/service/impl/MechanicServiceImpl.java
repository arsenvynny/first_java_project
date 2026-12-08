package service.impl;

import domain.Mechanic;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import repository.MechanicRepository;
import service.MechanicService;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class MechanicServiceImpl implements MechanicService {
    private final MechanicRepository repository;

    @Override
    public Mechanic create(Mechanic mechanic) {
        stripName(mechanic);
        checkSpecializationsAreUnique(mechanic);
        return repository.save(mechanic);
    }

    @Override
    public Mechanic update(Mechanic mechanic) {
        stripName(mechanic);
        checkSpecializationsAreUnique(mechanic);
        if (mechanic.getId() == null) {
            throw new IllegalArgumentException("A persisted mechanic must be specified for update");
        }
        Mechanic existing = findById(mechanic.getId());
        existing.setName(mechanic.getName());
        existing.setSpecializationList(mechanic.getSpecializationList());
        return repository.save(existing);
    }

    @Override
    @Transactional(readOnly = true)
    public Mechanic findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Mechanic with id " + id + " does not exist"));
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
