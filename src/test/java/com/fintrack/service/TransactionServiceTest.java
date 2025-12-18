package com.fintrack.service;

import com.fintrack.dto.request.TransactionRequest;
import com.fintrack.dto.response.TransactionResponse;
import com.fintrack.entity.Account;
import com.fintrack.entity.Transaction;
import com.fintrack.entity.User;
import com.fintrack.exception.ResourceNotFoundException;
import com.fintrack.repository.AccountRepository;
import com.fintrack.repository.CategoryRepository;
import com.fintrack.repository.TransactionRepository;
import com.fintrack.repository.UserRepository;
import com.fintrack.service.impl.TransactionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock private TransactionRepository transactionRepository;
    @Mock private AccountRepository accountRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks
    private TransactionServiceImpl transactionService;

    private User testUser;
    private Account checkingAccount;

    @BeforeEach
    void setUp() {
        testUser = new User("jankowalski", "jan@test.pl", "encoded");
        testUser.setId(1L);

        checkingAccount = new Account("Konto biezace", Account.AccountType.CHECKING, testUser);
        checkingAccount.setId(1L);
        checkingAccount.setBalance(new BigDecimal("2000.00"));
    }

    @Test
    @DisplayName("income transaction should increase account balance")
    void createIncome_addsToBalance() {
        TransactionRequest req = new TransactionRequest();
        req.setAmount(new BigDecimal("500.00"));
        req.setType("INCOME");
        req.setAccountId(1L);
        req.setDescription("Freelance za strone");
        req.setDate(LocalDate.now());

        Transaction saved = new Transaction(
                new BigDecimal("500.00"), Transaction.TransactionType.INCOME,
                "Freelance za strone", checkingAccount);
        saved.setId(1L);
        saved.setDate(LocalDate.now());

        when(userRepository.findByUsername("jankowalski")).thenReturn(Optional.of(testUser));
        when(accountRepository.findById(1L)).thenReturn(Optional.of(checkingAccount));
        when(transactionRepository.save(any(Transaction.class))).thenReturn(saved);
        when(accountRepository.save(any(Account.class))).thenReturn(checkingAccount);

        TransactionResponse response = transactionService.createTransaction(req, "jankowalski");

        assertNotNull(response);
        assertEquals(new BigDecimal("500.00"), response.getAmount());
        assertEquals("INCOME", response.getType());

        // balance: 2000 + 500 = 2500
        assertEquals(new BigDecimal("2500.00"), checkingAccount.getBalance());
    }

    @Test
    @DisplayName("expense should decrease balance")
    void createExpense_subtractsFromBalance() {
        TransactionRequest req = new TransactionRequest();
        req.setAmount(new BigDecimal("150.00"));
        req.setType("EXPENSE");
        req.setAccountId(1L);
        req.setDescription("Zakupy Biedronka");

        Transaction saved = new Transaction(
                new BigDecimal("150.00"), Transaction.TransactionType.EXPENSE,
                "Zakupy Biedronka", checkingAccount);
        saved.setId(2L);
        saved.setDate(LocalDate.now());

        when(userRepository.findByUsername("jankowalski")).thenReturn(Optional.of(testUser));
        when(accountRepository.findById(1L)).thenReturn(Optional.of(checkingAccount));
        when(transactionRepository.save(any(Transaction.class))).thenReturn(saved);
        when(accountRepository.save(any(Account.class))).thenReturn(checkingAccount);

        TransactionResponse response = transactionService.createTransaction(req, "jankowalski");

        assertEquals(new BigDecimal("150.00"), response.getAmount());
        // 2000 - 150 = 1850
        assertEquals(new BigDecimal("1850.00"), checkingAccount.getBalance());
    }

    @Test
    @DisplayName("should throw when account ID doesn't exist")
    void createTransaction_badAccountId_throws() {
        TransactionRequest req = new TransactionRequest();
        req.setAmount(new BigDecimal("100.00"));
        req.setType("EXPENSE");
        req.setAccountId(99L);

        when(userRepository.findByUsername("jankowalski")).thenReturn(Optional.of(testUser));
        when(accountRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> transactionService.createTransaction(req, "jankowalski"));
    }

    @Test
    @DisplayName("deleting expense should add money back to account")
    void deleteExpense_reversesBalance() {
        Transaction expense = new Transaction(
                new BigDecimal("200.00"), Transaction.TransactionType.EXPENSE,
                "Stara transakcja", checkingAccount);
        expense.setId(1L);
        expense.setDate(LocalDate.now());

        when(transactionRepository.findById(1L)).thenReturn(Optional.of(expense));
        when(accountRepository.save(any(Account.class))).thenReturn(checkingAccount);

        transactionService.deleteTransaction(1L, "jankowalski");

        // deleting a 200 expense should add 200 back: 2000 + 200 = 2200
        assertEquals(new BigDecimal("2200.00"), checkingAccount.getBalance());
        verify(transactionRepository).delete(expense);
    }

    @Test
    @DisplayName("can't view someone else's transaction")
    void getTransaction_wrongUser_throws() {
        User otherUser = new User("other_guy", "other@test.pl", "pass");
        otherUser.setId(2L);
        Account otherAccount = new Account("Not mine", Account.AccountType.CHECKING, otherUser);
        otherAccount.setId(2L);

        Transaction otherTx = new Transaction(
                new BigDecimal("100.00"), Transaction.TransactionType.EXPENSE,
                "not my business", otherAccount);
        otherTx.setId(5L);

        when(transactionRepository.findById(5L)).thenReturn(Optional.of(otherTx));

        assertThrows(ResourceNotFoundException.class,
                () -> transactionService.getTransactionById(5L, "jankowalski"));
    }
}
