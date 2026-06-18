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

import com.acme.fineract.accounting.engine.data.request.CreateJournalEntryLineRequest;
import com.acme.fineract.accounting.engine.data.request.CreateJournalEntryRequest;
import com.acme.fineract.accounting.engine.data.response.JournalEntryResponse;
import com.acme.fineract.accounting.engine.domain.AcmeAccountingAccount;
import com.acme.fineract.accounting.engine.domain.AcmeAccountingJournalEntry;
import com.acme.fineract.accounting.engine.domain.AcmeAccountingJournalEntryRepository;
import com.acme.fineract.accounting.engine.domain.AcmeAccountingJournalLine;
import com.acme.fineract.accounting.engine.domain.JournalEntryStatus;
import com.acme.fineract.accounting.engine.exception.ResourceNotFoundException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class JournalEntryService {

    private final AcmeAccountingJournalEntryRepository journalEntryRepository;
    private final AccountingAccountService accountingAccountService;
    private final AccountingMapper accountingMapper;

    public JournalEntryService(AcmeAccountingJournalEntryRepository journalEntryRepository, AccountingAccountService accountingAccountService,
            AccountingMapper accountingMapper) {
        this.journalEntryRepository = journalEntryRepository;
        this.accountingAccountService = accountingAccountService;
        this.accountingMapper = accountingMapper;
    }

    public JournalEntryResponse create(CreateJournalEntryRequest request) {
        validateRequest(request);
        if (journalEntryRepository.existsByEntryNo(request.entryNo())) {
            throw new IllegalArgumentException("Entry number already exists: " + request.entryNo());
        }

        LocalDateTime now = LocalDateTime.now();
        AcmeAccountingJournalEntry entry = new AcmeAccountingJournalEntry(request.entryNo().trim(), request.bookingDate(),
                request.referenceType().trim(), request.referenceId(), request.description(), defaultStatus(request.status()),
                trimToNull(request.createdBy()), now);

        for (CreateJournalEntryLineRequest lineRequest : request.lines()) {
            AcmeAccountingAccount account = accountingAccountService.getAccount(lineRequest.accountId());
            if (account.isDisabled()) {
                throw new IllegalArgumentException("Account is disabled: " + account.getAccountCode());
            }
            if (!account.isAllowManualEntries()) {
                throw new IllegalArgumentException("Account does not allow manual entries: " + account.getAccountCode());
            }
            entry.addLine(new AcmeAccountingJournalLine(account, lineRequest.lineNo(), normalizedAmount(lineRequest.debitAmount()),
                    normalizedAmount(lineRequest.creditAmount()), lineRequest.description(), now));
        }

        return accountingMapper.mapJournalEntry(journalEntryRepository.save(entry));
    }

    @Transactional(readOnly = true)
    public JournalEntryResponse getById(Long entryId) {
        return accountingMapper.mapJournalEntry(journalEntryRepository.findWithLinesById(entryId)
                .orElseThrow(() -> new ResourceNotFoundException("Journal entry not found: " + entryId)));
    }

    @Transactional(readOnly = true)
    public List<JournalEntryResponse> getAll() {
        return journalEntryRepository.findAllByOrderByBookingDateDescIdDesc().stream().map(accountingMapper::mapJournalEntry).toList();
    }

    private void validateRequest(CreateJournalEntryRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request is required");
        }
        if (isBlank(request.entryNo())) {
            throw new IllegalArgumentException("Entry number is required");
        }
        if (request.bookingDate() == null) {
            throw new IllegalArgumentException("Booking date is required");
        }
        if (isBlank(request.referenceType())) {
            throw new IllegalArgumentException("Reference type is required");
        }
        if (request.lines() == null || request.lines().size() < 2) {
            throw new IllegalArgumentException("At least two journal lines are required");
        }

        BigDecimal debitTotal = BigDecimal.ZERO;
        BigDecimal creditTotal = BigDecimal.ZERO;
        Set<Integer> lineNumbers = new HashSet<>();

        for (CreateJournalEntryLineRequest line : request.lines()) {
            if (line.accountId() == null) {
                throw new IllegalArgumentException("Account ID is required for every journal line");
            }
            if (line.lineNo() == null || line.lineNo() <= 0) {
                throw new IllegalArgumentException("Line number must be greater than zero");
            }
            if (!lineNumbers.add(line.lineNo())) {
                throw new IllegalArgumentException("Duplicate line number: " + line.lineNo());
            }

            BigDecimal debit = normalizedAmount(line.debitAmount());
            BigDecimal credit = normalizedAmount(line.creditAmount());
            boolean hasDebit = debit.compareTo(BigDecimal.ZERO) > 0;
            boolean hasCredit = credit.compareTo(BigDecimal.ZERO) > 0;
            if (hasDebit == hasCredit) {
                throw new IllegalArgumentException("Each journal line must contain either debit or credit amount");
            }
            debitTotal = debitTotal.add(debit);
            creditTotal = creditTotal.add(credit);
        }

        if (debitTotal.compareTo(creditTotal) != 0) {
            throw new IllegalArgumentException("Journal entry is not balanced");
        }
    }

    private BigDecimal normalizedAmount(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO : amount.stripTrailingZeros();
    }

    private JournalEntryStatus defaultStatus(JournalEntryStatus status) {
        return status == null ? JournalEntryStatus.POSTED : status;
    }

    private String trimToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
