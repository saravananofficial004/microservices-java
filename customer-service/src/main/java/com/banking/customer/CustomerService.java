package com.banking.customer;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository repo;

    public List<Customer> findAll() { return repo.findAll(); }

    public Optional<Customer> findById(Long id) { return repo.findById(id); }

    public Optional<Customer> findByCustomerNumber(String num) { return repo.findByCustomerNumber(num); }

    public List<Customer> search(String q) { return repo.search(q); }

    public Customer create(Customer customer) {
        if (repo.findByEmail(customer.getEmail()).isPresent())
            throw new IllegalArgumentException("Email already registered");
        return repo.save(customer);
    }

    public Customer update(Long id, Customer updated) {
        return repo.findById(id).map(c -> {
            c.setFirstName(updated.getFirstName());
            c.setLastName(updated.getLastName());
            c.setPhone(updated.getPhone());
            c.setAddress(updated.getAddress());
            c.setDateOfBirth(updated.getDateOfBirth());
            return repo.save(c);
        }).orElseThrow(() -> new NoSuchElementException("Customer not found: " + id));
    }

    public Customer updateStatus(Long id, Customer.CustomerStatus status) {
        return repo.findById(id).map(c -> { c.setStatus(status); return repo.save(c); })
                .orElseThrow(() -> new NoSuchElementException("Customer not found: " + id));
    }

    public Customer updateKyc(Long id, Customer.KycStatus kyc) {
        return repo.findById(id).map(c -> { c.setKycStatus(kyc); return repo.save(c); })
                .orElseThrow(() -> new NoSuchElementException("Customer not found: " + id));
    }

    public void delete(Long id) { repo.deleteById(id); }

    public Map<String, Object> getStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("total_customers", repo.count());
        stats.put("active_customers", repo.countByStatus(Customer.CustomerStatus.ACTIVE));
        stats.put("kyc_verified", repo.countByKycStatus(Customer.KycStatus.VERIFIED));
        stats.put("kyc_pending", repo.countByKycStatus(Customer.KycStatus.PENDING));
        return stats;
    }
}
