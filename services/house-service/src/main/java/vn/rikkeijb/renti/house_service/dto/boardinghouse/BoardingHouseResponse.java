package vn.rikkeijb.renti.house_service.dto.boardinghouse;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import vn.rikkeijb.renti.house_service.entity.BoardingHouse;
import vn.rikkeijb.renti.house_service.entity.WaterPricing;

/** Trường null (ví dụ chưa khai ngân hàng) bị bỏ khỏi JSON, giống cách identity-service trả dữ liệu */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record BoardingHouseResponse(
        String id,
        String name,
        String address,
        String provinceCode,
        String wardCode,
        Double latitude,
        Double longitude,
        Long electricPrice,
        Long waterPrice,
        WaterPricing waterPricing,
        Long serviceFee,
        String bankBin,
        String bankAccountNo,
        String bankAccountName,
        long roomCount,
        Instant createdAt,
        Instant updatedAt) {

    public static BoardingHouseResponse from(BoardingHouse h, long roomCount) {
        return new BoardingHouseResponse(String.valueOf(h.getId()), h.getName(), h.getAddress(),
                h.getProvinceCode(), h.getWardCode(), h.getLatitude(), h.getLongitude(),
                h.getElectricPrice(), h.getWaterPrice(), h.getWaterPricing(), h.getServiceFee(),
                h.getBankBin(), h.getBankAccountNo(), h.getBankAccountName(),
                roomCount, h.getCreatedAt(), h.getUpdatedAt());
    }
}