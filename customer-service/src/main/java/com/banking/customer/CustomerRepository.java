package com.banking.customer;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    Optional<Customer> findByCustomerNumber(String customerNumber);
    Optional<Customer> findByEmail(String email);
    List<Customer> findByStatus(Customer.CustomerStatus status);
    List<Customer> findByKycStatus(Customer.KycStatus kycStatus);

    @Query("SELECT c FROM Customer c WHERE LOWER(c.firstName) LIKE LOWER(CONCAT('%',:q,'%')) " +
           "OR LOWER(c.lastName) LIKE LOWER(CONCAT('%',:q,'%')) " +
           "OR LOWER(c.email) LIKE LOWER(CONCAT('%',:q,'%')) " +
           "OR LOWER(c.customerNumber) LIKE LOWER(CONCAT('%',:q,'%'))")
    List<Customer> search(String q);

    long countByStatus(Customer.CustomerStatus status);
    long countByKycStatus(Customer.KycStatus kycStatus);
}
