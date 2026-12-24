package vn.rikkeijb.renti.identity_service.common.iddoc;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import vn.rikkeijb.renti.identity_service.entity.IdDocumentType;

/** Chuẩn hóa và kiểm tra giấy tờ tùy thân. Không phụ thuộc Spring để test được độc lập. */
public final class IdDocuments {

    private static final Set<String> ISO_COUNTRIES = Locale.getISOCountries(Locale.IsoCountryCode.PART1_ALPHA2);

    private IdDocuments() {
    }

    /**
     * Cả ba trường trống: người dùng không khai giấy tờ (hoặc xóa đi), trả Optional.empty().
     * Có type mà thiếu số, hoặc có số mà thiếu type: lỗi.
     */
    public static Optional<IdDocument> normalize(IdDocumentType type, String number, String country) {
        String cleanNumber = number == null ? "" : number.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
        String cleanCountry = country == null ? "" : country.strip().toUpperCase(Locale.ROOT);

        if (type == null) {
            if (!cleanNumber.isEmpty() || !cleanCountry.isEmpty()) {
                throw new InvalidIdDocumentException("Vui lòng chọn loại giấy tờ tùy thân");
            }
            return Optional.empty();
        }
        if (cleanNumber.isEmpty()) {
            throw new InvalidIdDocumentException("Vui lòng nhập số " + type.displayName().toLowerCase(Locale.ROOT));
        }
        if (!type.numberPattern().matcher(cleanNumber).matches()) {
            throw new InvalidIdDocumentException(type.numberMessage());
        }
        return Optional.of(new IdDocument(type, cleanNumber, resolveCountry(type, cleanCountry)));
    }

    private static String resolveCountry(IdDocumentType type, String country) {
        if (type.fixedCountry() != null) {
            if (!country.isEmpty() && !country.equals(type.fixedCountry())) {
                throw new InvalidIdDocumentException(type.displayName() + " chỉ do Việt Nam cấp");
            }
            return type.fixedCountry();
        }
        if (country.isEmpty()) {
            throw new InvalidIdDocumentException("Vui lòng chọn quốc gia cấp " + type.displayName().toLowerCase(Locale.ROOT));
        }
        if (!ISO_COUNTRIES.contains(country)) {
            throw new InvalidIdDocumentException("Mã quốc gia không hợp lệ, dùng mã 2 chữ cái theo ISO 3166, ví dụ US, KR, JP");
        }
        if (type == IdDocumentType.FOREIGN_PASSPORT && country.equals("VN")) {
            throw new InvalidIdDocumentException("Hộ chiếu do Việt Nam cấp, vui lòng chọn loại \"Hộ chiếu Việt Nam\"");
        }
        return country;
    }
}