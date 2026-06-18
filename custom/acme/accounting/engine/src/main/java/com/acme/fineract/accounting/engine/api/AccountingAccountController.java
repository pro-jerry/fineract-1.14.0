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
package com.acme.fineract.accounting.engine.api;

import com.acme.fineract.accounting.engine.data.request.CreateAccountRequest;
import com.acme.fineract.accounting.engine.data.response.AccountBalanceResponse;
import com.acme.fineract.accounting.engine.data.response.AccountResponse;
import com.acme.fineract.accounting.engine.data.response.LedgerLineResponse;
import com.acme.fineract.accounting.engine.service.AccountingAccountService;
import com.acme.fineract.accounting.engine.service.LedgerQueryService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/acme/accounting/accounts")
public class AccountingAccountController {

    private final AccountingAccountService accountingAccountService;
    private final LedgerQueryService ledgerQueryService;

    public AccountingAccountController(AccountingAccountService accountingAccountService, LedgerQueryService ledgerQueryService) {
        this.accountingAccountService = accountingAccountService;
        this.ledgerQueryService = ledgerQueryService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse create(@RequestBody CreateAccountRequest request) {
        return accountingAccountService.create(request);
    }

    @GetMapping
    public List<AccountResponse> getAll() {
        return accountingAccountService.getAll();
    }

    @GetMapping("/{accountId}")
    public AccountResponse getById(@PathVariable Long accountId) {
        return accountingAccountService.getById(accountId);
    }

    @GetMapping("/{accountId}/balance")
    public AccountBalanceResponse getBalance(@PathVariable Long accountId) {
        return ledgerQueryService.getBalance(accountId);
    }

    @GetMapping("/{accountId}/ledger")
    public List<LedgerLineResponse> getLedger(@PathVariable Long accountId) {
        return ledgerQueryService.getLedger(accountId);
    }
}
