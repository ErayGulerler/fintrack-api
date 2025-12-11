package com.fintrack.dto.response;

import com.fintrack.entity.Account;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class AccountResponse {

    private Long id;
    private String name;
    private String type;
    private BigDecimal balance;
    private String currency;
    private LocalDateTime createdAt;

    /**
     * Convert entity to response DTO.
     * Using static factory instead of constructor to keep it clean
     * (saw this pattern on baeldung and it makes the controllers much simpler)
     */
    public static AccountResponse fromEntity(Account account) {
        AccountResponse r = new AccountResponse();
        r.id = account.getId();
        r.name = account.getName();
        r.type = account.getType().name();
        r.balance = account.getBalance();
        r.currency = account.getCurrency();
        r.createdAt = account.getCreatedAt();
        return r;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getType() { return type; }
    public BigDecimal getBalance() { return balance; }
    public String getCurrency() { return currency; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
