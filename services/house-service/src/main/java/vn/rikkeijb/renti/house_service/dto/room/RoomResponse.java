package vn.rikkeijb.renti.house_service.dto.room;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import vn.rikkeijb.renti.house_service.entity.Amenity;
import vn.rikkeijb.renti.house_service.entity.ListingStatus;
import vn.rikkeijb.renti.house_service.entity.Room;
import vn.rikkeijb.renti.house_service.entity.RoomStatus;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record RoomResponse(
        String id,
        String boardingHouseId,
        String boardingHouseName,
        String roomNumber,
        String title,
        BigDecimal areaM2,
        Long price,
        Long deposit,
        Integer maxOccupants,
        String description,
        RoomStatus status,
        ListingStatus listingStatus,
        String rejectReason,
        Instant submittedAt,
        Instant publishedAt,
        List<Image> images,
        List<AmenityItem> amenities,
        Instant createdAt,
        Instant updatedAt) {

    public record Image(String id, String url, int sortOrder) {
    }

    public record AmenityItem(String id, String name, String icon) {
    }

    public static RoomResponse from(Room r) {
        List<Image> images = r.getImages().stream()
                .map(i -> new Image(String.valueOf(i.getId()), i.getUrl(), i.getSortOrder()))
                .toList();
        List<AmenityItem> amenities = r.getAmenities().stream()
                .sorted(Comparator.comparing(Amenity::getName))
                .map(a -> new AmenityItem(String.valueOf(a.getId()), a.getName(), a.getIcon()))
                .toList();
        return new RoomResponse(String.valueOf(r.getId()), String.valueOf(r.getBoardingHouse().getId()),
                r.getBoardingHouse().getName(), r.getRoomNumber(), r.getTitle(), r.getAreaM2(), r.getPrice(),
                r.getDeposit(), r.getMaxOccupants(), r.getDescription(), r.getStatus(), r.getListingStatus(),
                r.getRejectReason(), r.getSubmittedAt(), r.getPublishedAt(), images, amenities,
                r.getCreatedAt(), r.getUpdatedAt());
    }
}