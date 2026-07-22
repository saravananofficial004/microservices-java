package com.banking.transaction;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TransactionController.class)
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TransactionService service;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void list_returnsAllTransactions() throws Exception {
        Transaction txn = Transaction.builder().id(1L).transactionId("TXN123")
                .fromAccount("ACC1").type(Transaction.TransactionType.DEPOSIT)
                .amount(new BigDecimal("100.00")).status(Transaction.TransactionStatus.COMPLETED).build();
        when(service.findAll()).thenReturn(List.of(txn));

        mockMvc.perform(get("/api/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].transactionId").value("TXN123"));
    }

    @Test
    void process_returns201_onSuccess() throws Exception {
        Transaction input = Transaction.builder().fromAccount("ACC1")
                .type(Transaction.TransactionType.DEPOSIT).amount(new BigDecimal("100.00")).build();
        Transaction saved = Transaction.builder().id(1L).transactionId("TXN123").fromAccount("ACC1")
                .type(Transaction.TransactionType.DEPOSIT).amount(new BigDecimal("100.00"))
                .status(Transaction.TransactionStatus.COMPLETED).build();
        when(service.process(any(Transaction.class))).thenReturn(saved);

        mockMvc.perform(post("/api/transactions")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(input)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void getByTxnId_returns404_whenMissing() throws Exception {
        when(service.findByTransactionId("UNKNOWN")).thenReturn(java.util.Optional.empty());

        mockMvc.perform(get("/api/transactions/txn/UNKNOWN"))
                .andExpect(status().isNotFound());
    }
}
