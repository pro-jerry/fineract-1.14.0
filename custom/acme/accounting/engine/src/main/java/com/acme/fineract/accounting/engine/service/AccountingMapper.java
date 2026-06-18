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

import com.acme.fineract.accounting.engine.data.response.AccountResponse;
import com.acme.fineract.accounting.engine.data.response.JournalEntryLineResponse;
import com.acme.fineract.accounting.engine.data.response.JournalEntryResponse;
import com.acme.fineract.accounting.engine.domain.AcmeAccountingAccount;
import com.acme.fineract.accounting.engine.domain.AcmeAccountingJournalEntry;
import com.acme.fineract.accounting.engine.domain.AcmeAccountingJournalLine;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class AccountingMapper {

    public AccountResponse mapAccount(AcmeAccountingAccount account) {
        return new AccountResponse(account.getId(), account.getAccountCode(), account.getAccountName(), account.getAccountType(),
                account.getCurrencyCode(), account.isAllowManualEntries(), account.isDisabled(), account.getCreatedDate(),
                account.getLastModifiedDate());
    }

    public JournalEntryResponse mapJournalEntry(AcmeAccountingJournalEntry entry) {
        List<JournalEntryLineResponse> lines = entry.getLines().stream().map(this::mapJournalLine).toList();
        return new JournalEntryResponse(entry.getId(), entry.getEntryNo(), entry.getBookingDate(), entry.getReferenceType(),
                entry.getReferenceId(), entry.getDescription(), entry.getStatus(), entry.getCreatedBy(), entry.getCreatedDate(),
                entry.getLastModifiedDate(), lines);
    }

    public JournalEntryLineResponse mapJournalLine(AcmeAccountingJournalLine line) {
        return new JournalEntryLineResponse(line.getId(), line.getAccount().getId(), line.getAccount().getAccountCode(),
                line.getAccount().getAccountName(), line.getLineNo(), line.getDebitAmount(), line.getCreditAmount(), line.getDescription(),
                line.getCreatedDate());
    }
}
