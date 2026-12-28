package vn.rikkeijb.renti.identity_service.dto.profile;

import java.time.Instant;
import vn.rikkeijb.renti.identity_service.entity.IdDocumentType;
import vn.rikkeijb.renti.identity_service.entity.Role;
import vn.rikkeijb.renti.identity_service.entity.User;
import vn.rikkeijb.renti.identity_service.entity.UserStatus;

public record ProfileResponse(
        String id,
        String email,
        String fullName,
        String phone,
        String avatarUrl,
        IdDocumentType idDocumentType,
        String idDocumentNumber,
        String idDocumentCountry,
        Role role,
        UserStatus status,
        Instant createdAt) {

    public static ProfileResponse from(User user) {
        return new ProfileResponse(String.valueOf(user.getId()), user.getEmail(), user.getFullName(),
                user.getPhone(), user.getAvatarUrl(),
                user.getIdDocumentType(), user.getIdDocumentNumber(), user.getIdDocumentCountry(),
                user.getRole(), user.getStatus(), user.getCreatedAt());
    }
}