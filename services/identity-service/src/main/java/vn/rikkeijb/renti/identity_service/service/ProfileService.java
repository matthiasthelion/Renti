package vn.rikkeijb.renti.identity_service.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkeijb.renti.identity_service.common.exception.BusinessException;
import vn.rikkeijb.renti.identity_service.dto.profile.ProfileResponse;
import vn.rikkeijb.renti.identity_service.dto.profile.UpdateProfileRequest;
import vn.rikkeijb.renti.identity_service.entity.User;
import vn.rikkeijb.renti.identity_service.repository.UserRepository;
import vn.rikkeijb.renti.identity_service.common.iddoc.*;


@Service
public class ProfileService {

    private final UserRepository userRepository;

    public ProfileService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(Long userId) {
        return ProfileResponse.from(findUser(userId));
    }

    @Transactional
    public ProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = findUser(userId);
        IdDocument idDocument = normalizeIdDocument(request);
        if (idDocument != null && userRepository.existsByIdDocumentTypeAndIdDocumentCountryAndIdDocumentNumberAndIdNot(
                idDocument.type(), idDocument.country(), idDocument.number(), userId)) {
            throw new BusinessException(HttpStatus.CONFLICT, "ID_DOCUMENT_ALREADY_USED",
                    "Giấy tờ này đã được dùng cho một tài khoản khác");
        }
        user.updateProfile(request.fullName().strip(), blankToNull(request.phone()),
                blankToNull(request.avatarUrl()), idDocument);
        return ProfileResponse.from(user);
    }

    private static IdDocument normalizeIdDocument(UpdateProfileRequest request) {
        try {
            return IdDocuments.normalize(request.idDocumentType(), request.idDocumentNumber(),
                    request.idDocumentCountry()).orElse(null);
        } catch (InvalidIdDocumentException ex) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_ID_DOCUMENT", ex.getMessage());
        }
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND",
                        "Không tìm thấy người dùng"));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}