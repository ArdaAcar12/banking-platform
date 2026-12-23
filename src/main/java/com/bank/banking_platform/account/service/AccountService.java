package com.bank.banking_platform.account.service;

import com.bank.banking_platform.account.dto.AccountRequest;
import com.bank.banking_platform.account.dto.AccountResponse;
import com.bank.banking_platform.account.dto.AccountListResponse;
import com.bank.banking_platform.account.dto.DepositRequest;
import com.bank.banking_platform.account.dto.DepositResponse;
import com.bank.banking_platform.account.entity.Account;
import com.bank.banking_platform.account.entity.AccountStatus;
import com.bank.banking_platform.account.entity.AccountType;
import com.bank.banking_platform.account.repository.AccountRepository;
import com.bank.banking_platform.auth.entity.User;
import com.bank.banking_platform.auth.exception.DuplicateResourceException;
import com.bank.banking_platform.auth.exception.ResourceNotFoundException;
import com.bank.banking_platform.auth.repository.UserRepository;
import com.bank.banking_platform.common.response.ApiResponse;
import com.bank.banking_platform.transaction.entity.FinancialTransaction;
import com.bank.banking_platform.transaction.entity.LedgerEntry;
import com.bank.banking_platform.transaction.entity.TransactionType;
import com.bank.banking_platform.transaction.entity.TransactionStatus;
import com.bank.banking_platform.transaction.entity.LedgerDirection;
import com.bank.banking_platform.transaction.repository.FinancialTransactionRepository;
import com.bank.banking_platform.transaction.repository.LedgerEntryRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;

/**
 * Hesap iş mantığını yönetir.
 * <p>
 * Güvenlik kuralları:
 * <ul>
 *   <li>Her işlemde hesap sahibi (userId) SecurityContext üzerinden belirlenir.</li>
 *   <li>Kullanıcı yalnızca kendi hesaplarını görebilir ve yönetebilir.</li>
 *   <li>Hesap numarası ve IBAN backend tarafından üretilir.</li>
 *   <li>Başlangıç bakiyesi sıfırdır.</li>
 *   <li>Kullanıcı request üzerinden bakiye veya sahipID gönderemez.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final FinancialTransactionRepository financialTransactionRepository;
    private final LedgerEntryRepository ledgerEntryRepository;

    /**
     * Kullanıcının tüm hesaplarını döndürür.
     */
    @Transactional(readOnly = true)
    public AccountListResponse listAccounts(UUID userId) {
        List<Account> accounts = accountRepository.findByUserId(userId);
        List<AccountResponse> responses = accounts.stream()
            .map(this::toResponse)
            .toList();
        return AccountListResponse.builder().data(responses).build();
    }

    /**
     * Belirtilen ID'ye sahip hesabı döndürür.
     * Yalnızca hesap sahibi erişebilir.
     */
    @Transactional(readOnly = true)
    public AccountResponse getAccount(UUID userId, UUID accountId) {
        Account account = accountRepository.findByUserIdAndId(userId, accountId)
            .orElseThrow(() -> new ResourceNotFoundException("Hesap bulunamadı."));
        return toResponse(account);
    }

    /**
     * Kullanıcı için yeni hesap açar.
     * <p>
     * Request üzerinden yalnızca accountType ve currency kabul edilir.
     * Bakiye, IBAN, hesap numarası backend tarafından oluşturulur.
     */
    @Transactional
    public AccountResponse openAccount(UUID userId, AccountRequest request) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı."));

        // Aynı tür ve para biriminde aktif hesap varsa tekrar açılmaz.
        Long count = accountRepository.countByUserIdAndAccountTypeAndCurrency(
            userId,
            request.getAccountType(),
            request.getCurrency()
        );
        if (count > 0) {
            throw new DuplicateResourceException(
                "Aynı tür ve para biriminde aktif bir hesap zaten mevcut."
            );
        }

        String accountNumber = generateAccountNumber();
        String iban = generateIban();

        Account account = Account.builder()
            .user(user)
            .accountNumber(accountNumber)
            .iban(iban)
            .accountType(request.getAccountType())
            .currency(request.getCurrency())
            .balance(BigDecimal.ZERO)
            .availableBalance(BigDecimal.ZERO)
            .status(AccountStatus.ACTIVE)
            .build();

        Account saved = accountRepository.save(account);
        return toResponse(saved);
    }

