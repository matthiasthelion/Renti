package vn.rikkeijb.renti.identity_service.repository;

import vn.rikkeijb.renti.identity_service.entity.IdDocumentType;
import vn.rikkeijb.renti.identity_service.entity.User;
import java.util.Locale;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    /** Email trong database luôn là chữ thường, nên so khớp sau khi chuẩn hóa đầu vào */
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    default Optional<User> findByEmailNormalized(String email) {
        return findByEmail(normalize(email));
    }

    default boolean existsByEmailNormalized(String email) {
        return existsByEmail(normalize(email));
    }

    static String normalize(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    boolean existsByIdDocumentTypeAndIdDocumentCountryAndIdDocumentNumberAndIdNot(
        IdDocumentType type, String country, String number, Long excludedUserId);
}