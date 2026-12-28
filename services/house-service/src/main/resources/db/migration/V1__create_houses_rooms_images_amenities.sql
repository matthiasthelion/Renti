-- Khu trọ, phòng, ảnh phòng, tiện ích (FL-01, FL-02, FA-04)
-- landlord_id là id người dùng bên identity-service: khác database nên không có khóa ngoại

CREATE TABLE boarding_houses (
    id                 BIGINT        PRIMARY KEY,
    landlord_id        BIGINT        NOT NULL,
    name               VARCHAR(150)  NOT NULL,
    address            VARCHAR(255)  NOT NULL,   -- số nhà, tên đường; phường/xã và tỉnh lưu bằng mã bên dưới
    province_code      VARCHAR(2)    NOT NULL,   -- mã tỉnh theo QĐ 19/2025/QĐ-TTg (34 tỉnh, từ 01/7/2025)
    ward_code          VARCHAR(5)    NOT NULL,   -- mã phường/xã/đặc khu, 5 chữ số; cấp quận/huyện ghi chung với xã/phường vd "00082" (Phường Cửa Nam, Q. Hoàn Kiếm, TP Hà Nội), "27316" (Phường An Đông, Quận 5, TP Hồ Chí Minh), "31078" (Đặc khu Phú Quốc, tỉnh An Giang), "24781" (Phường Xuân Hương, TP Đà Lạt, Lâm Đồng)
    latitude           DOUBLE PRECISION NOT NULL,
    longitude          DOUBLE PRECISION NOT NULL,
    electric_price     BIGINT        NOT NULL,   -- đồng/kWh
    water_price        BIGINT        NOT NULL,   -- đồng/m³ hoặc đồng/người/tháng, theo water_pricing
    water_pricing      VARCHAR(10)   NOT NULL DEFAULT 'PER_M3',
    service_fee        BIGINT        NOT NULL DEFAULT 0,   -- đồng/phòng/tháng (rác, wifi, vệ sinh...)
    bank_bin           VARCHAR(6),               -- mã BIN ngân hàng (NAPAS) cho VietQR
    bank_account_no    VARCHAR(19),
    bank_account_name  VARCHAR(100),
    created_at         TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ   NOT NULL DEFAULT now(),
    deleted_at         TIMESTAMPTZ,              -- xóa mềm: hợp đồng, hóa đơn cũ vẫn tham chiếu được

    CONSTRAINT chk_bh_province_code CHECK (province_code ~ '^\d{2}$'),
    CONSTRAINT chk_bh_ward_code     CHECK (ward_code ~ '^\d{5}$'),
    CONSTRAINT chk_bh_latitude      CHECK (latitude BETWEEN -90 AND 90),
    CONSTRAINT chk_bh_longitude     CHECK (longitude BETWEEN -180 AND 180),
    CONSTRAINT chk_bh_prices        CHECK (electric_price >= 0 AND water_price >= 0 AND service_fee >= 0),
    CONSTRAINT chk_bh_water_pricing CHECK (water_pricing IN ('PER_M3', 'PER_PERSON')),
    CONSTRAINT chk_bh_bank_bin      CHECK (bank_bin ~ '^\d{6}$'),
    CONSTRAINT chk_bh_bank_account_no CHECK (bank_account_no ~ '^[0-9A-Za-z]{4,19}$'),
    -- Khai đủ cả ba thông tin ngân hàng hoặc để trống cả ba (VietQR cần đủ cả ba)
    CONSTRAINT chk_bh_bank_complete CHECK (
        (bank_bin IS NULL AND bank_account_no IS NULL AND bank_account_name IS NULL)
        OR (bank_bin IS NOT NULL AND bank_account_no IS NOT NULL AND bank_account_name IS NOT NULL))
);

CREATE INDEX idx_bh_landlord ON boarding_houses (landlord_id) WHERE deleted_at IS NULL;
-- Tìm theo bán kính: lọc bounding box trên (latitude, longitude) trước khi tính Haversine (tài liệu mục 6.3)
CREATE INDEX idx_bh_lat_lng  ON boarding_houses (latitude, longitude) WHERE deleted_at IS NULL;
CREATE INDEX idx_bh_location ON boarding_houses (province_code, ward_code) WHERE deleted_at IS NULL;


