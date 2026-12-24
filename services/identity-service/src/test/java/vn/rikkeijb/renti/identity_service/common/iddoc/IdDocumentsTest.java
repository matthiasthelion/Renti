package vn.rikkeijb.renti.identity_service.common.iddoc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static vn.rikkeijb.renti.identity_service.entity.IdDocumentType.FOREIGN_PASSPORT;
import static vn.rikkeijb.renti.identity_service.entity.IdDocumentType.INTERNATIONAL_DRIVING_PERMIT;
import static vn.rikkeijb.renti.identity_service.entity.IdDocumentType.VN_CITIZEN_ID;
import static vn.rikkeijb.renti.identity_service.entity.IdDocumentType.VN_DRIVING_LICENSE_PAPER;
import static vn.rikkeijb.renti.identity_service.entity.IdDocumentType.VN_DRIVING_LICENSE_PET;
import static vn.rikkeijb.renti.identity_service.entity.IdDocumentType.VN_PASSPORT;

import org.junit.jupiter.api.Test;

class IdDocumentsTest {

    @Test
    void allBlankMeansNoDocument() {
        assertThat(IdDocuments.normalize(null, null, null)).isEmpty();
        assertThat(IdDocuments.normalize(null, "  ", "")).isEmpty();
    }

    @Test
    void vietnameseDocumentsAreNormalizedAndAlwaysIssuedByVn() {
        assertThat(IdDocuments.normalize(VN_CITIZEN_ID, "001 234 567 890", null))
                .contains(new IdDocument(VN_CITIZEN_ID, "001234567890", "VN"));
        assertThat(IdDocuments.normalize(VN_DRIVING_LICENSE_PET, "790123456789", "vn"))
                .contains(new IdDocument(VN_DRIVING_LICENSE_PET, "790123456789", "VN"));
        assertThat(IdDocuments.normalize(VN_DRIVING_LICENSE_PAPER, "ab123456", null))
                .contains(new IdDocument(VN_DRIVING_LICENSE_PAPER, "AB123456", "VN"));
        assertThat(IdDocuments.normalize(VN_PASSPORT, "c1234567", null))
                .contains(new IdDocument(VN_PASSPORT, "C1234567", "VN"));
    }

    @Test
    void foreignDocumentsKeepTheirIssuingCountry() {
        assertThat(IdDocuments.normalize(INTERNATIONAL_DRIVING_PERMIT, "ab-12345", "kr"))
                .contains(new IdDocument(INTERNATIONAL_DRIVING_PERMIT, "AB-12345", "KR"));
        assertThat(IdDocuments.normalize(FOREIGN_PASSPORT, "M12345678", "us"))
                .contains(new IdDocument(FOREIGN_PASSPORT, "M12345678", "US"));
    }

    @Test
    void wrongNumberFormatIsRejected() {
        assertThatThrownBy(() -> IdDocuments.normalize(VN_CITIZEN_ID, "12345678901", null))
                .isInstanceOf(InvalidIdDocumentException.class).hasMessageContaining("12 chữ số");
        assertThatThrownBy(() -> IdDocuments.normalize(VN_DRIVING_LICENSE_PET, "AB1234567890", null))
                .isInstanceOf(InvalidIdDocumentException.class);
        assertThatThrownBy(() -> IdDocuments.normalize(VN_PASSPORT, "12345678", null))
                .isInstanceOf(InvalidIdDocumentException.class);
        assertThatThrownBy(() -> IdDocuments.normalize(FOREIGN_PASSPORT, "M1234/567", "US"))
                .isInstanceOf(InvalidIdDocumentException.class);
        assertThatThrownBy(() -> IdDocuments.normalize(VN_CITIZEN_ID, "", null))
                .isInstanceOf(InvalidIdDocumentException.class);
    }

    @Test
    void issuingCountryRulesAreEnforced() {
        assertThatThrownBy(() -> IdDocuments.normalize(VN_CITIZEN_ID, "001234567890", "US"))
                .isInstanceOf(InvalidIdDocumentException.class);
        assertThatThrownBy(() -> IdDocuments.normalize(INTERNATIONAL_DRIVING_PERMIT, "AB12345", null))
                .isInstanceOf(InvalidIdDocumentException.class);
        assertThatThrownBy(() -> IdDocuments.normalize(FOREIGN_PASSPORT, "M1234567", "XX"))
                .isInstanceOf(InvalidIdDocumentException.class);
        assertThatThrownBy(() -> IdDocuments.normalize(FOREIGN_PASSPORT, "C1234567", "VN"))
                .isInstanceOf(InvalidIdDocumentException.class).hasMessageContaining("Hộ chiếu Việt Nam");
    }

    @Test
    void numberWithoutTypeIsRejected() {
        assertThatThrownBy(() -> IdDocuments.normalize(null, "001234567890", null))
                .isInstanceOf(InvalidIdDocumentException.class);
    }
}