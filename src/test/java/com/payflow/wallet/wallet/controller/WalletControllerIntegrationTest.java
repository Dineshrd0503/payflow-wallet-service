package com.payflow.wallet.wallet.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;
import com.payflow.wallet.TestcontainersConfiguration;
import com.payflow.wallet.auth.repository.UserRepository;
import com.payflow.wallet.wallet.repository.LedgerEntryRepository;
import com.payflow.wallet.wallet.repository.WalletRepository;
import com.payflow.wallet.wallet.service.WalletService;

/**
 * End-to-end integration tests for WalletController, WalletService, Spring Security JWT
 * authorization, and PostgreSQL persistence via Testcontainers.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class WalletControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WalletService walletService;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanUp() {
        ledgerEntryRepository.deleteAll();
        jdbcTemplate.execute("DELETE FROM transactions");
        walletRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void walletEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/wallets/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/v1/wallets/me/ledger"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("UNAUTHORIZED"));
    }

    @Test
    void returnsAuthenticatedUsersWalletAndPaginatedLedgerHistory() throws Exception {
        MvcResult registerResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "bob@payflow.test",
                                  "fullName": "Bob",
                                  "password": "StrongPassword123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        String accessToken = JsonPath.read(registerResult.getResponse().getContentAsString(), "$.accessToken");
        String userId = JsonPath.read(registerResult.getResponse().getContentAsString(), "$.user.uuid");
        UUID walletId = walletRepository.findByUserId(UUID.fromString(userId)).orElseThrow().getId();

        // Initially zero balance and empty ledger
        mockMvc.perform(get("/api/v1/wallets/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userId))
                .andExpect(jsonPath("$.currency").value("INR"))
                .andExpect(jsonPath("$.balance").value(0))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        mockMvc.perform(get("/api/v1/wallets/me/ledger")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.totalItems").value(0))
                .andExpect(jsonPath("$.last").value(true));

        // Seed two transactions so ledger_entries FK constraint is satisfied
        UUID creditTxId = insertTransaction("TOPUP", 1500L, null, walletId);
        walletService.credit(walletId, creditTxId, 1500L);

        UUID debitTxId = insertTransaction("P2P_TRANSFER", 400L, walletId, null);
        walletService.debit(walletId, debitTxId, 400L);

        // Balance reflects credit (1500) - debit (400) = 1100
        mockMvc.perform(get("/api/v1/wallets/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1100));

        // Page 0, size 1 returns newest entry (DEBIT 400 -> balanceAfter 1100)
        mockMvc.perform(get("/api/v1/wallets/me/ledger?page=0&size=1")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].transactionId").value(debitTxId.toString()))
                .andExpect(jsonPath("$.items[0].entryType").value("DEBIT"))
                .andExpect(jsonPath("$.items[0].amount").value(400))
                .andExpect(jsonPath("$.items[0].balanceAfter").value(1100))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.last").value(false));

        // Negative page / zero size are clamped safely to page=0, size=1
        mockMvc.perform(get("/api/v1/wallets/me/ledger?page=-5&size=0")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.items.length()").value(1));
    }

    private UUID insertTransaction(String type, long amount, UUID sourceWalletId, UUID targetWalletId) {
        UUID txId = UUID.randomUUID();
        jdbcTemplate.update("""
                INSERT INTO transactions (id, idempotency_key, type, status, amount, currency, source_wallet_id, target_wallet_id)
                VALUES (?, ?, ?, 'COMPLETED', ?, 'INR', ?, ?)
                """, txId, "test-" + txId, type, amount, sourceWalletId, targetWalletId);
        return txId;
    }
}
