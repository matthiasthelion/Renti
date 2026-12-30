package vn.rikkeijb.renti.house_service.dto.room;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/**
 * POST và PUT dùng chung. Id gửi dạng chuỗi (Snowflake vượt 2^53).
 * boardingHouseId bắt buộc khi thêm; khi sửa thì bỏ trống hoặc phải trùng khu trọ hiện tại.
 */
public record RoomRequest(
        @Pattern(regexp = "^\\d{1,19}$", message = "Mã khu trọ không hợp lệ")
        String boardingHouseId,

        @NotBlank(message = "Nhập số phòng")
        @Size(max = 20, message = "Số phòng tối đa 20 ký tự")
        @Pattern(regexp = "^[\\p{L}\\p{N} ._/-]+$", message = "Số phòng chỉ gồm chữ, số, khoảng trắng và . _ / -")
        String roomNumber,

        @NotBlank(message = "Nhập tiêu đề tin đăng")
        @Size(max = 150, message = "Tiêu đề tối đa 150 ký tự")
        String title,

        @NotNull(message = "Nhập diện tích")
        @DecimalMin(value = "1.0", message = "Diện tích tối thiểu 1 m²")
        @DecimalMax(value = "1000.0", message = "Diện tích tối đa 1000 m²")
        @Digits(integer = 4, fraction = 1, message = "Diện tích lấy tối đa 1 chữ số thập phân")
        BigDecimal areaM2,

        @NotNull(message = "Nhập giá thuê")
        @Min(value = 100_000, message = "Giá thuê tối thiểu 100.000 đồng")
        @Max(value = 1_000_000_000, message = "Giá thuê quá lớn")
        Long price,

        @NotNull(message = "Nhập tiền cọc (nhập 0 nếu không thu)")
        @Min(value = 0, message = "Tiền cọc không được âm")
        @Max(value = 1_000_000_000, message = "Tiền cọc quá lớn")
        Long deposit,

        @NotNull(message = "Nhập số người ở tối đa")
        @Min(value = 1, message = "Ít nhất 1 người")
        @Max(value = 50, message = "Tối đa 50 người")
        Integer maxOccupants,

        @Size(max = 5000, message = "Mô tả tối đa 5000 ký tự")
        String description,

        @Size(max = 30, message = "Tối đa 30 tiện ích")
        List<@Pattern(regexp = "^\\d{1,19}$", message = "Mã tiện ích không hợp lệ") String> amenityIds) {
}