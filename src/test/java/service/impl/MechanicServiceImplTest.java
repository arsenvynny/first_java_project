package service.impl;

import jakarta.persistence.EntityNotFoundException;
import domain.Mechanic;
import domain.Specialization;
import dto.request.MechanicUpdateRequestDTO;
import dto.response.MechanicResponseDTO;
import mapper.MechanicMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import repository.MechanicRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MechanicServiceImplTest {
    @Mock
    private MechanicRepository repository;
    private MechanicServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new MechanicServiceImpl(repository, new MechanicMapper());
    }

    @Test
    void create_whenMechanicIsNew_persistsAvailableMechanic() {
        Mechanic mechanic = mechanic(null, "Alex", Specialization.ENGINE_REPAIR);
        when(repository.save(mechanic)).thenReturn(mechanic);
        assertSame(mechanic, service.create(mechanic));
        assertTrue(mechanic.isAvailable());
        verify(repository).save(mechanic);
    }

    @Test
    void update_whenMechanicExists_changesStrippedNameAndSpecializationsAndKeepsAvailability() {
        Mechanic existing = mechanic(6L, "Old", Specialization.ENGINE_REPAIR);
        existing.setAvailable(false);
        when(repository.findById(6L)).thenReturn(Optional.of(existing));

        MechanicResponseDTO updated = service.update(
                new MechanicUpdateRequestDTO(6L, "  New  ", List.of(Specialization.ELECTRICIAN)));

        assertEquals("New", updated.name());
        assertEquals(List.of(Specialization.ELECTRICIAN), updated.specializations());
        assertFalse(updated.available());
        verify(repository).save(existing);
    }

    @Test
    void create_whenSpecializationIsListedTwice_rejectsMechanic() {
        Mechanic duplicate = mechanic(null, "Alex", Specialization.ENGINE_REPAIR);
        duplicate.setSpecializationList(List.of(Specialization.ENGINE_REPAIR, Specialization.ENGINE_REPAIR));
        assertThrows(IllegalArgumentException.class, () -> service.create(duplicate));
        verifyNoInteractions(repository);
    }

    @Test
    void update_whenMechanicIsUnknownOrSpecializationRepeats_rejectsUpdate() {
        when(repository.findById(9L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.update(
                new MechanicUpdateRequestDTO(9L, "Alex", List.of(Specialization.ENGINE_REPAIR))));

        when(repository.findById(6L)).thenReturn(Optional.of(mechanic(6L, "Alex", Specialization.CHASSIS)));
        assertThrows(IllegalArgumentException.class, () -> service.update(new MechanicUpdateRequestDTO(
                6L, "Alex", List.of(Specialization.CHASSIS, Specialization.CHASSIS))));

        verify(repository, never()).save(any());
    }

    @Test
    void findAllFindByIdAndDelete_whenMechanicsExist_usesRepository() {
        Mechanic mechanic = mechanic(2L, "Alex", Specialization.CHASSIS);
        when(repository.findById(2L)).thenReturn(Optional.of(mechanic));
        when(repository.findAll()).thenReturn(List.of(mechanic));
        assertSame(mechanic, service.findById(2L));
        assertEquals(List.of(mechanic), service.findAll());
        service.delete(2L);
        verify(repository).delete(mechanic);

        when(repository.findById(8L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.findById(8L));
        assertThrows(EntityNotFoundException.class, () -> service.delete(8L));
    }

    @Test
    void create_whenNameHasSurroundingSpaces_stripsIt() {
        Mechanic fresh = mechanic(null, "  Alex ", Specialization.ENGINE_REPAIR);
        when(repository.save(fresh)).thenReturn(fresh);
        service.create(fresh);
        assertEquals("Alex", fresh.getName());
    }

    private static Mechanic mechanic(Long id, String name, Specialization specialization) {
        Mechanic mechanic = new Mechanic();
        mechanic.setId(id);
        mechanic.setName(name);
        mechanic.setSpecializationList(new ArrayList<>(List.of(specialization)));
        return mechanic;
    }
}
