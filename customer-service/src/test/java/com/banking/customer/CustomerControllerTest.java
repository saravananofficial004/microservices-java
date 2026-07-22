package com.banking.customer;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CustomerController.class)
class CustomerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CustomerService service;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void getById_returns200_whenCustomerExists() throws Exception {
        Customer c = Customer.builder().id(1L).firstName("Jane").lastName("Doe")
                .email("jane@example.com").phone("+15550100")
                .status(Customer.CustomerStatus.ACTIVE).kycStatus(Customer.KycStatus.PENDING).build();
        when(service.findById(1L)).thenReturn(Optional.of(c));

        mockMvc.perform(get("/api/customers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Jane"));
    }

    @Test
    void getById_returns404_whenCustomerMissing() throws Exception {
        when(service.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/customers/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void list_returnsAllCustomers() throws Exception {
        Customer c = Customer.builder().id(1L).firstName("Jane").lastName("Doe")
                .email("jane@example.com").phone("+15550100").build();
        when(service.findAll()).thenReturn(List.of(c));

        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].firstName").value("Jane"));
    }

    @Test
    void create_returns201_onValidPayload() throws Exception {
        Customer input = Customer.builder().firstName("Jane").lastName("Doe")
                .email("jane@example.com").phone("+15550100").build();
        Customer saved = Customer.builder().id(1L).firstName("Jane").lastName("Doe")
                .email("jane@example.com").phone("+15550100").build();
        when(service.create(any(Customer.class))).thenReturn(saved);

        mockMvc.perform(post("/api/customers")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(input)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void create_returns400_onDuplicateEmail() throws Exception {
        Customer input = Customer.builder().firstName("Jane").lastName("Doe")
                .email("jane@example.com").phone("+15550100").build();
        when(service.create(any(Customer.class))).thenThrow(new IllegalArgumentException("Email already registered"));

        mockMvc.perform(post("/api/customers")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(input)))
                .andExpect(status().isBadRequest());
    }
}
