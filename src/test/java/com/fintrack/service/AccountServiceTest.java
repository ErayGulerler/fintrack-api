package com.fintrack.service;

import com.fintrack.dto.request.AccountRequest;
import com.fintrack.dto.response.AccountResponse;
import com.fintrack.entity.Account;
import com.fintrack.entity.User;
import com.fintrack.exception.ResourceNotFoundException;
import com.fintrack.repository.AccountRepository;
import com.fintrack.repository.UserRepository;
import com.fintrack.service.impl.AccountServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AccountServiceImpl accountService;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = new User("jankowalski", "jan@test.pl", "encodedpass");
        testUser.setId(1L);
    }

    @Test
    @DisplayName("creating account should save and return response")
    void createAccount_happyPath() {
        AccountRequest request = new AccountRequest("Konto glowne", "CHECKING");

        Account saved = new Account("Konto glowne", Account.AccountType.CHECKING, testUser);
        saved.setId(1L);
        saved.setBalance(BigDecimal.ZERO);

        when(userRepository.findByUsername("jankowalski")).thenReturn(Optional.of(testUser));
        when(accountRepository.save(any(Account.class))).thenReturn(saved);

        AccountResponse response = accountService.createAccount(request, "jankowalski");

        assertNotNull(response);
        assertEquals("Konto glowne", response.getName());
        assertEquals("CHECKING", response.getType());
        verify(accountRepository, times(1)).save(any(Account.class));
    }

    @Test
    @DisplayName("should return both accounts for user")
    void getUserAccounts_returnsList() {
        Account checking = new Account("Biezace", Account.AccountType.CHECKING, testUser);
        checking.setId(1L);
        checking.setBalance(new BigDecimal("1500.00"));

        Account savings = new Account("Oszczednosci", Account.AccountType.SAVINGS, testUser);
        savings.setId(2L);
        savings.setBalance(new BigDecimal("5000.00"));

        when(userRepository.findByUsername("jankowalski")).thenReturn(Optional.of(testUser));
        when(accountRepository.findByUserId(1L)).thenReturn(List.of(checking, savings));

        List<AccountResponse> result = accountService.getUserAccounts("jankowalski");

        assertEquals(2, result.size());
        assertEquals("Biezace", result.get(0).getName());
        assertEquals("Oszczednosci", result.get(1).getName());
    }

    @Test
    @DisplayName("get by id - should throw when account doesn't exist")
    void getAccountById_notFound() {
        when(accountRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> accountService.getAccountById(99L, "jankowalski"));
    }

    @Test
    @DisplayName("should not allow accessing another user's account")
    void getAccountById_wrongOwner_throwsNotFound() {
        User otherUser = new User("someone_else", "other@test.pl", "pass");
        otherUser.setId(2L);

        Account otherAccount = new Account("Not yours", Account.AccountType.CHECKING, otherUser);
        otherAccount.setId(1L);

        when(accountRepository.findById(1L)).thenReturn(Optional.of(otherAccount));

        // should throw not-found, not "access denied" - we don't want to leak that
        // the account exists for another user
        assertThrows(ResourceNotFoundException.class,
                () -> accountService.getAccountById(1L, "jankowalski"));
    }

    @Test
    @DisplayName("delete should call repository delete")
    void deleteAccount_success() {
        Account account = new Account("Do usuniecia", Account.AccountType.CASH, testUser);
        account.setId(1L);

        when(accountRepository.findById(1L)).thenReturn(Optional.of(account));

        accountService.deleteAccount(1L, "jankowalski");

        verify(accountRepository).delete(account);
    }

    @Test
    @DisplayName("update should change name and type")
    void updateAccount_changesFields() {
        Account existing = new Account("Old Name", Account.AccountType.CHECKING, testUser);
        existing.setId(1L);
        existing.setBalance(new BigDecimal("500.00"));

        AccountRequest updateReq = new AccountRequest("Renamed Account", "SAVINGS");

        when(accountRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));

        AccountResponse result = accountService.updateAccount(1L, updateReq, "jankowalski");

        assertEquals("Renamed Account", result.getName());
        assertEquals("SAVINGS", result.getType());
    }

    @Disabled("need to figure out how to test currency conversion - skipping for now")
    @Test
    @DisplayName("should handle multi-currency accounts")
    void multiCurrency_placeholder() {
        // TODO: test EUR/USD accounts once conversion logic is added
        fail("not implemented yet");
    }
}
