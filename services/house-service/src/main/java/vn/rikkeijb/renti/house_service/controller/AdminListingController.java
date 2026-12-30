package vn.rikkeijb.renti.house_service.controller;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.rikkeijb.renti.common.security.CurrentUser;
import vn.rikkeijb.renti.house_service.common.api.ApiResponse;
import vn.rikkeijb.renti.house_service.common.api.PageResponse;
import vn.rikkeijb.renti.house_service.dto.listing.ListingDetail;
import vn.rikkeijb.renti.house_service.dto.listing.ListingSummary;
import vn.rikkeijb.renti.house_service.dto.listing.RejectListingRequest;
import vn.rikkeijb.renti.house_service.entity.ListingStatus;
import vn.rikkeijb.renti.house_service.service.ListingReviewService;

/** FA-01. Chỉ ADMIN: Gateway và RentiSecurity.defaultRules() đã chặn /api/v1/admin/** */
@RestController
@RequestMapping("/api/v1/admin/listings")
public class AdminListingController {

    private final ListingReviewService service;

    public AdminListingController(ListingReviewService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<PageResponse<ListingSummary>> list(@RequestParam(defaultValue = "PENDING") ListingStatus status,
                                                          @RequestParam(defaultValue = "0") int page,
                                                          @RequestParam(defaultValue = "20") int size) {
        return new ApiResponse<>(true, service.list(status, page, size), null, null, null);
    }

    @GetMapping("/{roomId}")
    public ApiResponse<ListingDetail> get(@PathVariable Long roomId) {
        return new ApiResponse<>(true, service.get(roomId), null, null, null);
    }

    @PostMapping("/{roomId}/approve")
    public ApiResponse<ListingDetail> approve(@PathVariable Long roomId, @AuthenticationPrincipal CurrentUser admin) {
        return new ApiResponse<>(true, service.approve(roomId, admin.id()), "Đã duyệt tin", null, null);
    }

    @PostMapping("/{roomId}/reject")
    public ApiResponse<ListingDetail> reject(@PathVariable Long roomId, @Valid @RequestBody RejectListingRequest request,
                                             @AuthenticationPrincipal CurrentUser admin) {
        return new ApiResponse<>(true, service.reject(roomId, request.reason(), admin.id()), "Đã từ chối tin", null, null);
    }
}