package vn.rikkeijb.renti.identity_service.entity;

import vn.rikkeijb.renti.identity_service.common.id.SnowflakeId;
import vn.rikkeijb.renti.identity_service.common.iddoc.IdDocument;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Locale;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(name = "users")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA cần constructor rỗng
public class User {

    @Id
    @SnowflakeId
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(length = 15)
    private String phone;

    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "id_document_type", length = 40)
    private IdDocumentType idDocumentType;

    @Column(name = "id_document_number", length = 20)
    private String idDocumentNumber;

    @Column(name = "id_document_country", length = 2)
    private String idDocumentCountry;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserStatus status = UserStatus.UNVERIFIED;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public User(String email, String passwordHash, String fullName, Role role) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
    }

    /** Email luôn lưu chữ thường, khớp ràng buộc ck_users_email_lowercase */
    @PrePersist
    @PreUpdate
    void normalizeEmail() {
        if (email != null) {
            email = email.trim().toLowerCase(Locale.ROOT);
        }
    }

    public boolean isLocked() {
        return status == UserStatus.LOCKED;
    }
    
    public void changePassword(String newPasswordHash) {
        this.passwordHash = newPasswordHash;
    }

    /** Bấm được link trong email cũng là chứng minh sở hữu email */
    public void activateIfUnverified() {
        if (this.status == UserStatus.UNVERIFIED) {
            this.status = UserStatus.ACTIVE;
        }
    }

    /** idDocument = null nghĩa là người dùng xóa giấy tờ đã khai */
    public void updateProfile(String fullName, String phone, String avatarUrl, IdDocument idDocument) {
        this.fullName = fullName;
        this.phone = phone;
        this.avatarUrl = avatarUrl;
        this.idDocumentType = idDocument == null ? null : idDocument.type();
        this.idDocumentNumber = idDocument == null ? null : idDocument.number();
        this.idDocumentCountry = idDocument == null ? null : idDocument.country();
    }
}