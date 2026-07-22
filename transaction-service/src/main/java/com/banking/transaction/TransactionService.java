package com.banking.transaction;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.beans.factory.annotation.Value;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository repo;

    @Value("${services.account-service-url:http://localhost:9082}")
    private String accountServiceUrl;

    public List<Transaction> findAll() { return repo.findAll(); }
    public Optional<Transaction> findById(Long id) { return repo.findById(id); }
    public Optional<Transaction> findByTransactionId(String txnId) { return repo.findByTransactionId(txnId); }
    public List<Transaction> findByAccount(String accountNumber) { return repo.findAllByAccount(accountNumber); }

    public Transaction process(Transaction txn) {
        txn = repo.save(txn);
        try {
            RestTemplate restTemplate = new RestTemplate();
            if (txn.getType() == Transaction.TransactionType.DEPOSIT) {
                restTemplate.postForObject(accountServiceUrl + "/api/accounts/credit",
                        Map.of("accountNumber", txn.getFromAccount(), "amount", txn.getAmount()), Object.class);
            } else if (txn.getType() == Transaction.TransactionType.WITHDRAWAL) {
                restTemplate.postForObject(accountServiceUrl + "/api/accounts/debit",
                        Map.of("accountNumber", txn.getFromAccount(), "amount", txn.getAmount()), Object.class);
            } else if (txn.getType() == Transaction.TransactionType.TRANSFER && txn.getToAccount() != null) {
                restTemplate.postForObject(accountServiceUrl + "/api/accounts/debit",
                        Map.of("accountNumber", txn.getFromAccount(), "amount", txn.getAmount()), Object.class);
                restTemplate.postForObject(accountServiceUrl + "/api/accounts/credit",
                        Map.of("accountNumber", txn.getToAccount(), "amount", txn.getAmount()), Object.class);
            }
            txn.setStatus(Transaction.TransactionStatus.COMPLETED);
            txn.setCompletedAt(LocalDateTime.now());
        } catch (Exception e) {
            txn.setStatus(Transaction.TransactionStatus.FAILED);
        }
        return repo.save(txn);
    }

    public Transaction updateStatus(Long id, Transaction.TransactionStatus status) {
        return repo.findById(id).map(t -> { t.setStatus(status); return repo.save(t); })
                .orElseThrow(() -> new NoSuchElementException("Transaction not found: " + id));
    }

    public Map<String, Object> getStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("total_transactions", repo.count());
        stats.put("completed", repo.countByStatus(Transaction.TransactionStatus.COMPLETED));
        stats.put("pending", repo.countByStatus(Transaction.TransactionStatus.PENDING));
        stats.put("failed", repo.countByStatus(Transaction.TransactionStatus.FAILED));
        stats.put("total_deposits", repo.totalDeposits());
        stats.put("total_withdrawals", repo.totalWithdrawals());
        stats.put("total_transfers", repo.totalTransfers());
        return stats;
    }
}