/** {@code ADMIN} kullanıcısı tarafından yapılır.
     * Müşteriye aid hesabın bakiyesine istenen miktar eklenir.
     * Double-entry ledger: CREDIT müşteri hesabına, DEBIT sistem clearing hesabına.
     * Tüm işlemler @Transactional içinde atomik olarak yürütülür.
     * Optimistic locking Account.version kullanılarak sağlanır.
     * Hibernate version yönetimini otomatik yapar, manuel incremento yapilmadi.
     *
     * @param userId          Oturumdan elde edilen ADMIN user ID'si
     * @param accountId       Yatırılacak hedef account ID'si
     * @param amount          Yatırılacak tutar (BigDecimal, > 0 required)
     * @param description     Açıklama (opsiyonel)
     * @return ApiResponse<DepositResponse> yatırım/operasyon detayları
     * @throws ResourceNotFoundException account bulunamazsa
     * @throws IllegalArgumentException miktar sıfırdan küçük veya eşittiyorsa
     */
    @Transactional
    public DepositResponse deposit(
            UUID userId,
            UUID accountId,
            BigDecimal amount,
            String description
    ) {
        // 1. Miktar validasyonu: pozitif, sıfırdan büyük ve maksimum 2 ondalık basamak
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Miktar pozitif sayı olmalıdır.");
        }
        // Ondalık basamak kontrolü: 2'den fazla decimal place reddedilir
        String amountStr = amount.stripTrailingZeros().toPlainString();
        if (amountStr.contains(".")) {
            int decimalPlaces = amountStr.length() - amountStr.indexOf('.') - 1;
            if (decimalPlaces > 2) {
                throw new IllegalArgumentException("Miktar en fazla 2 ondalık basamak içerebilir.");
            }
        }

        // 2. Hesap varlık kontrolü - ADMIN kimliğiyle account_id ile erişim
        // Kullanıcı sahiplenme kontrolü controller'da @PreAuthorize ile yapılır;
        // burada sadece account varlığını kontrol ediyoruz.
        Account account = accountRepository.findById(accountId)
            .orElseThrow(() -> new ResourceNotFoundException("Hesap bulunamadı."));

        // 3. Hesap eligibilite kontrolü: sadece ACTIVE hesaplara yatırım yapılabilir
        // ve account_type CURRENT veya SAVINGS olmalı (SYSTEM hesaplar yatırım yapılamaz)
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new IllegalArgumentException("Pasif hesaba yatırım yapılamaz.");
        }
        if (account.getAccountType() != AccountType.CURRENT && account.getAccountType() != AccountType.SAVINGS) {
            throw new IllegalArgumentException("Sadece CURRENT ve SAVINGS hesaplarına yatırım yapılabilir.");
        }

        // 4. Sistem clearing account'i bul (account_number = CLR000000001, account_type = SYSTEM, user_id IS NULL)
        Account clearingAccount = accountRepository.findByAccountNumber("CLR000000001")
            .filter(a -> a.getAccountType() == AccountType.SYSTEM && a.getUser() == null)
            .orElseThrow(() -> new ResourceNotFoundException("Sistem clearing hesabı bulunamadı."));

        // 5. Sistem account ile hedef account farklı mı kontrol ediliyor
        if (account.getId().equals(clearingAccount.getId())) {
            throw new IllegalArgumentException("Hesap kendisiyle yatırım yapılamaz.");
        }

        // 6. Para birimi uyum kontrolü: clearing account'in CURRENT account ile aynı currency olmalı
        if (!clearingAccount.getCurrency().equals(account.getCurrency())) {
            throw new IllegalArgumentException("Hesap para birimi ile clearing account para birimi eşleşmiyor.");
        }

        // 6. Bakiye artışı (BigDecimal addition - float/double kullanılmadı)
        account.setBalance(account.getBalance().add(amount));
        // availableBalance artışı (yatırım her zaman available balance'e de eklenir)
        account.setAvailableBalance(account.getAvailableBalance().add(amount));
        // Clearing account bakiyesi de yatırım miktarıyla artırılır (double-entry ledger)
        clearingAccount.setBalance(clearingAccount.getBalance().add(amount));

        // 7. FinancialTransaction oluşturma (DEPOSIT tipi, COMPLETED status)
