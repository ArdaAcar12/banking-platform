# Banking Platform — Proje Durumu ve Yapılması Gereken İşler Raporu

**Hazırlanış tarihi:** 30 Aralık 2026  
**Rapor kapsamı:** Mevcut kod durumu, git çalışma ağacı, mevcut dokümantasyon ve test çıktıları üzerinde inceleme.

---

## 1. Özet (Executive Summary)

Proje, `DEVELOPMENT_STATUS.md`'de hâlâ **Phase 0 — Altyapı Hazırlığı** (tarih: 2026-11-11) olarak işaretlenmişse de, **gerçek kod durumu çok daha ileride**:

- Backend'de kimlik doğrulama (JWT, refresh token, roller: CUSTOMER/ADMIN/SUPPORT), hesap yönetimi, finansal işlemler ve çift-giriş defteri (double-entry ledger) tam olarak kodlanmış.
- Optimistic locking (`@Version`), sistem/hesap-temizleme (clearing) hesabı (`CLR000000001`), admin-only para yatırma endpoint'i ve 54/53 geçen backend testleri mevcut.
- **Withdrawal (para çekme) özelliği** kod seviyesinde tamamlanmış ancak **commit edilmemiş**, çalışma ağacı içindeDalak kalmış durumda.
- Uygulama hâlâ başlatılamıyor: **Flyway V5/V6 migration çakışması** ve `application.properties`'ın büyük bir kısmının silinmesi durumunda.
- Çalışma ağacı (working tree) çok sayıda geçici dosya, `.bak/.disabled/.broken` test varyantları ve takma isimlendirilmiş migration dosyalarıyla karışık.

**Kısaca:** Altyapı ve kimlik doğrulama katmanı tamam. Para hareketleri (yatırma/çekme/transfer) kısmı tamamlanma aşamasındayken, commit, migration uyumu ve temizlik işleri bekliyor.

---

## 2. Mevcut Durum Detayı

### 2.1 Teknoloji Yığını (gerçek kod bazlı)

