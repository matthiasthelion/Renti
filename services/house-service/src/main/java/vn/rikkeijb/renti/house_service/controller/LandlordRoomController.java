package vn.rikkeijb.renti.house_service.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.rikkeijb.renti.common.security.CurrentUser;
import vn.rikkeijb.renti.house_service.common.api.ApiResponse;
import vn.rikkeijb.renti.house_service.dto.room.ImageOrderRequest;
import vn.rikkeijb.renti.house_service.dto.room.RoomRequest;
import vn.rikkeijb.renti.house_service.dto.room.RoomResponse;
import vn.rikkeijb.renti.house_service.dto.room.RoomStatusRequest;
import vn.rikkeijb.renti.house_service.service.RoomService;

/** FL-02. Chỉ LANDLORD: Gateway và RentiSecurity.defaultRules() đã chặn /api/v1/landlord/** */
@RestController
@RequestMapping("/api/v1/landlord/rooms")
public class LandlordRoomController {

    private final RoomService service;

    public LandlordRoomController(RoomService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<RoomResponse>> list(@RequestParam Long boardingHouseId,
                                                @AuthenticationPrincipal CurrentUser user) {
        return ok(service.list(boardingHouseId, user.id()), null);
    }

    @GetMapping("/{id}")
    public ApiResponse<RoomResponse> get(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) {
        return ok(service.get(id, user.id()), null);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<RoomResponse> create(@Valid @RequestBody RoomRequest request, @AuthenticationPrincipal CurrentUser user) {
        return ok(service.create(request, user.id()), "Đã thêm phòng");
    }

    @PutMapping("/{id}")
    public ApiResponse<RoomResponse> update(@PathVariable Long id, @Valid @RequestBody RoomRequest request,
                                            @AuthenticationPrincipal CurrentUser user) {
        return ok(service.update(id, request, user.id()), "Đã cập nhật phòng");
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<RoomResponse> changeStatus(@PathVariable Long id, @Valid @RequestBody RoomStatusRequest request,
                                                  @AuthenticationPrincipal CurrentUser user) {
        return ok(service.changeStatus(id, request.status(), user.id()), "Đã đổi trạng thái phòng");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) {
        service.delete(id, user.id());
        return ok(null, "Đã xóa phòng");
    }

    @PostMapping(path = "/{id}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<RoomResponse> addImages(@PathVariable Long id, @RequestParam("files") List<MultipartFile> files,
                                               @AuthenticationPrincipal CurrentUser user) {
        return ok(service.addImages(id, files, user.id()), "Đã tải ảnh lên");
    }

    @DeleteMapping("/{id}/images/{imageId}")
    public ApiResponse<RoomResponse> deleteImage(@PathVariable Long id, @PathVariable Long imageId,
                                                 @AuthenticationPrincipal CurrentUser user) {
        return ok(service.deleteImage(id, imageId, user.id()), "Đã xóa ảnh");
    }

    @PutMapping("/{id}/images/order")
    public ApiResponse<RoomResponse> reorderImages(@PathVariable Long id, @Valid @RequestBody ImageOrderRequest request,
                                                   @AuthenticationPrincipal CurrentUser user) {
        return ok(service.reorderImages(id, request, user.id()), "Đã sắp xếp lại ảnh");
    }

    private static <T> ApiResponse<T> ok(T data, String message) {
        return new ApiResponse<>(true, data, message, null, null);
    }

        @PostMapping("/{id}/submit")
    public ApiResponse<RoomResponse> submitListing(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) {
        return ok(service.submitListing(id, user.id()), "Đã gửi tin, đang chờ Admin duyệt");
    }

    @PostMapping("/{id}/withdraw")
    public ApiResponse<RoomResponse> withdrawListing(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) {
        return ok(service.withdrawListing(id, user.id()), "Đã gỡ tin khỏi sàn");
    }
}