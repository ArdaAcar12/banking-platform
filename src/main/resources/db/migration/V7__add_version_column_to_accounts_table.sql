-- Sprint 7: JPA @Version sütunu (güvenli, mevcut veritabanı için)
-- Bu migration, veritabaninda V5 slotu baska bir migration (failed_login_tracking)
-- ile dolu oldugu icin, version sutununu V7 olarak ekler.
-- IF NOT EXISTS kullandigi surece mevcut veritabaninda tekrar calistirilabilir.

-- Mevcut kayitlar icin version degerini 1 olarak ayarla
-- Yeni eklenen kayitlarda Hibernate version otomatik artirmasi yapacaktir
ALTER TABLE accounts ADD COLUMN IF NOT EXISTS version INTEGER NOT NULL DEFAULT 1;

-- Version sutununa aciklama ekle
COMMENT ON COLUMN accounts.version IS 'JPA optimistic locking version counter - Hibernate managed';
