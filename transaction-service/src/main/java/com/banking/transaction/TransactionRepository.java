package com.banking.transaction;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.math.BigDecimal;
import java.util.*;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    Optional<Transaction> findByTransactionId(String transactionId);
    List<Transaction> findByFromAccount(String accountNumber);
    List<Transaction> findByToAccount(String accountNumber);
    List<Transaction> findByStatus(Transaction.TransactionStatus status);
    List<Transaction> findByType(Transaction.TransactionType type);

    @Query("SELECT t FROM Transaction t WHERE t.fromAccount = :acc OR t.toAccount = :acc ORDER BY t.transactionDate DESC")
    List<Transaction> findAllByAccount(String acc);

    long countByStatus(Transaction.TransactionStatus status);
    long countByType(Transaction.TransactionType type);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.type = 'DEPOSIT' AND t.status = 'COMPLETED'")
    BigDecimal totalDeposits();

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.type = 'WITHDRAWAL' AND t.status = 'COMPLETED'")
    BigDecimal totalWithdrawals();

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.type = 'TRANSFER' AND t.status = 'COMPLETED'")
    BigDecimal totalTransfers();
}
