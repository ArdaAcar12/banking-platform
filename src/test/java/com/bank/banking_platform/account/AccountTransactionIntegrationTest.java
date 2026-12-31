package com.bank.banking_platform.account;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bank.banking_platform.account.dto.AccountRequest;
import com.bank.banking_platform.account.dto.DepositRequest;
import com.bank.banking_platform.account.dto.TransferRequest;
import com.bank.banking_platform.account.dto.WithdrawalRequest;
import com.bank.banking_platform.auth.dto.AuthResponse;
import com.bank.banking_platform.auth.dto.LoginRequest;
import com.bank.banking_platform.auth.dto.RegisterRequest;
import com.bank.banking_platform.auth.repository.UserRepository;
import com.bank.banking_platform.account.entity.AccountType;
import com.bank.banking_platform.account.repository.AccountRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@SpringBootTest
class AccountTransactionIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AccountRepository accountRepository;

    private MockMvc mockMvc;

    private String adminToken;
    private String customerToken;
    private UUID adminAccountId;
    private UUID customerAccountId;

    @BeforeEach
    void setUp() throws Exception {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();

        userRepository.deleteAll();
        accountRepository.deleteAll();

        // Register ADMIN
        mockMvc.perform(post("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(asJson(RegisterRequest.builder()
                .email("admin@example.com")
                .username("adminuser")
                .password("Admin12345!")
                .firstName("Admin")
                .lastName("User")
                .build())))
            .andExpect(status().isCreated());

        // Register CUSTOMER
        mockMvc.perform(post("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(asJson(RegisterRequest.builder()
                .email("customer@example.com")
                .username("customeruser")
                .password("Customer12345!")
                .firstName("Customer")
                .lastName("User")
                .build())))
            .andExpect(status().isCreated());

        // Login as ADMIN
        var adminLogin = mockMvc.perform(post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content(asJson(LoginRequest.builder()
                .identifier("admin@example.com").password("Admin12345!").build())))
            .andExpect(status().isOk());
        AuthResponse adminAuth = objectMapper.readValue(
            adminLogin.andReturn().getResponse().getContentAsString(), AuthResponse.class);
        adminToken = adminAuth.getAccessToken();

        // Login as CUSTOMER
        var customerLogin = mockMvc.perform(post("/api/v1/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content(asJson(LoginRequest.builder()
                .identifier("customer@example.com").password("Customer12345!").build())))
            .andExpect(status().isOk());
        AuthResponse customerAuth = objectMapper.readValue(
            customerLogin.andReturn().getResponse().getContentAsString(), AuthResponse.class);
        customerToken = customerAuth.getAccessToken();

        // Create accounts
        var adminAccount = mockMvc.perform(post("/api/v1/accounts")
            .contentType(MediaType.APPLICATION_JSON)
            .content(asJson(AccountRequest.builder()
                .accountType(AccountType.CURRENT).currency("TRY").build()))
            .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isCreated());
        adminAccountId = UUID.fromString(
            objectMapper.readTree(adminAccount.andReturn().getResponse().getContentAsString())
                .get("id").asText());

        var customerAccount = mockMvc.perform(post("/api/v1/accounts")
            .contentType(MediaType.APPLICATION_JSON)
            .content(asJson(AccountRequest.builder()
                .accountType(AccountType.SAVINGS).currency("TRY").build()))
            .header("Authorization", "Bearer " + customerToken))
            .andExpect(status().isCreated());
        customerAccountId = UUID.fromString(
            objectMapper.readTree(customerAccount.andReturn().getResponse().getContentAsString())
                .get("id").asText());
    }

    private String asJson(Object object) throws Exception {
        return objectMapper.writeValueAsString(object);
    }

    @Test
    void adminCanDeposit() throws Exception {
        DepositRequest request = DepositRequest.builder()
            .amount(new BigDecimal("100.00"))
            .description("Test deposit")
            .build();

        mockMvc.perform(post("/api/v1/accounts/{accountId}/deposit", adminAccountId)
            .contentType(MediaType.APPLICATION_JSON)
            .content(asJson(request))
            .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.amount").value(100.00))
            .andExpect(jsonPath("$.newBalance").value(100.00));
    }

    @Test
    void customerCannotDeposit() throws Exception {
        DepositRequest request = DepositRequest.builder()
            .amount(new BigDecimal("100.00"))
            .description("Test deposit")
            .build();

        mockMvc.perform(post("/api/v1/accounts/{accountId}/deposit", customerAccountId)
            .contentType(MediaType.APPLICATION_JSON)
            .content(asJson(request))
            .header("Authorization", "Bearer " + customerToken))
            .andExpect(status().isForbidden());
    }

    @Test
    void customerCanWithdraw() throws Exception {
        // First deposit to customer account as admin
        mockMvc.perform(post("/api/v1/accounts/{accountId}/deposit", customerAccountId)
            .contentType(MediaType.APPLICATION_JSON)
            .content(asJson(DepositRequest.builder()
                .amount(new BigDecimal("200.00")).description("Initial deposit").build()))
            .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isCreated());

        // Then withdraw as customer
        WithdrawalRequest request = WithdrawalRequest.builder()
            .amount(new BigDecimal("50.00"))
            .description("Test withdrawal")
            .build();

        mockMvc.perform(post("/api/v1/accounts/{accountId}/withdraw", customerAccountId)
            .contentType(MediaType.APPLICATION_JSON)
            .content(asJson(request))
            .header("Authorization", "Bearer " + customerToken))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.amount").value(50.00))
            .andExpect(jsonPath("$.newBalance").value(150.00));
    }

    @Test
    void customerCannotWithdrawMoreThanBalance() throws Exception {
        WithdrawalRequest request = WithdrawalRequest.builder()
            .amount(new BigDecimal("1000.00"))
            .description("Excessive withdrawal")
            .build();

        mockMvc.perform(post("/api/v1/accounts/{accountId}/withdraw", customerAccountId)
            .contentType(MediaType.APPLICATION_JSON)
            .content(asJson(request))
            .header("Authorization", "Bearer " + customerToken))
            .andExpect(status().isBadRequest());
    }

    @Test
    void idempotencyKeyPreventsDuplicateDeposit() throws Exception {
        String idempotencyKey = "test-idempotency-key-123";

        // First request
        mockMvc.perform(post("/api/v1/accounts/{accountId}/deposit", adminAccountId)
            .contentType(MediaType.APPLICATION_JSON)
            .content(asJson(DepositRequest.builder()
                .amount(new BigDecimal("100.00")).description("Idempotency test").build()))
            .header("Authorization", "Bearer " + adminToken)
            .header("Idempotency-Key", idempotencyKey))
            .andExpect(status().isCreated());

        // Second request with same key should return 409
        mockMvc.perform(post("/api/v1/accounts/{accountId}/deposit", adminAccountId)
            .contentType(MediaType.APPLICATION_JSON)
            .content(asJson(DepositRequest.builder()
                .amount(new BigDecimal("100.00")).description("Idempotency test").build()))
            .header("Authorization", "Bearer " + adminToken)
            .header("Idempotency-Key", idempotencyKey))
            .andExpect(status().isConflict());
    }

    @Test
    void customerCanTransferToAnotherAccount() throws Exception {
        // Deposit to customer account first
        mockMvc.perform(post("/api/v1/accounts/{accountId}/deposit", customerAccountId)
            .contentType(MediaType.APPLICATION_JSON)
            .content(asJson(DepositRequest.builder()
                .amount(new BigDecimal("300.00")).description("Initial deposit").build()))
            .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isCreated());

        // Transfer from customer to admin account
        TransferRequest request = TransferRequest.builder()
            .fromAccountId(customerAccountId)
            .toAccountId(adminAccountId)
            .amount(new BigDecimal("100.00"))
            .description("Test transfer")
            .build();

        mockMvc.perform(post("/api/v1/transactions/transfer")
            .contentType(MediaType.APPLICATION_JSON)
            .content(asJson(request))
            .header("Authorization", "Bearer " + customerToken))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.amount").value(100.00))
            .andExpect(jsonPath("$.fromAccountId").value(customerAccountId.toString()))
            .andExpect(jsonPath("$.toAccountId").value(adminAccountId.toString()));
    }

    @Test
    void transferWithSameAccountFails() throws Exception {
        TransferRequest request = TransferRequest.builder()
            .fromAccountId(customerAccountId)
            .toAccountId(customerAccountId)
            .amount(new BigDecimal("50.00"))
            .description("Same account transfer")
            .build();

        mockMvc.perform(post("/api/v1/transactions/transfer")
            .contentType(MediaType.APPLICATION_JSON)
            .content(asJson(request))
            .header("Authorization", "Bearer " + customerToken))
            .andExpect(status().isBadRequest());
    }

    @Test
    void transferWithInsufficientBalanceFails() throws Exception {
        TransferRequest request = TransferRequest.builder()
            .fromAccountId(customerAccountId)
            .toAccountId(adminAccountId)
            .amount(new BigDecimal("5000.00"))
            .description("Insufficient balance transfer")
            .build();

        mockMvc.perform(post("/api/v1/transactions/transfer")
            .contentType(MediaType.APPLICATION_JSON)
            .content(asJson(request))
            .header("Authorization", "Bearer " + customerToken))
            .andExpect(status().isBadRequest());
    }
}
