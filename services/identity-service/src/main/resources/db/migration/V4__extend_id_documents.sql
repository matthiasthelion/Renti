-- Mở rộng giấy tờ tùy thân: CCCD, GPLX Việt Nam (PET, bìa giấy), hộ chiếu Việt Nam, GPLX quốc tế, hộ chiếu nước ngoài
ALTER TABLE users RENAME COLUMN id_card_number TO id_document_number;
ALTER TABLE users ALTER COLUMN id_document_number TYPE VARCHAR(20);
ALTER TABLE users ADD COLUMN id_document_type VARCHAR(40);
ALTER TABLE users ADD COLUMN id_document_country VARCHAR(2);

-- Dữ liệu cũ chỉ có thể là CCCD
UPDATE users
SET id_document_type = 'VN_CITIZEN_ID', id_document_country = 'VN'
WHERE id_document_number IS NOT NULL;

ALTER TABLE users ADD CONSTRAINT chk_users_id_document_type CHECK (id_document_type IN (
    'VN_CITIZEN_ID', 'VN_DRIVING_LICENSE_PET', 'VN_DRIVING_LICENSE_PAPER',
    'VN_PASSPORT', 'INTERNATIONAL_DRIVING_PERMIT', 'FOREIGN_PASSPORT'));
ALTER TABLE users ADD CONSTRAINT chk_users_id_document_country CHECK (id_document_country ~ '^[A-Z]{2}$');

-- Hoặc khai đủ cả ba trường, hoặc để trống cả ba
ALTER TABLE users ADD CONSTRAINT chk_users_id_document_complete CHECK (
    (id_document_type IS NULL AND id_document_number IS NULL AND id_document_country IS NULL)
    OR (id_document_type IS NOT NULL AND id_document_number IS NOT NULL AND id_document_country IS NOT NULL));

-- Một giấy tờ chỉ gắn với một tài khoản
CREATE UNIQUE INDEX uq_users_id_document
    ON users (id_document_type, id_document_country, id_document_number)
    WHERE id_document_number IS NOT NULL;