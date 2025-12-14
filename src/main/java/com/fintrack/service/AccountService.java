package com.fintrack.service;

import com.fintrack.dto.request.AccountRequest;
import com.fintrack.dto.response.AccountResponse;
import java.util.List;

public interface AccountService {
    AccountResponse createAccount(AccountRequest request, String username);
    List<AccountResponse> getUserAccounts(String username);
    AccountResponse getAccountById(Long id, String username);
    AccountResponse updateAccount(Long id, AccountRequest request, String username);
    void deleteAccount(Long id, String username);
}
