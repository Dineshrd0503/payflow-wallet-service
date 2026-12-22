package com.payflow.wallet.wallet.controller;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.payflow.wallet.auth.security.UserPrincipal;
import com.payflow.wallet.wallet.dto.LedgerEntryResponse;
import com.payflow.wallet.wallet.dto.PagedResponse;
import com.payflow.wallet.wallet.dto.WalletResponse;
import com.payflow.wallet.wallet.service.WalletService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

/**
 * Authenticated REST endpoints for viewing the current user's wallet balance and ledger history.
 */
@RestController
@RequestMapping("/api/v1/wallets")
@Tag(name="Wallets",description = "Wallet balance and double-entry ledger history")
@RequiredArgsConstructor
@SecurityRequirement(name="bearerAuth")
public class WalletController {
    private static final int MAX_PAGES_SIZE=100;

    private final WalletService walletService;

    /** Returns the currently authenticated user's wallet summary and current balance (in minor units). */
    @Operation(summary = "Get my wallet",description = "Returns the authenticated user's wallet details and balance")
    @GetMapping("/me")
    public ResponseEntity<WalletResponse> myWallet(@AuthenticationPrincipal UserPrincipal userPrincipal){
        return ResponseEntity.ok(walletService.getWalletByUserId(userPrincipal.getId()));
    }

    /** Returns paginated double-entry ledger history (newest first) for the authenticated user's wallet. */
    @Operation(summary="Get my ledger history",description = "Returns paginated DEBIT and CREDIT entries for the authenticated user's wallet.")
    @GetMapping("/me/ledger")
    public ResponseEntity<PagedResponse<LedgerEntryResponse>> myLedger(@AuthenticationPrincipal UserPrincipal userPrincipal,
        @RequestParam(defaultValue = "0") int page,@RequestParam(defaultValue="20") int size
    ){
        int safePage=Math.max(page,0);
        int safeSize=Math.min(Math.max(size,1),MAX_PAGES_SIZE);
        return ResponseEntity.ok(walletService.getLedgerForUser(userPrincipal.getId(),PageRequest.of(safePage,safeSize)));
    }

    
}