CREATE TABLE rooms (
    id                 BIGINT        PRIMARY KEY,
    boarding_house_id  BIGINT        NOT NULL REFERENCES boarding_houses (id),
    room_number        VARCHAR(20)   NOT NULL,   -- số phòng trong khu trọ: "101", "A2"
    title              VARCHAR(150)  NOT NULL,   -- tiêu đề tin đăng
    area_m2            NUMERIC(5, 1) NOT NULL,
    price              BIGINT        NOT NULL,   -- đồng/tháng
    deposit            BIGINT        NOT NULL DEFAULT 0,
    max_occupants      INTEGER       NOT NULL,
    description        VARCHAR(5000),
    status             VARCHAR(20)   NOT NULL DEFAULT 'VACANT',
    listing_status     VARCHAR(20)   NOT NULL DEFAULT 'DRAFT',
    reject_reason      VARCHAR(500),
    published_at       TIMESTAMPTZ,              -- lúc Admin duyệt tin; dùng để sắp xếp "tin mới nhất"
    created_at         TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ   NOT NULL DEFAULT now(),
    deleted_at         TIMESTAMPTZ,

    CONSTRAINT chk_rooms_area      CHECK (area_m2 > 0),
    CONSTRAINT chk_rooms_price     CHECK (price > 0 AND deposit >= 0),
    CONSTRAINT chk_rooms_occupants CHECK (max_occupants BETWEEN 1 AND 50),
    CONSTRAINT chk_rooms_status    CHECK (status IN ('VACANT', 'RENTED', 'MAINTENANCE')),
    CONSTRAINT chk_rooms_listing   CHECK (listing_status IN ('DRAFT', 'PENDING', 'APPROVED', 'REJECTED')),
    -- Có lý do từ chối khi và chỉ khi tin đang bị từ chối
    CONSTRAINT chk_rooms_reject_reason CHECK ((listing_status = 'REJECTED') = (reject_reason IS NOT NULL)),
    CONSTRAINT chk_rooms_published CHECK (listing_status <> 'APPROVED' OR published_at IS NOT NULL)
);

-- Số phòng không trùng trong một khu trọ (phòng đã xóa mềm không tính, nên dùng lại được số cũ)
CREATE UNIQUE INDEX uq_rooms_number ON rooms (boarding_house_id, lower(room_number)) WHERE deleted_at IS NULL;
CREATE INDEX idx_rooms_house  ON rooms (boarding_house_id) WHERE deleted_at IS NULL;
-- Tìm kiếm phòng đã duyệt, còn trống, theo giá (tài liệu mục 6.3)
CREATE INDEX idx_rooms_search ON rooms (listing_status, status, price) WHERE deleted_at IS NULL;


CREATE TABLE room_images (
    id          BIGINT        PRIMARY KEY,
    room_id     BIGINT        NOT NULL REFERENCES rooms (id) ON DELETE CASCADE,
    url         VARCHAR(500)  NOT NULL,
    public_id   VARCHAR(255)  NOT NULL,   -- public_id trên Cloudinary, cần để xóa ảnh
    sort_order  INTEGER       NOT NULL DEFAULT 0,   -- ảnh có sort_order nhỏ nhất làm ảnh đại diện
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),

    CONSTRAINT chk_room_images_url CHECK (url ~ '^https://'),
    CONSTRAINT chk_room_images_sort CHECK (sort_order >= 0)
);

CREATE INDEX idx_room_images_room ON room_images (room_id, sort_order);


CREATE TABLE amenities (
    id          BIGINT        PRIMARY KEY,
    name        VARCHAR(50)   NOT NULL,
    icon        VARCHAR(50)   NOT NULL,   -- khóa biểu tượng, frontend tự chọn icon tương ứng
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX uq_amenities_name ON amenities (lower(name));


CREATE TABLE room_amenities (
    room_id     BIGINT NOT NULL REFERENCES rooms (id) ON DELETE CASCADE,
    -- RESTRICT: không xóa được tiện ích đang có phòng dùng
    amenity_id  BIGINT NOT NULL REFERENCES amenities (id) ON DELETE RESTRICT,
    PRIMARY KEY (room_id, amenity_id)
);

-- Lọc phòng theo tiện ích: tìm từ amenity_id sang room_id
CREATE INDEX idx_room_amenities_amenity ON room_amenities (amenity_id);