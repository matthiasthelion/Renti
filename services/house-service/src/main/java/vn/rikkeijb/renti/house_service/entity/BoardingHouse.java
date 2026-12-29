package vn.rikkeijb.renti.house_service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.annotations.UpdateTimestamp;
import vn.rikkeijb.renti.house_service.common.id.SnowflakeId;

@Entity
@Table(name = "boarding_houses")
@SQLRestriction("deleted_at IS NULL") // Khu trọ đã xóa mềm không bao giờ được nạp lên
public class BoardingHouse {

    @Id
    @SnowflakeId
    private Long id;

    @Column(name = "landlord_id", nullable = false)
    private Long landlordId;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(name = "province_code", nullable = false, length = 2)
    private String provinceCode;

    @Column(name = "ward_code", nullable = false, length = 5)
    private String wardCode;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    @Column(name = "electric_price", nullable = false)
    private Long electricPrice;

    @Column(name = "water_price", nullable = false)
    private Long waterPrice;

    @Enumerated(EnumType.STRING)
    @Column(name = "water_pricing", nullable = false, length = 10)
    private WaterPricing waterPricing;

    @Column(name = "service_fee", nullable = false)
    private Long serviceFee;

    @Column(name = "bank_bin", length = 6)
    private String bankBin;

    @Column(name = "bank_account_no", length = 19)
    private String bankAccountNo;

    @Column(name = "bank_account_name", length = 100)
    private String bankAccountName;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    protected BoardingHouse() {
    }

    public BoardingHouse(Long landlordId, String name, String address, String provinceCode, String wardCode,
                         double latitude, double longitude, long electricPrice, long waterPrice,
                         WaterPricing waterPricing, long serviceFee) {
        this.landlordId = landlordId;
        this.name = name;
        this.address = address;
        this.provinceCode = provinceCode;
        this.wardCode = wardCode;
        this.latitude = latitude;
        this.longitude = longitude;
        this.electricPrice = electricPrice;
        this.waterPrice = waterPrice;
        this.waterPricing = waterPricing;
        this.serviceFee = serviceFee;
    }

    /** Khai đủ cả ba hoặc để trống cả ba (truyền null hết để xóa), giống ràng buộc chk_bh_bank_complete */
    public void setBankAccount(String bin, String accountNo, String accountName) {
        boolean allNull = bin == null && accountNo == null && accountName == null;
        boolean allSet = bin != null && accountNo != null && accountName != null;
        if (!allNull && !allSet) {
            throw new IllegalArgumentException("Thông tin ngân hàng phải khai đủ mã ngân hàng, số tài khoản và tên chủ tài khoản");
        }
        this.bankBin = bin;
        this.bankAccountNo = accountNo;
        this.bankAccountName = accountName;
    }

    public boolean isOwnedBy(Long userId) {
        return landlordId.equals(userId);
    }

    public void markDeleted(Instant now) {
        this.deletedAt = now;
    }

    public Long getId() { return id; }
    public Long getLandlordId() { return landlordId; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public String getProvinceCode() { return provinceCode; }
    public String getWardCode() { return wardCode; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public Long getElectricPrice() { return electricPrice; }
    public Long getWaterPrice() { return waterPrice; }
    public WaterPricing getWaterPricing() { return waterPricing; }
    public Long getServiceFee() { return serviceFee; }
    public String getBankBin() { return bankBin; }
    public String getBankAccountNo() { return bankAccountNo; }
    public String getBankAccountName() { return bankAccountName; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getDeletedAt() { return deletedAt; }

    public void update(String name, String address, String provinceCode, String wardCode,
            double latitude, double longitude, long electricPrice, long waterPrice,
            WaterPricing waterPricing, long serviceFee) {
        this.name = name;
        this.address = address;
        this.provinceCode = provinceCode;
        this.wardCode = wardCode;
        this.latitude = latitude;
        this.longitude = longitude;
        this.electricPrice = electricPrice;
        this.waterPrice = waterPrice;
        this.waterPricing = waterPricing;
        this.serviceFee = serviceFee;
    }
}