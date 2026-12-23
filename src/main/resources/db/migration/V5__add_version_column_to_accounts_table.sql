-- Sprint 7: JPA @Version sütunu ekleniyor
-- PostgreSQL uyumlu optimize edilmiş migration
-- V4 sonrası mevcut tabloya version sütunu ekleniyor

-- Mevcut kayıtlar için version değerini 1 olarak ayarla
-- Yeni eklenen kayıtlarda Hibernate version otomatik artırımı yapacaktır
ALTER TABLE accounts ADD COLUMN version INTEGER NOT NULL DEFAULT 1;

-- Version sütununa güncelleme olduğunda artmasını sağlayan index (opsiyel, PostgreSQL optimize eder)
-- Hibernate zaten bu sütunu okur/günceller, ekstra index gereksiz olabilir
-- Ancak concurrent update'leri tespit etmek için DB boyutu küçük olduğu sürece yeterli
COMMENT ON COLUMN accounts.version IS 'JPA optimistic locking version counter - Hibernate managed';