// Benzersiz reference number için UUID kullanıyoruz - collision prevention
        String refNumber = "DEP-" + UUID.randomUUID();
        FinancialTransaction transaction = FinancialTransaction.builder()
            .referenceNumber(refNumber)
            .transactionType(TransactionType.DEPOSIT)
            .status(TransactionStatus.COMPLETED)
            .amount(amount)
            .currency(account.getCurrency())
            .description(description != null ? description : "Hesap yatırması")
            .initiatedBy(userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı.")))
            .build();

        FinancialTransaction savedTransaction = financialTransactionRepository.save(transaction);

        // 8. Double-entry ledger entries oluşturma
        // LedgerEntry 1: CREDIT müşteri hesabına
        LedgerEntry creditEntry = LedgerEntry.builder()
            .transaction(savedTransaction)
            .account(account)
            .direction(LedgerDirection.CREDIT)
            .amount(amount)
            .currency(account.getCurrency())
            .build();

        // LedgerEntry 2: DEBIT sistem clearing account'e
        LedgerEntry debitEntry = LedgerEntry.builder()
            .transaction(savedTransaction)
            .account(clearingAccount)
            .direction(LedgerDirection.DEBIT)
            .amount(amount)
            .currency(account.getCurrency())
            .build();

        // 9. Ledger entries kaydetme
        ledgerEntryRepository.save(creditEntry);
        ledgerEntryRepository.save(debitEntry);

        // 10. Güncellenmiş account kaydetme (version Hibernate otomatik artırır)
        accountRepository.save(account);
        // Clearing account balance değişikliği de persist ediliyor
        accountRepository.save(clearingAccount);

        // 11. Yanıt oluşturma - DepositResponse builder
        DepositResponse response = DepositResponse.builder()
            .transactionId(savedTransaction.getId())
            .accountId(account.getId())
            .amount(amount)
            .newBalance(account.getBalance())
            .status(savedTransaction.getStatus())
            .createdAt(savedTransaction.getCreatedAt())
            .build();

        return response;
    }

    private AccountResponse toResponse(Account account) {
        return AccountResponse.builder()
            .id(account.getId())
            .accountNumber(account.getAccountNumber())
            .iban(account.getIban())
            .accountType(account.getAccountType())
            .currency(account.getCurrency())
            .balance(account.getBalance())
            .availableBalance(account.getAvailableBalance())
            .status(account.getStatus())
            .createdAt(account.getCreatedAt())
            .updatedAt(account.getUpdatedAt())
            .build();
    }

    /**
     * Demo/simülasyon amaçlı hesap numarası üretir.
     * Gerçek bankacılık sisteminde bu, merkezi bir numaralandırma servisi ile yapılır.
     */
    private String generateAccountNumber() {
        return String.format("%010d", (long) (Math.random() * 10_000_000_000L));
    }

    /**
     * Demo/simülasyon amaçlı IBAN üretir.
     * Format: TR + 2 kontrol hanesı + 24 rakam.
     * Bu yalnızca biçimsel geçerlilik sağlar, gerçek bir banka hesabı değildir.
     */
    private String generateIban() {
        StringBuilder sb = new StringBuilder("TR");
        for (int i = 0; i < 24; i++) {
            sb.append((int) (Math.random() * 10));
        }
        return sb.toString();
    }
}
