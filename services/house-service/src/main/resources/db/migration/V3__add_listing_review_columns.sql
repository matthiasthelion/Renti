-- FL-03, FA-01: thời điểm gửi duyệt, ai duyệt và lúc nào
ALTER TABLE rooms
    ADD COLUMN submitted_at TIMESTAMPTZ,   -- lúc chủ trọ gửi duyệt gần nhất; hàng chờ duyệt xếp theo cột này
    ADD COLUMN reviewed_at  TIMESTAMPTZ,   -- lúc Admin duyệt/từ chối gần nhất
    ADD COLUMN reviewed_by  BIGINT;        -- id Admin (bên identity-service, khác DB nên không có khóa ngoại)

-- Tin đang chờ duyệt phải có thời điểm gửi; tin đã duyệt hoặc bị từ chối phải có người duyệt
ALTER TABLE rooms ADD CONSTRAINT chk_rooms_pending_submitted
    CHECK (listing_status <> 'PENDING' OR submitted_at IS NOT NULL);
ALTER TABLE rooms ADD CONSTRAINT chk_rooms_reviewed
    CHECK (listing_status NOT IN ('APPROVED', 'REJECTED') OR (reviewed_at IS NOT NULL AND reviewed_by IS NOT NULL));

-- Hàng chờ duyệt của Admin: tin PENDING, gửi sớm nhất lên trước
CREATE INDEX idx_rooms_review_queue ON rooms (listing_status, submitted_at) WHERE deleted_at IS NULL;