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

import com.acme.fineract.accounting.engine.data.request.CreateJournalEntryRequest;
import com.acme.fineract.accounting.engine.data.response.JournalEntryResponse;
import com.acme.fineract.accounting.engine.service.JournalEntryService;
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
@RequestMapping("/acme/accounting/journal-entries")
public class AccountingJournalEntryController {

    private final JournalEntryService journalEntryService;

    public AccountingJournalEntryController(JournalEntryService journalEntryService) {
        this.journalEntryService = journalEntryService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JournalEntryResponse create(@RequestBody CreateJournalEntryRequest request) {
        return journalEntryService.create(request);
    }

    @GetMapping
    public List<JournalEntryResponse> getAll() {
        return journalEntryService.getAll();
    }

    @GetMapping("/{entryId}")
    public JournalEntryResponse getById(@PathVariable Long entryId) {
        return journalEntryService.getById(entryId);
    }
}
