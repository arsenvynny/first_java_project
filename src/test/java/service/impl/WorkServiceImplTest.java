package service.impl;

import jakarta.persistence.EntityNotFoundException;
import domain.Order;
import domain.Specialization;
import domain.Work;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import repository.WorkRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkServiceImplTest {
    @Mock
    private WorkRepository repository;
    private WorkServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new WorkServiceImpl(repository);
    }

    @Test
    void create_whenWorkIsNew_persistsWork() {
        Work work = work(null, "Replace belt", "100.00", "25.50");
        when(repository.save(work)).thenReturn(work);

        assertSame(work, service.create(work));
        verify(repository).save(work);
    }

    @Test
    void update_whenWorkExists_updatesEditableValuesAndPreservesState() {
        Work existing = work(4L, "Old", "10.00", "5.00");
        existing.setCompleted(true);
        Order order = new Order();
        existing.setOrder(order);
        Work changes = work(4L, "New", "20.25", "7.75");
        changes.setSpecialization(Specialization.ELECTRICIAN);
        when(repository.findById(4L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        assertSame(existing, service.update(changes));
        assertEquals("New", existing.getDescription());
        assertEquals(new BigDecimal("20.25"), existing.getWorkCost());
        assertEquals(new BigDecimal("7.75"), existing.getAutoPartsCost());
        assertEquals(Specialization.ELECTRICIAN, existing.getSpecialization());
        assertTrue(existing.isCompleted());
        assertSame(order, existing.getOrder());
        verify(repository).save(existing);
    }

    @Test
    void update_whenIdIsMissingOrWorkIsUnknown_rejectsUpdate() {
        assertThrows(IllegalArgumentException.class,
                () -> service.update(work(null, "Valid", "1.00", "2.00")));
        when(repository.findById(9L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class,
                () -> service.update(work(9L, "Valid", "1.00", "2.00")));
        verify(repository, never()).save(any());
    }

    @Test
    void findAllFindByIdAndDelete_whenWorkExists_usesRepository() {
        Work work = work(2L, "Repair", "10.00", "5.00");
        when(repository.findById(2L)).thenReturn(Optional.of(work));
        when(repository.findAll()).thenReturn(List.of(work));
        assertSame(work, service.findById(2L));
        assertEquals(List.of(work), service.findAll());
        service.delete(2L);
        verify(repository).delete(work);

        when(repository.findById(8L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.findById(8L));
        assertThrows(EntityNotFoundException.class, () -> service.delete(8L));
    }

    private static Work work(Long id, String description, String workCost, String partsCost) {
        Work work = new Work();
        work.setId(id);
        work.setDescription(description);
        work.setWorkCost(workCost == null ? null : new BigDecimal(workCost));
        work.setAutoPartsCost(partsCost == null ? null : new BigDecimal(partsCost));
        work.setSpecialization(Specialization.GENERAL_SERVICE);
        return work;
    }
}
