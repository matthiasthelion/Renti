package vn.rikkeijb.renti.house_service.dto.amenity;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AmenityRequest(
        @NotBlank(message = "Nhập tên tiện ích")
        @Size(max = 50, message = "Tên tiện ích tối đa 50 ký tự")
        String name,

        @NotBlank(message = "Chọn biểu tượng")
        @Pattern(regexp = "^[a-z0-9-]{1,50}$", message = "Mã biểu tượng chỉ gồm chữ thường, số và dấu gạch ngang")
        String icon) {
}