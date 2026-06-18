/**
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements. See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership. The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package com.acme.fineract.accounting.engine.service;

import com.acme.fineract.accounting.engine.data.request.CreateAccountRequest;
import com.acme.fineract.accounting.engine.data.response.AccountResponse;
import com.acme.fineract.accounting.engine.domain.AcmeAccountingAccount;
import com.acme.fineract.accounting.engine.domain.AcmeAccountingAccountRepository;
import com.acme.fineract.accounting.engine.exception.ResourceNotFoundException;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AccountingAccountService {

    private final AcmeAccountingAccountRepository accountRepository;
    private final AccountingMapper accountingMapper;

    public AccountingAccountService(AcmeAccountingAccountRepository accountRepository, AccountingMapper accountingMapper) {
        this.accountRepository = accountRepository;
        this.accountingMapper = accountingMapper;
    }

    public AccountResponse create(CreateAccountRequest request) {
        validateCreateAccountRequest(request);
        if (accountRepository.existsByAccountCode(request.accountCode())) {
            throw new IllegalArgumentException("Account code already exists: " + request.accountCode());
        }
        AcmeAccountingAccount account = new AcmeAccountingAccount(request.accountCode().trim(), request.accountName().trim(),
                request.accountType(), request.currencyCode().trim().toUpperCase(), defaultTrue(request.allowManualEntries()),
                defaultFalse(request.disabled()), LocalDateTime.now());
        return accountingMapper.mapAccount(accountRepository.save(account));
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getAll() {
        return accountRepository.findAll().stream().map(accountingMapper::mapAccount).toList();
    }

    @Transactional(readOnly = true)
    public AccountResponse getById(Long accountId) {
        return accountingMapper.mapAccount(getAccount(accountId));
    }

    @Transactional(readOnly = true)
    public AcmeAccountingAccount getAccount(Long accountId) {
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + accountId));
    }

    private void validateCreateAccountRequest(CreateAccountRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request is required");
        }
        if (isBlank(request.accountCode())) {
            throw new IllegalArgumentException("Account code is required");
        }
        if (isBlank(request.accountName())) {
            throw new IllegalArgumentException("Account name is required");
        }
        if (request.accountType() == null) {
            throw new IllegalArgumentException("Account type is required");
        }
        if (isBlank(request.currencyCode()) || request.currencyCode().trim().length() != 3) {
            throw new IllegalArgumentException("Currency code must be a 3-letter code");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private boolean defaultTrue(Boolean value) {
        return value == null || value;
    }

    private boolean defaultFalse(Boolean value) {
        return value != null && value;
    }
}
