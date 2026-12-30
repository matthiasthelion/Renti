package vn.rikkeijb.renti.house_service.dto.listing;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import vn.rikkeijb.renti.house_service.dto.room.RoomResponse;
import vn.rikkeijb.renti.house_service.entity.BoardingHouse;
import vn.rikkeijb.renti.house_service.entity.Room;

/** Toàn bộ thông tin Admin cần để quyết định: nội dung tin, vị trí khu trọ, chủ trọ, lịch sử duyệt */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ListingDetail(
        RoomResponse room,
        String landlordId,
        String address,
        String provinceCode,
        String wardCode,
        Double latitude,
        Double longitude,
        Instant reviewedAt,
        String reviewedBy) {

    public static ListingDetail from(Room r) {
        BoardingHouse h = r.getBoardingHouse();
        return new ListingDetail(RoomResponse.from(r), String.valueOf(h.getLandlordId()), h.getAddress(),
                h.getProvinceCode(), h.getWardCode(), h.getLatitude(), h.getLongitude(), r.getReviewedAt(),
                r.getReviewedBy() == null ? null : String.valueOf(r.getReviewedBy()));
    }
}