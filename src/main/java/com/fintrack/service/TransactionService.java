package com.fintrack.service;

import com.fintrack.dto.request.TransactionRequest;
import com.fintrack.dto.response.TransactionResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

public interface TransactionService {
    TransactionResponse createTransaction(TransactionRequest request, String username);
    Page<TransactionResponse> getUserTransactions(String username, Pageable pageable);
    List<TransactionResponse> getTransactionsByDateRange(String username, LocalDate start, LocalDate end);
    TransactionResponse getTransactionById(Long id, String username);
    void deleteTransaction(Long id, String username);
}
