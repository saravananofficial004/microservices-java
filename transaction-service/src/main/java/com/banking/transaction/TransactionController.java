package com.banking.transaction;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class TransactionController {

    private final TransactionService service;

    @GetMapping
    public List<Transaction> list(@RequestParam(required = false) String account) {
        return account != null ? service.findByAccount(account) : service.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Transaction> getById(@PathVariable Long id) {
        return service.findById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/txn/{txnId}")
    public ResponseEntity<Transaction> getByTxnId(@PathVariable String txnId) {
        return service.findByTransactionId(txnId).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<?> process(@Valid @RequestBody Transaction transaction) {
        try {
            return ResponseEntity.status(HttpStatus.CREATED).body(service.process(transaction));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        try {
            Transaction.TransactionStatus status = Transaction.TransactionStatus.valueOf(body.get("status").toUpperCase());
            return ResponseEntity.ok(service.updateStatus(id, status));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() { return service.getStats(); }
}
