package vn.rikkeijb.renti.identity_service.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import vn.rikkeijb.renti.identity_service.common.iddoc.IdDocument;
import vn.rikkeijb.renti.identity_service.dto.profile.ProfileResponse;
import vn.rikkeijb.renti.identity_service.dto.profile.UpdateProfileRequest;
import vn.rikkeijb.renti.identity_service.entity.IdDocumentType;
import vn.rikkeijb.renti.identity_service.entity.Role;
import vn.rikkeijb.renti.identity_service.entity.User;
import vn.rikkeijb.renti.identity_service.entity.UserStatus;
import vn.rikkeijb.renti.identity_service.repository.UserRepository;

class ProfileServiceTest {

    private static final long USER_ID = 739847298374982L;

    private final UserRepository userRepository = mock(UserRepository.class);
    private final ProfileService service = new ProfileService(userRepository);

    @Test
    void getProfileReturnsIdAsString() {
        User user = mockUser();
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        ProfileResponse profile = service.getProfile(USER_ID);

        assertThat(profile.id()).isEqualTo("739847298374982");
        assertThat(profile.email()).isEqualTo("a@demo.vn");
        assertThat(profile.role()).isEqualTo(Role.TENANT);
    }

    @Test
    void missingUserReturnsNotFound() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getProfile(USER_ID))
                .hasFieldOrPropertyWithValue("code", "USER_NOT_FOUND");
    }

    @Test
    void updateTrimsValuesAndNormalizesIdDocument() {
        User user = mockUser();
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        service.updateProfile(USER_ID, new UpdateProfileRequest("  Nguyễn Văn B  ", "", null,
                IdDocumentType.FOREIGN_PASSPORT, " m1234 5678 ", "us"));

        verify(user).updateProfile("Nguyễn Văn B", null, null,
                new IdDocument(IdDocumentType.FOREIGN_PASSPORT, "M12345678", "US"));
    }

    @Test
    void invalidIdDocumentReturns400() {
        User user = mockUser();
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.updateProfile(USER_ID, new UpdateProfileRequest("Nguyễn Văn A", null, null,
                IdDocumentType.VN_PASSPORT, "12345678", null)))
                .hasFieldOrPropertyWithValue("code", "INVALID_ID_DOCUMENT");
        verify(user, never()).updateProfile(any(), any(), any(), any());
    }

    @Test
    void idDocumentUsedByAnotherAccountReturns409() {
        User user = mockUser();
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userRepository.existsByIdDocumentTypeAndIdDocumentCountryAndIdDocumentNumberAndIdNot(
                eq(IdDocumentType.VN_CITIZEN_ID), eq("VN"), eq("001234567890"), anyLong())).thenReturn(true);

        assertThatThrownBy(() -> service.updateProfile(USER_ID, new UpdateProfileRequest("Nguyễn Văn A", null, null,
                IdDocumentType.VN_CITIZEN_ID, "001234567890", null)))
                .hasFieldOrPropertyWithValue("code", "ID_DOCUMENT_ALREADY_USED");
    }

    private static User mockUser() {
        User user = mock(User.class);
        when(user.getId()).thenReturn(USER_ID);
        when(user.getEmail()).thenReturn("a@demo.vn");
        when(user.getFullName()).thenReturn("Nguyễn Văn A");
        when(user.getRole()).thenReturn(Role.TENANT);
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(user.getCreatedAt()).thenReturn(Instant.parse("2026-12-20T00:00:00Z"));
        return user;
    }
}