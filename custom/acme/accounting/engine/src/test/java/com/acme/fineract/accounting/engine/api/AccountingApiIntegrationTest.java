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

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.acme.fineract.accounting.engine.AcmeAccountingEngineTestApplication;
import com.acme.fineract.accounting.engine.domain.AcmeAccountingAccountRepository;
import com.acme.fineract.accounting.engine.domain.AcmeAccountingJournalEntryRepository;
import com.acme.fineract.accounting.engine.domain.AcmeAccountingJournalLineRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer.OrderAnnotation;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = AcmeAccountingEngineTestApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(OrderAnnotation.class)
class AccountingApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AcmeAccountingJournalLineRepository journalLineRepository;

    @Autowired
    private AcmeAccountingJournalEntryRepository journalEntryRepository;

    @Autowired
    private AcmeAccountingAccountRepository accountRepository;

    @BeforeEach
    void cleanDatabase() {
        journalLineRepository.deleteAll();
        journalEntryRepository.deleteAll();
        accountRepository.deleteAll();
    }

    @Test
    @Order(1)
    // 顺序1：验证账户创建成功，并且可以按账户ID查询详情。
    void shouldCreateAccountAndReturnItById() throws Exception {
        mockMvc.perform(post("/acme/accounting/accounts").contentType(MediaType.APPLICATION_JSON).content("""
                {
                  "accountCode": "BANK-001",
                  "accountName": "银行存款",
                  "accountType": "ASSET",
                  "currencyCode": "CNY",
                  "allowManualEntries": true,
                  "disabled": false
                }
                """)).andExpect(status().isCreated()).andExpect(jsonPath("$.accountCode", is("BANK-001")))
                .andExpect(jsonPath("$.accountType", is("ASSET")));

        Long accountId = accountRepository.findByAccountCode("BANK-001").orElseThrow().getId();

        mockMvc.perform(get("/acme/accounting/accounts/{accountId}", accountId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(accountId.intValue()))).andExpect(jsonPath("$.accountName", is("银行存款")));
    }

    @Test
    @Order(2)
    // 顺序2：验证创建平衡凭证成功，并且余额、流水、凭证详情查询结果正确。
    void shouldCreateBalancedJournalEntryAndReturnBalanceLedgerAndEntryDetail() throws Exception {
        Long bankAccountId = createAccount("BANK-001", "银行存款", "ASSET");
        Long loanAccountId = createAccount("LOAN-REC-001", "应收贷款", "ASSET");

        mockMvc.perform(post("/acme/accounting/journal-entries").contentType(MediaType.APPLICATION_JSON).content("""
                {
                  "entryNo": "JE-0001",
                  "bookingDate": "2026-06-02",
                  "referenceType": "MANUAL",
                  "referenceId": 1,
                  "description": "测试手工凭证",
                  "status": "POSTED",
                  "createdBy": "admin",
                  "lines": [
                    {
                      "accountId": %d,
                      "lineNo": 1,
                      "debitAmount": 1000,
                      "creditAmount": 0,
                      "description": "借方"
                    },
                    {
                      "accountId": %d,
                      "lineNo": 2,
                      "debitAmount": 0,
                      "creditAmount": 1000,
                      "description": "贷方"
                    }
                  ]
                }
                """.formatted(bankAccountId, loanAccountId))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.entryNo", is("JE-0001"))).andExpect(jsonPath("$.lines", hasSize(2)))
                .andExpect(jsonPath("$.lines[0].accountCode", is("BANK-001")))
                .andExpect(jsonPath("$.lines[1].accountCode", is("LOAN-REC-001")));

        Long entryId = journalEntryRepository.findAll().get(0).getId();

        mockMvc.perform(get("/acme/accounting/journal-entries/{entryId}", entryId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(entryId.intValue()))).andExpect(jsonPath("$.lines", hasSize(2)))
                .andExpect(jsonPath("$.referenceType", is("MANUAL")));

        mockMvc.perform(get("/acme/accounting/accounts/{accountId}/balance", bankAccountId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.accountCode", is("BANK-001"))).andExpect(jsonPath("$.debitTotal", is(1000.0)))
                .andExpect(jsonPath("$.creditTotal", is(0.0))).andExpect(jsonPath("$.balance", is(1000.0)));

        mockMvc.perform(get("/acme/accounting/accounts/{accountId}/ledger", bankAccountId)).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].entryNo", is("JE-0001")))
                .andExpect(jsonPath("$[0].debitAmount", is(1000.0))).andExpect(jsonPath("$[0].creditAmount", is(0.0)));
    }

    @Test
    @Order(3)
    // 顺序3：验证借贷不平衡的凭证不能入账，接口应返回400。
    void shouldRejectUnbalancedJournalEntry() throws Exception {
        Long bankAccountId = createAccount("BANK-001", "银行存款", "ASSET");
        Long loanAccountId = createAccount("LOAN-REC-001", "应收贷款", "ASSET");

        mockMvc.perform(post("/acme/accounting/journal-entries").contentType(MediaType.APPLICATION_JSON).content("""
                {
                  "entryNo": "JE-0002",
                  "bookingDate": "2026-06-02",
                  "referenceType": "MANUAL",
                  "lines": [
                    {
                      "accountId": %d,
                      "lineNo": 1,
                      "debitAmount": 1000,
                      "creditAmount": 0
                    },
                    {
                      "accountId": %d,
                      "lineNo": 2,
                      "debitAmount": 0,
                      "creditAmount": 900
                    }
                  ]
                }
                """.formatted(bankAccountId, loanAccountId))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Journal entry is not balanced")));
    }

    @Test
    @Order(4)
    // 顺序4：验证使用已禁用账户入账时会被拒绝，接口应返回400。
    void shouldRejectPostingToDisabledAccount() throws Exception {
        Long activeAccountId = createAccount("BANK-001", "银行存款", "ASSET");

        mockMvc.perform(post("/acme/accounting/accounts").contentType(MediaType.APPLICATION_JSON).content("""
                {
                  "accountCode": "DISABLED-001",
                  "accountName": "已禁用账户",
                  "accountType": "ASSET",
                  "currencyCode": "CNY",
                  "allowManualEntries": true,
                  "disabled": true
                }
                """)).andExpect(status().isCreated());

        Long disabledAccountId = accountRepository.findByAccountCode("DISABLED-001").orElseThrow().getId();

        mockMvc.perform(post("/acme/accounting/journal-entries").contentType(MediaType.APPLICATION_JSON).content("""
                {
                  "entryNo": "JE-0003",
                  "bookingDate": "2026-06-02",
                  "referenceType": "MANUAL",
                  "lines": [
                    {
                      "accountId": %d,
                      "lineNo": 1,
                      "debitAmount": 1000,
                      "creditAmount": 0
                    },
                    {
                      "accountId": %d,
                      "lineNo": 2,
                      "debitAmount": 0,
                      "creditAmount": 1000
                    }
                  ]
                }
                """.formatted(activeAccountId, disabledAccountId))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Account is disabled: DISABLED-001")));
    }

    private Long createAccount(String accountCode, String accountName, String accountType) throws Exception {
        mockMvc.perform(post("/acme/accounting/accounts").contentType(MediaType.APPLICATION_JSON).content("""
                {
                  "accountCode": "%s",
                  "accountName": "%s",
                  "accountType": "%s",
                  "currencyCode": "CNY",
                  "allowManualEntries": true,
                  "disabled": false
                }
                """.formatted(accountCode, accountName, accountType))).andExpect(status().isCreated());
        return accountRepository.findByAccountCode(accountCode).orElseThrow().getId();
    }
}
