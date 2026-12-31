package vn.rikkeijb.renti.house_service.dto.amenity;

import java.time.Instant;
import vn.rikkeijb.renti.house_service.entity.Amenity;

public record AdminAmenityResponse(String id, String name, String icon, long roomCount, Instant createdAt) {

    public static AdminAmenityResponse from(Amenity a, long roomCount) {
        return new AdminAmenityResponse(String.valueOf(a.getId()), a.getName(), a.getIcon(), roomCount, a.getCreatedAt());
    }
}