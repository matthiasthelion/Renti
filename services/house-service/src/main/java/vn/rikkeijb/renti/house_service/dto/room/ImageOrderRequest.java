package vn.rikkeijb.renti.house_service.dto.room;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import java.util.List;

/** Id của mọi ảnh trong phòng theo thứ tự mới; ảnh đầu tiên là ảnh đại diện */
public record ImageOrderRequest(
        @NotEmpty(message = "Danh sách ảnh trống")
        List<@Pattern(regexp = "^\\d{1,19}$", message = "Mã ảnh không hợp lệ") String> imageIds) {
}