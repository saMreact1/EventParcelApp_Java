package com.samreact.eventparcel.controller;

import com.samreact.eventparcel.dto.bank.BankInfo;
import com.samreact.eventparcel.dto.bank.ResolveAccountRequest;
import com.samreact.eventparcel.dto.bank.ResolveAccountResponse;
import com.samreact.eventparcel.dto.common.ApiResponse;
import com.samreact.eventparcel.service.BankService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/banks")
@RequiredArgsConstructor
@Tag(name = "Banks", description = "Nigerian bank list and account verification")
public class BankController {

    private final BankService bankService;

    @GetMapping
    @Operation(summary = "List all Nigerian banks", description = "Fetch all active Nigerian banks from Paystack")
    public ResponseEntity<ApiResponse<List<BankInfo>>> listBanks() {
        return ResponseEntity.ok(ApiResponse.success(bankService.listBanks()));
    }

    @PostMapping("/resolve")
    @Operation(summary = "Resolve account name", description = "Resolve account name from account number and bank code")
    public ResponseEntity<ApiResponse<ResolveAccountResponse>> resolveAccount(
            @Valid @RequestBody ResolveAccountRequest request) {
        return ResponseEntity.ok(ApiResponse.success(bankService.resolveAccount(request)));
    }
}
