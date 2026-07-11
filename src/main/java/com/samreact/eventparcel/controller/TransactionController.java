package com.samreact.eventparcel.controller;

import com.samreact.eventparcel.domain.entity.User;
import com.samreact.eventparcel.domain.repository.UserRepository;
import com.samreact.eventparcel.dto.common.ApiResponse;
import com.samreact.eventparcel.dto.common.PaginatedResponse;
import com.samreact.eventparcel.dto.transaction.TransactionStatsResponse;
import com.samreact.eventparcel.dto.transaction.TransactionSummaryResponse;
import com.samreact.eventparcel.exception.ResourceNotFoundException;
import com.samreact.eventparcel.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/transactions")
@RequiredArgsConstructor
@Tag(name = "Transactions", description = "Transaction listing and stats")
public class TransactionController {

    private final TransactionService transactionService;
    private final UserRepository userRepository;

    @GetMapping("/stats")
    @Operation(summary = "Get transaction stats", description = "Get overall sales and net sales for the authenticated host")
    public ResponseEntity<ApiResponse<TransactionStatsResponse>> getTransactionStats(Authentication authentication) {
        User user = getUser(authentication);
        TransactionStatsResponse stats = transactionService.getTransactionStats(user.getId());
        return ResponseEntity.ok(ApiResponse.success(stats));
    }

    @GetMapping
    @Operation(summary = "List transactions", description = "Get paginated list of paid transactions for the authenticated host")
    public ResponseEntity<ApiResponse<PaginatedResponse<TransactionSummaryResponse>>> listTransactions(
            Authentication authentication,
            @Parameter(description = "Page number (0-based)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size") @RequestParam(defaultValue = "6") int size,
            @Parameter(description = "Search by order code or guest name") @RequestParam(required = false) String search) {
        User user = getUser(authentication);
        PaginatedResponse<TransactionSummaryResponse> transactions =
                transactionService.listTransactions(user.getId(), page, size, search);
        return ResponseEntity.ok(ApiResponse.success(transactions));
    }

    private User getUser(Authentication authentication) {
        String email = authentication.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }
}
