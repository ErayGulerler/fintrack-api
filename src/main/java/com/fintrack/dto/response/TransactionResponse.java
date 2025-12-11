package com.fintrack.dto.response;

import com.fintrack.entity.Transaction;
import java.math.BigDecimal;
import java.time.LocalDate;

public class TransactionResponse {

    private Long id;
    private BigDecimal amount;
    private String type;
    private LocalDate date;
    private String description;
    private String payee;
    private Long accountId;
    private String accountName;
    private Long categoryId;
    private String categoryName;

    public static TransactionResponse fromEntity(Transaction tx) {
        TransactionResponse r = new TransactionResponse();
        r.id = tx.getId();
        r.amount = tx.getAmount();
        r.type = tx.getType().name();
        r.date = tx.getDate();
        r.description = tx.getDescription();
        r.payee = tx.getPayee();
        r.accountId = tx.getAccount().getId();
        r.accountName = tx.getAccount().getName();
        if (tx.getCategory() != null) {
            r.categoryId = tx.getCategory().getId();
            r.categoryName = tx.getCategory().getName();
        }
        return r;
    }

    // getters only (response DTOs don't need setters)
    public Long getId() { return id; }
    public BigDecimal getAmount() { return amount; }
    public String getType() { return type; }
    public LocalDate getDate() { return date; }
    public String getDescription() { return description; }
    public String getPayee() { return payee; }
    public Long getAccountId() { return accountId; }
    public String getAccountName() { return accountName; }
    public Long getCategoryId() { return categoryId; }
    public String getCategoryName() { return categoryName; }
}