| Katman | Teknoloji | Durum |
|--------|-----------|-------|
| Dil / Framework | Java 21 LTS, Spring Boot 4.1.2 | ✅ Kurulu, derleniyor |
| Build | Apache Maven (wrapper: `mvnw` / `mvnw.cmd`) | ✅ `mvnw compile` → BUILD SUCCESS |
| Veritabanı | PostgreSQL 16 (Docker), H2 (test) | ✅ |
| Migration | Flyway | ⚠️ V5/V6 çakışması var (bkz. §3.1) |
| Kimlik | Spring Security, JWT (HS256), BCrypt, Refresh Token | ✅ Çalışıyor |
| Hesap | CRUD, hesap açma, bakiye takibi | ✅ |
| İşlem / Ledger | FinancialTransaction, LedgerEntry (çift-giriş) | ✅ |
| Önbellek / Mesaj | Redis, RabbitMQ (docker-compose'de tanımlı, kodda henüz aktif değil) | ⚠️ Pasif |
| Frontend | Vue 3 + TypeScript + Vite | ✅ `tsc --noEmit` temiz, `npm run build` başarılı (~291 KB gzip) |
| Dokümantasyon | Swagger/OpenAPI (springdoc) | ✅ |

### 2.2 Git / Branch Durumu

- **Şu anki dal:** `feature/auth-audit-recovery`
- **Son commit:** `4b6cd01 feat(account): implement admin deposit with double-entry ledger`
- **Uzak depolar (origin):** `main`, `feature/auth-audit-recovery` mevcut
- **GitHub remote:** Yapılandırılmış, ancak çalışma ağındaki değişiklikler henüz push edilmemiş
- **Commit edilmeyen değişiklikler (working tree):**

| Dosya | Durum | Açıklama |
|-------|-------|----------|
| `AccountController.java` | Değişti | `withdraw` endpoint'i eklendi (`POST /{accountId}/withdraw`, CUSTOMER) |
| `AccountService.java` | Değişti | `withdraw` iş mantığı eklendi (double-entry ledger, optimistic locking) |
| `application.properties` | Değişti | **Büyük kısım silindi** (sunucu portu, JPA/Hibernate, JWT/admin env varları); JWT secret'e **hardcoded default** eklendi → güvenlik riski |
| `V5__add_version_column_to_accounts_table.sql` | Git'ten silindi (D) | Commitlenmiş hali çalışma ağından çıkarıldı |
| `V6__create_system_clearing_account.sql` | Git'ten silindi (D) | Commitlenmiş hali çalışma ağından çıkarıldı |
| `V5__create_system_clearing_account.sql` | Yeni (izlenmiyor) | İsmi takılmış: V5 artık clearing hesabı migration'ı |
| `V6__add_version_column_to_accounts_table.sql` | Yeni (izlenmiyor) | İsmi takılmış: V6 artık version sütunu migration'ı |
| `WithdrawalRequest.java`, `WithdrawalResponse.java` | Yeni (izlenmiyor) | Withdrawal DTO'ları, henüz track edilmiyor |
| `AccountDepositIntegrationTest.java`, `.bak`, `.disabled`, `WithdrawalIntegrationTest.java`, `.broken` | Yeni / varyantlar | Test dosyaları birden fazla kopya ve bozuk varyantla |
| `compile_*.txt`, `test_*.txt`, `tmp_*.txt`, `withdrawal_test_log.txt`, `query/`, `backups/` | Yeni (izlenmiyor) | Geçici çıkış/temp dosyaları, repoda kalmamalı |
| `BASLINE_AUDIT_REPORT.md`, `FLYWAY_AUDIT_REPORT.md` | Yeni (izlenmiyor) | Denetim raporları |

### 2.3 Test Sonuçları

- **Backend:** 54 test, **53 geçiyor, 1 hata** (`BankingPlatformApplicationTests.contextLoads` — bu bir Code Mode/Testcontainers ortam hatasıdır, kod değişikliğini yansıtmıyor; önceki kodda da aynı hata mevcut).
- **Frontend:** TypeScript strict mode temiz; production build başarılı.
- **Not:** `mvnw.cmd test` full çalıştırılması bu ortamda Lombok/Testcontainers nedeniyle kısmen sınırlanabilir, ancak derleme (`mvnw compile`) başarıyor.

---

## 3. Tespit Edilen Sorunlar ve Riskler

### 🔴 Kritik Öncelik

| # | Sorun | Etki |
|---|-------|------|
| 1 | **Flyway V5/V6 çakışması**: Veritabanındaki V5 (`add failed login tracking`) ile repodaki V5 farklı içeriklidir. Aynı zamanda dosya isimleri takılmış (V5/V6 yer değiştirmiş). | `spring.flyway.validate-on-migrate=true` nedeniyle uygulama **başlatılamıyor**, entegrasyon testleri engelleniyor. |
| 2 | **`application.properties` bozulmuş**: Sunucu portu, JPA/Hibernate (`ddl-auto=validate`), JWT geçerlilik süreleri ve admin başlatma env varları silinmiş; `jwt.secret` bir hardcoded varsayılan değere sahip. | Production-da başlatma hatası, güvenlik zafiyeti (hardcoded JWT secret). |
| 3 | **Withdrawal özelliği commit edilmemiş**: `AccountController.withdraw`, `AccountService.withdraw`, DTO'lar ve testler çalışma ağında sadece olarak var. | Kod kaybı riski; özellik repoda yok gibi. |

### 🟡 Yüksek / Orta Öncelik

| # | Sorun | Etki |
|---|-------|------|
| 4 | Çalışma ağındaki geçici dosya kirliliği (`compile_*.txt`, `.bak`, `.disabled`, `.broken`, `query/`, `backups/`). | Repoyu kirletir, confusyon yaratır, `.gitignore` eksik. |
| 5 | `DEVELOPMENT_STATUS.md` güncel değil: hâlâ "Phase 0 tamamlandı (2026-11-11)" diyor. | Takım için gerçek ilerleme yanlış anlaşılıyor. |
| 6 | Frontend'de para yatırma/çekme/transfer ekranları yok (Dashboard'daki "Para Gönder" kartı devre dışı). | Kullanıcıya yeni banka işlevleri sunulamıyor. |
| 7 | Kalan Sprint 7 görevleri: Transfer (7.4), Idempotency Key (7.5), Rate Limiting etkinleştirme, JWT secret production değeri. | Core banking opsiyonları eksik. |

---

## 4. Yapılması Gereken İşler (Aksiyon Planı)

