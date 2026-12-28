package vn.rikkeijb.renti.identity_service.dto.auth;

import com.fasterxml.jackson.annotation.JsonFormat;
import vn.rikkeijb.renti.identity_service.entity.Role;
import vn.rikkeijb.renti.identity_service.entity.User;
import vn.rikkeijb.renti.identity_service.entity.UserStatus;

public record RegisterResponse(
        @JsonFormat(shape = JsonFormat.Shape.STRING) Long id, // Snowflake ID: gửi dạng chuỗi cho JavaScript
        String email,
        String fullName,
        Role role,
        UserStatus status) {

    public static RegisterResponse from(User user) {
        return new RegisterResponse(user.getId(), user.getEmail(), user.getFullName(), user.getRole(), user.getStatus());
    }
}