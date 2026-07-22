package com.banking.account;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository repo;

    @InjectMocks
    private AccountService service;

    private Account sample;

    @BeforeEach
    void setUp() {
        sample = Account.builder()
                .id(1L)
                .accountNumber("ACC0000000001")
                .customerId(1L)
                .accountType(Account.AccountType.SAVINGS)
                .status(Account.AccountStatus.ACTIVE)
                .balance(new BigDecimal("100.00"))
                .overdraftLimit(BigDecimal.ZERO)
                .currency("USD")
                .build();
    }

    @Test
    void credit_increasesBalance() {
        when(repo.findByAccountNumber("ACC0000000001")).thenReturn(Optional.of(sample));
        when(repo.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        Account result = service.credit("ACC0000000001", new BigDecimal("50.00"));

        assertEquals(new BigDecimal("150.00"), result.getBalance());
    }

    @Test
    void debit_decreasesBalance_whenSufficientFunds() {
        when(repo.findByAccountNumber("ACC0000000001")).thenReturn(Optional.of(sample));
        when(repo.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        Account result = service.debit("ACC0000000001", new BigDecimal("30.00"));

        assertEquals(new BigDecimal("70.00"), result.getBalance());
    }

    @Test
    void debit_throws_whenInsufficientFunds() {
        when(repo.findByAccountNumber("ACC0000000001")).thenReturn(Optional.of(sample));

        assertThrows(IllegalArgumentException.class,
                () -> service.debit("ACC0000000001", new BigDecimal("500.00")));
        verify(repo, never()).save(any());
    }

    @Test
    void debit_allowsOverdraft_withinLimit() {
        sample.setOverdraftLimit(new BigDecimal("50.00"));
        when(repo.findByAccountNumber("ACC0000000001")).thenReturn(Optional.of(sample));
        when(repo.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        Account result = service.debit("ACC0000000001", new BigDecimal("130.00"));

        assertEquals(new BigDecimal("-30.00"), result.getBalance());
    }

    @Test
    void debit_throws_whenAccountNotActive() {
        sample.setStatus(Account.AccountStatus.FROZEN);
        when(repo.findByAccountNumber("ACC0000000001")).thenReturn(Optional.of(sample));

        assertThrows(IllegalStateException.class,
                () -> service.debit("ACC0000000001", new BigDecimal("10.00")));
    }

    @Test
    void credit_throws_whenAccountNotFound() {
        when(repo.findByAccountNumber("UNKNOWN")).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class,
                () -> service.credit("UNKNOWN", new BigDecimal("10.00")));
    }

    @Test
    void getStats_returnsExpectedTotals() {
        when(repo.count()).thenReturn(5L);
        when(repo.countByStatus(Account.AccountStatus.ACTIVE)).thenReturn(4L);
        when(repo.totalActiveBalance()).thenReturn(new BigDecimal("1000.00"));
        for (Account.AccountType t : Account.AccountType.values()) {
            when(repo.countByAccountType(t)).thenReturn(1L);
        }

        var stats = service.getStats();

        assertEquals(5L, stats.get("total_accounts"));
        assertEquals(4L, stats.get("active_accounts"));
        assertEquals(new BigDecimal("1000.00"), stats.get("total_balance"));
    }
}
