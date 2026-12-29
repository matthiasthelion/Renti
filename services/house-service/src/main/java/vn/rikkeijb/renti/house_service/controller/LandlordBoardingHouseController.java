package vn.rikkeijb.renti.house_service.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.rikkeijb.renti.common.security.CurrentUser;
import vn.rikkeijb.renti.house_service.common.api.ApiResponse;
import vn.rikkeijb.renti.house_service.dto.boardinghouse.BoardingHouseRequest;
import vn.rikkeijb.renti.house_service.dto.boardinghouse.BoardingHouseResponse;
import vn.rikkeijb.renti.house_service.service.BoardingHouseService;

/** FL-01. Chỉ vai trò LANDLORD vào được: Gateway và RentiSecurity.defaultRules() đã chặn /api/v1/landlord/** */
@RestController
@RequestMapping("/api/v1/landlord/boarding-houses")
public class LandlordBoardingHouseController {

    private final BoardingHouseService service;

    public LandlordBoardingHouseController(BoardingHouseService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<BoardingHouseResponse>> list(@AuthenticationPrincipal CurrentUser user) {
        return new ApiResponse<>(true, service.listMine(user.id()), null, null, null);
    }

    @GetMapping("/{id}")
    public ApiResponse<BoardingHouseResponse> get(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) {
        return new ApiResponse<>(true, service.get(id, user.id()), null, null, null);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<BoardingHouseResponse> create(@Valid @RequestBody BoardingHouseRequest request,
                                                     @AuthenticationPrincipal CurrentUser user) {
        return new ApiResponse<>(true, service.create(request, user.id()), "Đã thêm khu trọ", null, null);
    }

    @PutMapping("/{id}")
    public ApiResponse<BoardingHouseResponse> update(@PathVariable Long id, @Valid @RequestBody BoardingHouseRequest request,
                                                     @AuthenticationPrincipal CurrentUser user) {
        return new ApiResponse<>(true, service.update(id, request, user.id()), "Đã cập nhật khu trọ", null, null);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) {
        service.delete(id, user.id());
        return new ApiResponse<>(true, null, "Đã xóa khu trọ", null, null);
    }
}