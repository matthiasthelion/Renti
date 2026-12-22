package vn.rikkeijb.renti.identity_service.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import vn.rikkeijb.renti.identity_service.TestcontainersConfiguration;
import vn.rikkeijb.renti.identity_service.entity.RefreshToken;
import vn.rikkeijb.renti.identity_service.entity.Role;
import vn.rikkeijb.renti.identity_service.entity.User;
import vn.rikkeijb.renti.identity_service.entity.UserStatus;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional // Mỗi test tự rollback
class UserRepositoryTest {

    @Autowired
    UserRepository users;

    @Autowired
    RefreshTokenRepository tokens;

    @Test
    void saveAssignsSnowflakeIdAndNormalizesEmail() {
        User saved = users.saveAndFlush(new User("  An@Demo.VN ", "hash", "Nguyễn Văn An", Role.TENANT));

        assertThat(saved.getId()).isPositive();
        assertThat(saved.getEmail()).isEqualTo("an@demo.vn");
        assertThat(saved.getStatus()).isEqualTo(UserStatus.UNVERIFIED);
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(users.findByEmailNormalized("AN@demo.vn")).isPresent();
        assertThat(users.existsByEmailNormalized(" an@DEMO.vn")).isTrue();
    }

    @Test
    void duplicateEmailIsRejected() {
        users.saveAndFlush(new User("an@demo.vn", "hash", "An", Role.TENANT));

        assertThatThrownBy(() -> users.saveAndFlush(new User("AN@demo.vn", "hash", "An 2", Role.LANDLORD)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void revokeAllByUserIdRevokesOnlyThatUsersActiveTokens() {
        User an = users.save(new User("an@demo.vn", "hash", "An", Role.TENANT));
        User binh = users.save(new User("binh@demo.vn", "hash", "Bình", Role.LANDLORD));
        Instant inAWeek = Instant.now().plus(7, ChronoUnit.DAYS);
        tokens.save(new RefreshToken(an, "a".repeat(64), inAWeek));
        tokens.save(new RefreshToken(an, "b".repeat(64), inAWeek));
        tokens.save(new RefreshToken(binh, "c".repeat(64), inAWeek));

        int revoked = tokens.revokeAllByUserId(an.getId());

        assertThat(revoked).isEqualTo(2);
        assertThat(tokens.findByTokenHash("a".repeat(64))).get().extracting(RefreshToken::isRevoked).isEqualTo(true);
        assertThat(tokens.findByTokenHash("c".repeat(64))).get().extracting(RefreshToken::isRevoked).isEqualTo(false);
    }

    @Test
    void deleteExpiredBeforeRemovesOnlyExpiredTokens() {
        User an = users.save(new User("an@demo.vn", "hash", "An", Role.TENANT));
        Instant now = Instant.now();
        tokens.save(new RefreshToken(an, "a".repeat(64), now.minus(1, ChronoUnit.DAYS)));
        tokens.save(new RefreshToken(an, "b".repeat(64), now.plus(7, ChronoUnit.DAYS)));

        int deleted = tokens.deleteExpiredBefore(now);

        assertThat(deleted).isEqualTo(1);
        assertThat(tokens.findByTokenHash("b".repeat(64))).isPresent();
    }
}