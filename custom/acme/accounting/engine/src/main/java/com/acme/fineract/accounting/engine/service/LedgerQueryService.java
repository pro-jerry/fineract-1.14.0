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

import com.acme.fineract.accounting.engine.data.response.AccountBalanceResponse;
import com.acme.fineract.accounting.engine.data.response.LedgerLineResponse;
import com.acme.fineract.accounting.engine.domain.AcmeAccountingAccount;
import com.acme.fineract.accounting.engine.domain.AcmeAccountingJournalLine;
import com.acme.fineract.accounting.engine.domain.AcmeAccountingJournalLineRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class LedgerQueryService {

    private final AccountingAccountService accountingAccountService;
    private final AcmeAccountingJournalLineRepository journalLineRepository;

    public LedgerQueryService(AccountingAccountService accountingAccountService,
            AcmeAccountingJournalLineRepository journalLineRepository) {
        this.accountingAccountService = accountingAccountService;
        this.journalLineRepository = journalLineRepository;
    }

    public AccountBalanceResponse getBalance(Long accountId) {
        AcmeAccountingAccount account = accountingAccountService.getAccount(accountId);
        List<AcmeAccountingJournalLine> lines = journalLineRepository.findByAccountIdOrderByCreatedDateAscIdAsc(accountId);

        BigDecimal debitTotal = lines.stream().map(AcmeAccountingJournalLine::getDebitAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal creditTotal = lines.stream().map(AcmeAccountingJournalLine::getCreditAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal balance = account.getAccountType().balance(debitTotal, creditTotal);

        return new AccountBalanceResponse(account.getId(), account.getAccountCode(), debitTotal, creditTotal, balance);
    }

    public List<LedgerLineResponse> getLedger(Long accountId) {
        accountingAccountService.getAccount(accountId);
        return journalLineRepository.findByAccountIdOrderByCreatedDateAscIdAsc(accountId).stream().map(line -> new LedgerLineResponse(
                line.getId(), line.getJournalEntry().getId(), line.getJournalEntry().getEntryNo(), line.getJournalEntry().getBookingDate(),
                line.getLineNo(), line.getDebitAmount(), line.getCreditAmount(), line.getDescription(),
                line.getJournalEntry().getReferenceType(), line.getJournalEntry().getReferenceId(), line.getCreatedDate())).toList();
    }
}
