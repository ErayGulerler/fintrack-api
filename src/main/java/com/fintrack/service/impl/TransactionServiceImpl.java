package com.fintrack.service.impl;

import com.fintrack.dto.request.TransactionRequest;
import com.fintrack.dto.response.TransactionResponse;
import com.fintrack.entity.Account;
import com.fintrack.entity.Category;
import com.fintrack.entity.Transaction;
import com.fintrack.entity.User;
import com.fintrack.exception.ResourceNotFoundException;
import com.fintrack.repository.AccountRepository;
import com.fintrack.repository.CategoryRepository;
import com.fintrack.repository.TransactionRepository;
import com.fintrack.repository.UserRepository;
import com.fintrack.service.TransactionService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class TransactionServiceImpl implements TransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public TransactionServiceImpl(TransactionRepository transactionRepository,
                                  AccountRepository accountRepository,
                                  CategoryRepository categoryRepository,
                                  UserRepository userRepository) {
        this.transactionRepository = transactionRepository;
        this.accountRepository = accountRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    @Override
    public TransactionResponse createTransaction(TransactionRequest request, String username) {
        User user = getUserOrThrow(username);

        Account account = accountRepository.findById(request.getAccountId())
                .orElseThrow(() -> new ResourceNotFoundException("Account", request.getAccountId()));

        // make sure user owns this account
        if (!account.getUser().getId().equals(user.getId())) {
            throw new ResourceNotFoundException("Account", request.getAccountId());
        }

        Transaction tx = new Transaction();
        tx.setAmount(request.getAmount());
        tx.setType(Transaction.TransactionType.valueOf(request.getType().toUpperCase()));
        tx.setDate(request.getDate() != null ? request.getDate() : LocalDate.now());
        tx.setDescription(request.getDescription());
        tx.setPayee(request.getPayee());
        tx.setAccount(account);

        // category is optional
        if (request.getCategoryId() != null) {
            Category cat = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category", request.getCategoryId()));
            tx.setCategory(cat);
        }

        // update account balance based on transaction type
        adjustBalance(account, tx.getType(), tx.getAmount());

        Transaction saved = transactionRepository.save(tx);
        return TransactionResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TransactionResponse> getUserTransactions(String username, Pageable pageable) {
        User user = getUserOrThrow(username);
        return transactionRepository.findByAccountUserId(user.getId(), pageable)
                .map(TransactionResponse::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransactionResponse> getTransactionsByDateRange(
            String username, LocalDate start, LocalDate end) {
        User user = getUserOrThrow(username);
        return transactionRepository.findByUserIdAndDateRange(user.getId(), start, end)
                .stream()
                .map(TransactionResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionResponse getTransactionById(Long id, String username) {
        Transaction tx = getTransactionAndCheckOwnership(id, username);
        return TransactionResponse.fromEntity(tx);
    }

    @Override
    public void deleteTransaction(Long id, String username) {
        Transaction tx = getTransactionAndCheckOwnership(id, username);

        // reverse the balance change before deleting
        Account account = tx.getAccount();
        if (tx.getType() == Transaction.TransactionType.INCOME) {
            account.setBalance(account.getBalance().subtract(tx.getAmount()));
        } else if (tx.getType() == Transaction.TransactionType.EXPENSE) {
            account.setBalance(account.getBalance().add(tx.getAmount()));
        }
        accountRepository.save(account);

        transactionRepository.delete(tx);
    }

    private void adjustBalance(Account account, Transaction.TransactionType type, BigDecimal amount) {
        switch (type) {
            case INCOME -> account.setBalance(account.getBalance().add(amount));
            case EXPENSE -> account.setBalance(account.getBalance().subtract(amount));
            case TRANSFER -> {} // TODO: implement transfer between accounts
        }
        accountRepository.save(account);
    }

    private Transaction getTransactionAndCheckOwnership(Long txId, String username) {
        Transaction tx = transactionRepository.findById(txId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction", txId));

        if (!tx.getAccount().getUser().getUsername().equals(username)) {
            throw new ResourceNotFoundException("Transaction", txId);
        }
        return tx;
    }

    private User getUserOrThrow(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }
}
