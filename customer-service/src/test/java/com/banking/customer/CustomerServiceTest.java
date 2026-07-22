package com.banking.customer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository repo;

    @InjectMocks
    private CustomerService service;

    private Customer sample;

    @BeforeEach
    void setUp() {
        sample = Customer.builder()
                .id(1L)
                .customerNumber("CUS-1")
                .firstName("Jane")
                .lastName("Doe")
                .email("jane@example.com")
                .phone("+15550100")
                .status(Customer.CustomerStatus.ACTIVE)
                .kycStatus(Customer.KycStatus.PENDING)
                .build();
    }

    @Test
    void create_savesNewCustomer_whenEmailIsUnique() {
        when(repo.findByEmail(sample.getEmail())).thenReturn(Optional.empty());
        when(repo.save(sample)).thenReturn(sample);

        Customer result = service.create(sample);

        assertEquals("jane@example.com", result.getEmail());
        verify(repo, times(1)).save(sample);
    }

    @Test
    void create_throws_whenEmailAlreadyRegistered() {
        when(repo.findByEmail(sample.getEmail())).thenReturn(Optional.of(sample));

        assertThrows(IllegalArgumentException.class, () -> service.create(sample));
        verify(repo, never()).save(any());
    }

    @Test
    void updateKyc_setsStatusToVerified() {
        when(repo.findById(1L)).thenReturn(Optional.of(sample));
        when(repo.save(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));

        Customer result = service.updateKyc(1L, Customer.KycStatus.VERIFIED);

        assertEquals(Customer.KycStatus.VERIFIED, result.getKycStatus());
    }

    @Test
    void updateKyc_throws_whenCustomerNotFound() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class,
                () -> service.updateKyc(99L, Customer.KycStatus.VERIFIED));
    }

    @Test
    void findAll_returnsAllCustomers() {
        when(repo.findAll()).thenReturn(List.of(sample));

        List<Customer> result = service.findAll();

        assertEquals(1, result.size());
        assertEquals("Jane", result.get(0).getFirstName());
    }

    @Test
    void getStats_returnsExpectedCounts() {
        when(repo.count()).thenReturn(10L);
        when(repo.countByStatus(Customer.CustomerStatus.ACTIVE)).thenReturn(8L);
        when(repo.countByKycStatus(Customer.KycStatus.VERIFIED)).thenReturn(5L);
        when(repo.countByKycStatus(Customer.KycStatus.PENDING)).thenReturn(3L);

        var stats = service.getStats();

        assertEquals(10L, stats.get("total_customers"));
        assertEquals(8L, stats.get("active_customers"));
        assertEquals(5L, stats.get("kyc_verified"));
        assertEquals(3L, stats.get("kyc_pending"));
    }
}
