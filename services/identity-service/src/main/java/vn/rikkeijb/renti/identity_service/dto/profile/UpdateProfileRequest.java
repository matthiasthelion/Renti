package vn.rikkeijb.renti.identity_service.dto.profile;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import vn.rikkeijb.renti.identity_service.entity.IdDocumentType;

/**
 * PUT: gửi đủ các trường. phone, avatarUrl để trống nghĩa là xóa.
 * Giấy tờ: để trống cả idDocumentType, idDocumentNumber, idDocumentCountry nghĩa là xóa.
 * Định dạng số giấy tờ được kiểm tra theo từng loại trong IdDocuments.
 */
public record UpdateProfileRequest(
        @NotBlank(message = "Họ tên không được để trống")
        @Size(max = 100, message = "Họ tên tối đa 100 ký tự")
        String fullName,

        @Pattern(regexp = "^$|^(0|\\+84)(3|5|7|8|9)\\d{8}$", message = "Số điện thoại không hợp lệ")
        String phone,

        @Size(max = 500, message = "Đường dẫn ảnh tối đa 500 ký tự")
        @Pattern(regexp = "^$|^https?://\\S+$", message = "Đường dẫn ảnh phải bắt đầu bằng http:// hoặc https://")
        String avatarUrl,

        IdDocumentType idDocumentType,

        @Size(max = 40, message = "Số giấy tờ quá dài")
        String idDocumentNumber,

        @Size(max = 2, message = "Mã quốc gia gồm 2 chữ cái")
        String idDocumentCountry) {
}