package com.fintrack.service.impl;

import com.fintrack.dto.response.AccountResponse;
import com.fintrack.dto.response.DashboardResponse;
import com.fintrack.dto.response.TransactionResponse;
import com.fintrack.entity.Transaction;
import com.fintrack.entity.User;
import com.fintrack.exception.ResourceNotFoundException;
import com.fintrack.repository.AccountRepository;
import com.fintrack.repository.TransactionRepository;
import com.fintrack.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.stream.Collectors;

/**
 * Aggregates data for the dashboard endpoint.
 * Didn't bother with an interface here since there's only one implementation
 * and I don't need to mock it separately in tests (it's tested through the controller).
 */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    public DashboardService(AccountRepository accountRepository,
                            TransactionRepository transactionRepository,
                            UserRepository userRepository) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    public DashboardResponse getDashboard(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        Long userId = user.getId();
        LocalDate monthStart = LocalDate.now().withDayOfMonth(1);
        LocalDate today = LocalDate.now();

        DashboardResponse dashboard = new DashboardResponse();

        // totals
        dashboard.setTotalBalance(accountRepository.getTotalBalanceByUserId(userId));

        BigDecimal income = transactionRepository.sumByUserIdAndTypeAndDateRange(
                userId, Transaction.TransactionType.INCOME, monthStart, today);
        BigDecimal expenses = transactionRepository.sumByUserIdAndTypeAndDateRange(
                userId, Transaction.TransactionType.EXPENSE, monthStart, today);

        dashboard.setMonthlyIncome(income);
        dashboard.setMonthlyExpenses(expenses);
        dashboard.setMonthlySavings(income.subtract(expenses));

        // accounts list
        dashboard.setAccounts(
                accountRepository.findByUserId(userId).stream()
                        .map(AccountResponse::fromEntity)
                        .collect(Collectors.toList()));

        // last 10 transactions
        var recentPage = transactionRepository.findByAccountUserId(
                userId, PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "date")));
        dashboard.setRecentTransactions(
                recentPage.map(TransactionResponse::fromEntity).getContent());

        return dashboard;
    }
}