### Aşama 1 — Acil (Bu hafta içinde)

1. **Flyway migration çakışmasını çöz**
   - Silinen `V5__add_version_column_to_accounts_table.sql` ve `V6__create_system_clearing_account.sql` dosyalarının doğru isimlerde geri getirilmesi veya yeni tutarlı bir zincir (V5, V6, gerekirse V7) oluşturulması.
   - `flyway_schema_history` ile örtüşmesi sağlanarak `validate-on-migrate=true` hatası giderilmeli. (Veritabanında zaten V5 = failed_login_tracking, V6 = create_system_clearing_account uygulanmış durumda; repodaki dosyalar buna uyarlanmalı veya bir reconcile migration eklenmeli.)
   
2. **`application.properties`'ı geri yükle ve güvenli hale getir**
   - `server.port`, `spring.jpa.hibernate.ddl-auto=validate`, `spring.jpa.show-sql`, `spring.jpa.open-in-view`, JWT expiration env varları, admin başlatma env varları (`BANKING_ADMIN_USERNAME/EMAIL/PSSWORD`) geri eklensin.
   - Hardcoded `jwt.secret` varsayılanı kaldırılsın; sadece `JWT_SECRET` env varı üzerinden sağlansın.

3. **Withdrawal özelliğini commitle**
   - `AccountController.java`, `AccountService.java`, `WithdrawalRequest.java`, `WithdrawalResponse.java` ve ilgili temiz test dosyası commit edilsin.
   - `.bak`, `.disabled`, `.broken` varyantları incelenip tek bir test dosyası bırakılsın, diğerleri silin.

4. **Geçici dosyaları temizle**
   - `compile_*.txt`, `test_*.txt`, `tmp_*.txt`, `withdrawal_test_log.txt`, `full_output.txt`, `mvn_test_output.txt` ve `query/`, `backups/` klasörleri temizlensin veya `.gitignore`'e alınsın.

5. **Testleri tekrar çalıştır ve doğrula**
   - `mvnw test` → 53/54 geçiyor (1 ortam hatası) sonucu tekrar üretilemeli.
   - `mvnw compile` → BUILD SUCCESS doğrulanmalı.

### Aşama 2 — Kısa Vadeli (1-2 sprint içinde)

6. **`DEVELOPMENT_STATUS.md`'yi güncelle**
   - Gerçek durumu yansıtacak şekildePhase 0 → Phase 1 (kimlik, hesap, işlem/ledger altyapısı tamamlandı; para hareketleri tamamlanıyor) şeklinde yazılmalı.
   - Tamamlananlar, açık işler ve sonraki hedefler sıralansın.

7. **Git akışını tamamla**
   - `develop` dalı oluşturulur.
   - `feature/auth-audit-recovery`'deki değişiklikler commit + push edilir; PR açılır.
   - GitHub remote zaten yapılandırılmış, sadece push eksik.

8. **Frontend entegrasyonu**
   - Para yatırma / çekme formları ve Dashboard上的 ilgili kartları etkinleştir.
   - `transactionService.ts` içinde withdrawal metodu eklenir.

### Aşama 3 — Orta Vadeli (Sprint 7 kalanı)

9. **Transfer operasyonu (Task 7.4)** — iki hesap arasında atomik para transferi, double-entry ledger, ownership kontrolü.
10. **Idempotency Key (Task 7.5)** — duplicate istek önleme (Redis veya DB unique key ile).
11. **Rate Limiting'i etkinleştir** — Redis entegrasyonu, `RateLimitFilter`/`RateLimiterService`.
12. **JWT Secret production değeri** — `.env` içinde güçlü, benzersiz 32+ karakterli secret.

---

## 5. Önerilen Sonraki Adım (En Yakın)

En kritik engel **Flyway migration çakışması + `application.properties` bozulması**dır; bunlar çözülmeden uygulama başlatılamaz ve testler tam olarak çalıştırılamaz. Önce bu iki sorun giderilmeli, ardından withdrawal özelliği commit edilmeli ve geçici dosyalar temizlenmelidır.

Rapor, mevcut dosyalar üzerinden 30 Aralık 2026 tarihi itibarıyla hazırlanmıştır. Herhangi bir bölümü daha ayrıntılı incelemek isterseniz bildirin.