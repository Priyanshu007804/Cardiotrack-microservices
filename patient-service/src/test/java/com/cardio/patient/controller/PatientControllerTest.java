package com.cardio.patient.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.cardio.patient.config.JwtAuthenticationFilter;
import com.cardio.patient.config.SecurityConfig;
import com.cardio.patient.dto.PatientRequestDTO;
import com.cardio.patient.dto.PatientResponseDTO;
import com.cardio.patient.dto.PatientUpdateRequestDTO;
import com.cardio.patient.exception.ResourceNotFoundException;
import com.cardio.patient.security.JwtService;
import com.cardio.patient.service.PatientService;

@WebMvcTest(PatientController.class)
@Import({ SecurityConfig.class, JwtAuthenticationFilter.class })
class PatientControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PatientService patientService;

    @MockitoBean
    private JwtService jwtService;

    private UsernamePasswordAuthenticationToken patientAuth(Long userId) {
        return new UsernamePasswordAuthenticationToken(
                userId,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_PATIENT")));
    }

    @Test
    void testCreatePatient_Success() throws Exception {
        PatientResponseDTO response = new PatientResponseDTO(1L, "John Doe", 45, "Male");

        when(patientService.createPatient(any(PatientRequestDTO.class), isNull()))
                .thenReturn(response);

        mockMvc.perform(post("/api/patients")
                .with(user("staff").roles("STAFF"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "name": "John Doe",
                          "age": 45,
                          "gender": "Male"
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.name").value("John Doe"))
                .andExpect(jsonPath("$.age").value(45))
                .andExpect(jsonPath("$.gender").value("Male"));

        verify(patientService, times(1)).createPatient(any(PatientRequestDTO.class), isNull());
    }

    @Test
    void testCreatePatient_ValidationError() throws Exception {
        mockMvc.perform(post("/api/patients")
                .with(user("admin").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "name": "",
                          "age": 45,
                          "gender": "Male"
                        }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Patient name is required"));

        verify(patientService, never()).createPatient(any(), any());
    }

    @Test
    void testCreatePatient_ForbiddenForPatientRole() throws Exception {
        mockMvc.perform(post("/api/patients")
                .with(authentication(patientAuth(10L)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "name": "John Doe",
                          "age": 45,
                          "gender": "Male"
                        }
                        """))
                .andExpect(status().isForbidden());

        verify(patientService, never()).createPatient(any(), any());
    }

    @Test
    void testGetAllPatients_Success() throws Exception {
        List<PatientResponseDTO> patients = List.of(
                new PatientResponseDTO(1L, "John Doe", 45, "Male"),
                new PatientResponseDTO(2L, "Jane Doe", 35, "Female"));

        when(patientService.getAllPatients()).thenReturn(patients);

        mockMvc.perform(get("/api/patients")
                .with(user("doctor").roles("DOCTOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("John Doe"))
                .andExpect(jsonPath("$[1].name").value("Jane Doe"));

        verify(patientService, times(1)).getAllPatients();
    }

    @Test
    void testGetPatientById_Success() throws Exception {
        PatientResponseDTO response = new PatientResponseDTO(1L, "John Doe", 45, "Male");

        when(patientService.getPatientById(1L)).thenReturn(response);

        mockMvc.perform(get("/api/patients/1")
                .with(user("doctor").roles("DOCTOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.name").value("John Doe"));

        verify(patientService, times(1)).getPatientById(1L);
    }

    @Test
    void testGetPatientById_NotFound() throws Exception {
        when(patientService.getPatientById(99L))
                .thenThrow(new ResourceNotFoundException("Patient not found with id: 99"));

        mockMvc.perform(get("/api/patients/99")
                .with(user("admin").roles("ADMIN")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Patient not found with id: 99"));
    }

    @Test
    void testUpdatePatient_Success() throws Exception {
        PatientResponseDTO updated = new PatientResponseDTO(1L, "John Updated", 46, "Male");

        when(patientService.updatePatient(eq(1L), any(PatientUpdateRequestDTO.class)))
                .thenReturn(updated);

        mockMvc.perform(put("/api/patients/1")
                .with(user("staff").roles("STAFF"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "name": "John Updated",
                          "age": 46,
                          "gender": "Male"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("John Updated"))
                .andExpect(jsonPath("$.age").value(46));

        verify(patientService, times(1)).updatePatient(eq(1L), any(PatientUpdateRequestDTO.class));
    }

    @Test
    void testDeletePatient_SuccessForAdmin() throws Exception {
        doNothing().when(patientService).deletePatient(1L);

        mockMvc.perform(delete("/api/patients/1")
                .with(user("admin").roles("ADMIN")))
                .andExpect(status().isNoContent());

        verify(patientService, times(1)).deletePatient(1L);
    }

    @Test
    void testDeletePatient_ForbiddenForStaff() throws Exception {
        mockMvc.perform(delete("/api/patients/1")
                .with(user("staff").roles("STAFF")))
                .andExpect(status().isForbidden());

        verify(patientService, never()).deletePatient(1L);
    }

    @Test
    void testCreateMyProfile_Success() throws Exception {
        PatientResponseDTO response = new PatientResponseDTO(5L, "Priyanshu", 21, "Male");

        when(patientService.createMyPatientProfile(eq(10L), any(PatientRequestDTO.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/patients/me/profile")
                .with(authentication(patientAuth(10L)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "name": "Priyanshu",
                          "age": 21,
                          "gender": "Male"
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5L))
                .andExpect(jsonPath("$.name").value("Priyanshu"));

        verify(patientService, times(1))
                .createMyPatientProfile(eq(10L), any(PatientRequestDTO.class));
    }

    @Test
    void testGetMyProfile_Success() throws Exception {
        PatientResponseDTO response = new PatientResponseDTO(5L, "Priyanshu", 21, "Male");

        when(patientService.getMyPatientProfile(10L)).thenReturn(response);

        mockMvc.perform(get("/api/patients/me/profile")
                .with(authentication(patientAuth(10L))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5L))
                .andExpect(jsonPath("$.name").value("Priyanshu"));

        verify(patientService, times(1)).getMyPatientProfile(10L);
    }

    @Test
    void testUpdateMyProfile_Success() throws Exception {
        PatientResponseDTO updated = new PatientResponseDTO(5L, "Priyanshu Roy", 22, "Male");

        when(patientService.updateMyPatientProfile(eq(10L), any(PatientUpdateRequestDTO.class)))
                .thenReturn(updated);

        mockMvc.perform(put("/api/patients/me/profile")
                .with(authentication(patientAuth(10L)))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "name": "Priyanshu Roy",
                          "age": 22,
                          "gender": "Male"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Priyanshu Roy"))
                .andExpect(jsonPath("$.age").value(22));

        verify(patientService, times(1))
                .updateMyPatientProfile(eq(10L), any(PatientUpdateRequestDTO.class));
    }
}
