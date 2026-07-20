package com.banking.account;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "accounts")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String accountNumber;

    @NotNull
    private Long customerId;

    @Enumerated(EnumType.STRING)
    @NotNull
    private AccountType accountType;

    @Enumerated(EnumType.STRING)
    private AccountStatus status;

    @DecimalMin("0.00")
    @Column(precision = 18, scale = 2)
    private BigDecimal balance;

    @Column(precision = 18, scale = 2)
    private BigDecimal overdraftLimit;

    private String currency;
    private String branchCode;
    private LocalDateTime openedAt;
    private LocalDateTime updatedAt;

    public enum AccountType { SAVINGS, CURRENT, FIXED_DEPOSIT, LOAN }
    public enum AccountStatus { ACTIVE, INACTIVE, FROZEN, CLOSED }

    @PrePersist
    protected void onCreate() {
        openedAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (status == null) status = AccountStatus.ACTIVE;
        if (balance == null) balance = BigDecimal.ZERO;
        if (overdraftLimit == null) overdraftLimit = BigDecimal.ZERO;
        if (currency == null) currency = "USD";
        if (accountNumber == null)
            accountNumber = "ACC" + String.format("%010d", (long)(Math.random() * 9_000_000_000L) + 1_000_000_000L);
    }

    @PreUpdate
    protected void onUpdate() { updatedAt = LocalDateTime.now(); }
}
