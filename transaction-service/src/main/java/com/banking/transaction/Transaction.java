package com.banking.transaction;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String transactionId;

    @NotBlank
    private String fromAccount;

    private String toAccount;

    @NotNull
    @DecimalMin("0.01")
    @Column(precision = 18, scale = 2)
    private BigDecimal amount;

    private String currency;

    @Enumerated(EnumType.STRING)
    @NotNull
    private TransactionType type;

    @Enumerated(EnumType.STRING)
    private TransactionStatus status;

    private String description;
    private String referenceNumber;
    private LocalDateTime transactionDate;
    private LocalDateTime completedAt;

    public enum TransactionType { DEPOSIT, WITHDRAWAL, TRANSFER, PAYMENT }
    public enum TransactionStatus { PENDING, COMPLETED, FAILED, REVERSED }

    @PrePersist
    protected void onCreate() {
        transactionDate = LocalDateTime.now();
        if (status == null) status = TransactionStatus.PENDING;
        if (currency == null) currency = "USD";
        if (transactionId == null)
            transactionId = "TXN" + System.currentTimeMillis() + String.format("%04d", (int)(Math.random() * 9999));
    }
}
