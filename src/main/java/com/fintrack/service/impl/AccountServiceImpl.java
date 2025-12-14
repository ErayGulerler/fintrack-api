package com.fintrack.service.impl;

import com.fintrack.dto.request.AccountRequest;
import com.fintrack.dto.response.AccountResponse;
import com.fintrack.entity.Account;
import com.fintrack.entity.User;
import com.fintrack.exception.ResourceNotFoundException;
import com.fintrack.repository.AccountRepository;
import com.fintrack.repository.UserRepository;
import com.fintrack.service.AccountService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class AccountServiceImpl implements AccountService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;

    public AccountServiceImpl(AccountRepository accountRepository, UserRepository userRepository) {
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
    }

    @Override
    public AccountResponse createAccount(AccountRequest request, String username) {
        User user = getUserOrThrow(username);

        Account account = new Account();
        account.setName(request.getName());
        account.setType(Account.AccountType.valueOf(request.getType().toUpperCase()));
        account.setCurrency(request.getCurrency());
        account.setUser(user);

        return AccountResponse.fromEntity(accountRepository.save(account));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountResponse> getUserAccounts(String username) {
        User user = getUserOrThrow(username);
        return accountRepository.findByUserId(user.getId()).stream()
                .map(AccountResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public AccountResponse getAccountById(Long id, String username) {
        Account account = getAccountAndCheckOwnership(id, username);
        return AccountResponse.fromEntity(account);
    }

    @Override
    public AccountResponse updateAccount(Long id, AccountRequest request, String username) {
        Account account = getAccountAndCheckOwnership(id, username);

        account.setName(request.getName());
        account.setType(Account.AccountType.valueOf(request.getType().toUpperCase()));
        account.setCurrency(request.getCurrency());

        return AccountResponse.fromEntity(accountRepository.save(account));
    }

    @Override
    public void deleteAccount(Long id, String username) {
        Account account = getAccountAndCheckOwnership(id, username);
        accountRepository.delete(account);
    }

    // --- helper methods ---

    /**
     * Finds account by ID and verifies that the logged-in user owns it.
     * Returns generic "not found" even for wrong owner - don't leak info about other users' data.
     */
    private Account getAccountAndCheckOwnership(Long accountId, String username) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account", accountId));

        if (!account.getUser().getUsername().equals(username)) {
            // same error as not found - don't reveal account exists for another user
            throw new ResourceNotFoundException("Account", accountId);
        }
        return account;
    }

    private User getUserOrThrow(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }
}
