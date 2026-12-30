package vn.rikkeijb.renti.house_service.dto.listing;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectListingRequest(
        @NotBlank(message = "Nhập lý do từ chối để chủ trọ biết cần sửa gì")
        @Size(min = 10, max = 500, message = "Lý do từ chối dài từ 10 đến 500 ký tự")
        String reason) {
}