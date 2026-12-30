package vn.rikkeijb.renti.house_service.dto.listing;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.Instant;
import vn.rikkeijb.renti.house_service.entity.ListingStatus;
import vn.rikkeijb.renti.house_service.entity.Room;

/** Một dòng trong hàng chờ duyệt của Admin */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ListingSummary(
        String id,
        String title,
        String roomNumber,
        Long price,
        BigDecimal areaM2,
        String thumbnailUrl,
        String boardingHouseName,
        String address,
        String landlordId,
        ListingStatus listingStatus,
        String rejectReason,
        Instant submittedAt,
        Instant reviewedAt) {

    public static ListingSummary from(Room r) {
        String thumbnail = r.getImages().isEmpty() ? null : r.getImages().get(0).getUrl();
        return new ListingSummary(String.valueOf(r.getId()), r.getTitle(), r.getRoomNumber(), r.getPrice(),
                r.getAreaM2(), thumbnail, r.getBoardingHouse().getName(), r.getBoardingHouse().getAddress(),
                String.valueOf(r.getBoardingHouse().getLandlordId()), r.getListingStatus(), r.getRejectReason(),
                r.getSubmittedAt(), r.getReviewedAt());
    }
}