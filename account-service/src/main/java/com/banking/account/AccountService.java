package com.banking.account;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository repo;

    public List<Account> findAll() { return repo.findAll(); }
    public Optional<Account> findById(Long id) { return repo.findById(id); }
    public Optional<Account> findByAccountNumber(String num) { return repo.findByAccountNumber(num); }
    public List<Account> findByCustomerId(Long customerId) { return repo.findByCustomerId(customerId); }

    public Account create(Account account) { return repo.save(account); }

    public Account update(Long id, Account updated) {
        return repo.findById(id).map(a -> {
            a.setAccountType(updated.getAccountType());
            a.setOverdraftLimit(updated.getOverdraftLimit());
            a.setCurrency(updated.getCurrency());
            a.setBranchCode(updated.getBranchCode());
            return repo.save(a);
        }).orElseThrow(() -> new NoSuchElementException("Account not found: " + id));
    }

    @Transactional
    public Account credit(String accountNumber, BigDecimal amount) {
        Account acc = repo.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new NoSuchElementException("Account not found: " + accountNumber));
        if (acc.getStatus() != Account.AccountStatus.ACTIVE)
            throw new IllegalStateException("Account is not active");
        acc.setBalance(acc.getBalance().add(amount));
        return repo.save(acc);
    }

    @Transactional
    public Account debit(String accountNumber, BigDecimal amount) {
        Account acc = repo.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new NoSuchElementException("Account not found: " + accountNumber));
        if (acc.getStatus() != Account.AccountStatus.ACTIVE)
            throw new IllegalStateException("Account is not active");
        BigDecimal available = acc.getBalance().add(acc.getOverdraftLimit());
        if (amount.compareTo(available) > 0)
            throw new IllegalArgumentException("Insufficient funds");
        acc.setBalance(acc.getBalance().subtract(amount));
        return repo.save(acc);
    }

    public Account updateStatus(Long id, Account.AccountStatus status) {
        return repo.findById(id).map(a -> { a.setStatus(status); return repo.save(a); })
                .orElseThrow(() -> new NoSuchElementException("Account not found: " + id));
    }

    public void delete(Long id) { repo.deleteById(id); }

    public Map<String, Object> getStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("total_accounts", repo.count());
        stats.put("active_accounts", repo.countByStatus(Account.AccountStatus.ACTIVE));
        stats.put("total_balance", repo.totalActiveBalance());
        Map<String, Long> byType = new LinkedHashMap<>();
        for (Account.AccountType t : Account.AccountType.values())
            byType.put(t.name().toLowerCase(), repo.countByAccountType(t));
        stats.put("by_type", byType);
        return stats;
    }
}
