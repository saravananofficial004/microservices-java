package com.banking.transaction;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository repo;

    @InjectMocks
    private TransactionService service;

    @BeforeEach
    void setUp() {
        // Point at an address with nothing listening, so outbound calls fail fast
        // and we can assert the FAILED status path without a live account-service.
        ReflectionTestUtils.setField(service, "accountServiceUrl", "http://localhost:1");
    }

    @Test
    void process_marksFailed_whenAccountServiceUnreachable() {
        Transaction txn = Transaction.builder()
                .fromAccount("ACC0000000001")
                .type(Transaction.TransactionType.DEPOSIT)
                .amount(new BigDecimal("50.00"))
                .build();

        when(repo.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        Transaction result = service.process(txn);

        assertEquals(Transaction.TransactionStatus.FAILED, result.getStatus());
        verify(repo, atLeast(2)).save(any(Transaction.class));
    }

    @Test
    void findByAccount_delegatesToRepository() {
        Transaction txn = Transaction.builder().fromAccount("ACC1").amount(BigDecimal.TEN)
                .type(Transaction.TransactionType.DEPOSIT).build();
        when(repo.findAllByAccount("ACC1")).thenReturn(List.of(txn));

        List<Transaction> result = service.findByAccount("ACC1");

        assertEquals(1, result.size());
        verify(repo).findAllByAccount("ACC1");
    }

    @Test
    void getStats_returnsExpectedCounts() {
        when(repo.count()).thenReturn(20L);
        when(repo.countByStatus(Transaction.TransactionStatus.COMPLETED)).thenReturn(15L);
        when(repo.countByStatus(Transaction.TransactionStatus.PENDING)).thenReturn(2L);
        when(repo.countByStatus(Transaction.TransactionStatus.FAILED)).thenReturn(3L);
        when(repo.totalDeposits()).thenReturn(new BigDecimal("5000.00"));
        when(repo.totalWithdrawals()).thenReturn(new BigDecimal("1200.00"));
        when(repo.totalTransfers()).thenReturn(new BigDecimal("800.00"));

        var stats = service.getStats();

        assertEquals(20L, stats.get("total_transactions"));
        assertEquals(15L, stats.get("completed"));
        assertEquals(new BigDecimal("5000.00"), stats.get("total_deposits"));
    }
}
