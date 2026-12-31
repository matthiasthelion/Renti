package vn.rikkeijb.renti.house_service.dto.amenity;

import vn.rikkeijb.renti.house_service.entity.Amenity;

public record AmenityResponse(String id, String name, String icon) {

    public static AmenityResponse from(Amenity a) {
        return new AmenityResponse(String.valueOf(a.getId()), a.getName(), a.getIcon());
    }
}