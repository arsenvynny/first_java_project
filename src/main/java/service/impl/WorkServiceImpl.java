package service.impl;

import jakarta.persistence.EntityNotFoundException;
import domain.Work;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import repository.WorkRepository;
import service.WorkService;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class WorkServiceImpl implements WorkService {
    private final WorkRepository repository;

    @Override
    public Work create(Work work) {
        return repository.save(work);
    }

    @Override
    public Work update(Work work) {
        if (work.getId() == null) {
            throw new IllegalArgumentException("A persisted work item must be specified for update");
        }
        Work existingWork = findById(work.getId());
        existingWork.setDescription(work.getDescription());
        existingWork.setWorkCost(work.getWorkCost());
        existingWork.setAutoPartsCost(work.getAutoPartsCost());
        existingWork.setSpecialization(work.getSpecialization());
        return repository.save(existingWork);
    }

    @Override
    @Transactional(readOnly = true)
    public Work findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Work with id " + id + " does not exist"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Work> findAll() {
        return repository.findAll();
    }

    @Override
    public void delete(Long id) {
        repository.delete(findById(id));
    }

}
