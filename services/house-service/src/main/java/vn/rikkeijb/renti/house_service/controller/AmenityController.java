package vn.rikkeijb.renti.house_service.controller;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.rikkeijb.renti.house_service.common.api.ApiResponse;
import vn.rikkeijb.renti.house_service.dto.amenity.AmenityResponse;
import vn.rikkeijb.renti.house_service.service.AmenityService;

/** Công khai: form phòng của chủ trọ và bộ lọc tìm kiếm của người thuê đều cần danh sách này */
@RestController
@RequestMapping("/api/v1/amenities")
public class AmenityController {

    private final AmenityService service;

    public AmenityController(AmenityService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<AmenityResponse>> list() {
        return new ApiResponse<>(true, service.listPublic(), null, null, null);
    }
}
