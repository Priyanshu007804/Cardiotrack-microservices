package com.cardio.patient.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import com.cardio.patient.dto.PatientRequestDTO;
import com.cardio.patient.dto.PatientResponseDTO;
import com.cardio.patient.dto.PatientUpdateRequestDTO;
import com.cardio.patient.event.PatientRegisteredEvent;
import com.cardio.patient.exception.ResourceNotFoundException;
import com.cardio.patient.model.Patient;
import com.cardio.patient.repository.PatientRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private PatientService patientService;

    @Test
    void testCreatePatient() {

        // Arrange
        PatientRequestDTO request = new PatientRequestDTO();
        request.setName("John Doe");
        request.setAge(45);
        request.setGender("Male");

        when(patientRepository.save(any(Patient.class)))
                .thenAnswer(invocation -> {
                    Patient patient = invocation.getArgument(0);
                    patient.setId(1L);
                    return patient;
                });

        // Act
        PatientResponseDTO response = patientService.createPatient(request);

        // Assert
        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("John Doe", response.getName());
        assertEquals(45, response.getAge());
        assertEquals("Male", response.getGender());

        verify(patientRepository, times(1))
                .save(any(Patient.class));

        verify(eventPublisher, times(1))
                .publishEvent(any(PatientRegisteredEvent.class));
    }

    @Test
    void testGetPatientByIdNotFound() {

        // Arrange
        when(patientRepository.findById(99L))
                .thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> patientService.getPatientById(99L));

        verify(patientRepository, times(1))
                .findById(99L);
    }

    @Test
    void testGetAllPatients() {

        // Arrange
        Patient patient1 = new Patient();
        patient1.setId(1L);
        patient1.setName("John Doe");
        patient1.setAge(45);
        patient1.setGender("Male");

        Patient patient2 = new Patient();
        patient2.setId(2L);
        patient2.setName("Jane Doe");
        patient2.setAge(35);
        patient2.setGender("Female");

        when(patientRepository.findAll())
                .thenReturn(List.of(patient1, patient2));

        // Act
        List<PatientResponseDTO> response = patientService.getAllPatients();

        // Assert
        assertEquals(2, response.size());

        assertEquals("John Doe", response.get(0).getName());
        assertEquals("Jane Doe", response.get(1).getName());

        verify(patientRepository, times(1)).findAll();
    }

    @Test
    void testGetPatientById() {

        // Arrange
        Patient patient = new Patient();
        patient.setId(1L);
        patient.setName("John Doe");
        patient.setAge(45);
        patient.setGender("Male");

        when(patientRepository.findById(1L))
                .thenReturn(Optional.of(patient));

        // Act
        PatientResponseDTO response = patientService.getPatientById(1L);

        // Assert
        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("John Doe", response.getName());
        assertEquals(45, response.getAge());

        verify(patientRepository, times(1))
                .findById(1L);
    }

    @Test
    void testDeletePatient() {

        // Arrange
        when(patientRepository.existsById(1L))
                .thenReturn(true);

        // Act
        patientService.deletePatient(1L);

        // Assert
        verify(patientRepository, times(1))
                .existsById(1L);

        verify(patientRepository, times(1))
                .deleteById(1L);
    }

    @Test
    void testDeletePatientNotFound() {

        // Arrange
        when(patientRepository.existsById(99L))
                .thenReturn(false);

        // Act & Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> patientService.deletePatient(99L));

        verify(patientRepository, never())
                .deleteById(99L);
    }

    @Test
    void testUpdatePatient() {

        // Arrange
        Patient patient = new Patient();
        patient.setId(1L);
        patient.setName("John Doe");
        patient.setAge(45);
        patient.setGender("Male");

        PatientUpdateRequestDTO request = new PatientUpdateRequestDTO();

        request.setName("John Updated");
        request.setAge(46);
        request.setGender("Male");

        when(patientRepository.findById(1L))
                .thenReturn(Optional.of(patient));

        when(patientRepository.save(any(Patient.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        PatientResponseDTO response = patientService.updatePatient(1L, request);

        // Assert
        assertEquals("John Updated", response.getName());
        assertEquals(46, response.getAge());
        assertEquals("Male", response.getGender());

        verify(patientRepository).findById(1L);
        verify(patientRepository).save(any(Patient.class));
    }

    @Test
    void testUpdatePatientNotFound() {

        // Arrange
        PatientUpdateRequestDTO request = new PatientUpdateRequestDTO();

        request.setName("Updated Name");
        request.setAge(30);
        request.setGender("Female");

        when(patientRepository.findById(99L))
                .thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> patientService.updatePatient(99L, request));

        verify(patientRepository, never())
                .save(any(Patient.class));
    }
}
