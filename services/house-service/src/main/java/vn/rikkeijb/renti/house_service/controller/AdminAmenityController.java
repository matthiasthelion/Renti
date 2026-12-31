package vn.rikkeijb.renti.house_service.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.rikkeijb.renti.house_service.common.api.ApiResponse;
import vn.rikkeijb.renti.house_service.dto.amenity.AdminAmenityResponse;
import vn.rikkeijb.renti.house_service.dto.amenity.AmenityRequest;
import vn.rikkeijb.renti.house_service.service.AmenityService;

/** FA-04. Chỉ ADMIN: Gateway và RentiSecurity.defaultRules() đã chặn /api/v1/admin/** */
@RestController
@RequestMapping("/api/v1/admin/amenities")
public class AdminAmenityController {

    private final AmenityService service;

    public AdminAmenityController(AmenityService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<AdminAmenityResponse>> list() {
        return new ApiResponse<>(true, service.listForAdmin(), null, null, null);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AdminAmenityResponse> create(@Valid @RequestBody AmenityRequest request) {
        return new ApiResponse<>(true, service.create(request), "Đã thêm tiện ích", null, null);
    }

    @PutMapping("/{id}")
    public ApiResponse<AdminAmenityResponse> update(@PathVariable Long id, @Valid @RequestBody AmenityRequest request) {
        return new ApiResponse<>(true, service.update(id, request), "Đã cập nhật tiện ích", null, null);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return new ApiResponse<>(true, null, "Đã xóa tiện ích", null, null);
    }
}