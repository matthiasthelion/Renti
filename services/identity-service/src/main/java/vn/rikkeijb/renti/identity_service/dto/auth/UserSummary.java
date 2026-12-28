package vn.rikkeijb.renti.identity_service.dto.auth;

import com.fasterxml.jackson.annotation.JsonFormat;
import vn.rikkeijb.renti.identity_service.entity.Role;
import vn.rikkeijb.renti.identity_service.entity.User;

/** Thông tin người dùng trả kèm khi đăng nhập, khớp CurrentUser ở frontend */
public record UserSummary(
        @JsonFormat(shape = JsonFormat.Shape.STRING) Long id,
        String email,
        String fullName,
        Role role,
        String avatarUrl) {

    public static UserSummary from(User user) {
        return new UserSummary(user.getId(), user.getEmail(), user.getFullName(), user.getRole(), user.getAvatarUrl());
    }
}