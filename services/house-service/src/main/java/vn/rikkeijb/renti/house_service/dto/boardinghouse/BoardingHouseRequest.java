package vn.rikkeijb.renti.house_service.dto.boardinghouse;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import vn.rikkeijb.renti.house_service.entity.WaterPricing;

/** POST và PUT dùng chung: PUT gửi đủ các trường. Ba trường ngân hàng để trống hết nghĩa là không khai/xóa */
public record BoardingHouseRequest(
        @NotBlank(message = "Nhập tên khu trọ")
        @Size(max = 150, message = "Tên khu trọ tối đa 150 ký tự")
        String name,

        @NotBlank(message = "Nhập số nhà, tên đường")
        @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự")
        String address,

        @NotNull(message = "Chọn tỉnh/thành phố")
        @Pattern(regexp = "^\\d{2}$", message = "Mã tỉnh gồm 2 chữ số")
        String provinceCode,

        @NotNull(message = "Chọn phường/xã")
        @Pattern(regexp = "^\\d{5}$", message = "Mã phường/xã gồm 5 chữ số")
        String wardCode,

        // Lãnh thổ Việt Nam, tính cả Hoàng Sa và Trường Sa: chặn trường hợp chọn nhầm điểm trên bản đồ
        @NotNull(message = "Chọn vị trí trên bản đồ")
        @DecimalMin(value = "6.0", message = "Vị trí nằm ngoài lãnh thổ Việt Nam")
        @DecimalMax(value = "24.0", message = "Vị trí nằm ngoài lãnh thổ Việt Nam")
        Double latitude,

        @NotNull(message = "Chọn vị trí trên bản đồ")
        @DecimalMin(value = "102.0", message = "Vị trí nằm ngoài lãnh thổ Việt Nam")
        @DecimalMax(value = "118.0", message = "Vị trí nằm ngoài lãnh thổ Việt Nam")
        Double longitude,

        @NotNull(message = "Nhập đơn giá điện")
        @Min(value = 0, message = "Đơn giá điện không được âm")
        @Max(value = 100_000, message = "Đơn giá điện quá lớn")
        Long electricPrice,

        @NotNull(message = "Nhập đơn giá nước")
        @Min(value = 0, message = "Đơn giá nước không được âm")
        @Max(value = 1_000_000, message = "Đơn giá nước quá lớn")
        Long waterPrice,

        @NotNull(message = "Chọn cách tính tiền nước")
        WaterPricing waterPricing,

        @NotNull(message = "Nhập phí dịch vụ (nhập 0 nếu không thu)")
        @Min(value = 0, message = "Phí dịch vụ không được âm")
        @Max(value = 10_000_000, message = "Phí dịch vụ quá lớn")
        Long serviceFee,

        @Pattern(regexp = "^$|^\\d{6}$", message = "Mã BIN ngân hàng gồm 6 chữ số")
        String bankBin,

        @Pattern(regexp = "^$|^[0-9A-Za-z]{4,19}$", message = "Số tài khoản gồm 4 đến 19 chữ số hoặc chữ cái")
        String bankAccountNo,

        @Size(max = 100, message = "Tên chủ tài khoản tối đa 100 ký tự")
        String bankAccountName) {
}