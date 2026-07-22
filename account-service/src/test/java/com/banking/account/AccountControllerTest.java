package com.banking.account;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AccountController.class)
class AccountControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AccountService service;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void getByNumber_returns200_whenFound() throws Exception {
        Account acc = Account.builder().id(1L).accountNumber("ACC0000000001")
                .customerId(1L).accountType(Account.AccountType.SAVINGS)
                .balance(new BigDecimal("100.00")).build();
        when(service.findByAccountNumber("ACC0000000001")).thenReturn(Optional.of(acc));

        mockMvc.perform(get("/api/accounts/number/ACC0000000001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value("ACC0000000001"));
    }

    @Test
    void credit_returns200_onSuccess() throws Exception {
        Account acc = Account.builder().id(1L).accountNumber("ACC0000000001")
                .balance(new BigDecimal("150.00")).build();
        when(service.credit(eq("ACC0000000001"), any(BigDecimal.class))).thenReturn(acc);

        mockMvc.perform(post("/api/accounts/credit")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(
                                Map.of("accountNumber", "ACC0000000001", "amount", "50.00"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(150.00));
    }

    @Test
    void debit_returns400_onInsufficientFunds() throws Exception {
        when(service.debit(eq("ACC0000000001"), any(BigDecimal.class)))
                .thenThrow(new IllegalArgumentException("Insufficient funds"));

        mockMvc.perform(post("/api/accounts/debit")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(
                                Map.of("accountNumber", "ACC0000000001", "amount", "9999.00"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Insufficient funds"));
    }
}
