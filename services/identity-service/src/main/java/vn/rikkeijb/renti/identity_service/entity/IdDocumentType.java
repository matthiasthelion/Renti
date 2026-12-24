package vn.rikkeijb.renti.identity_service.entity;

import java.util.regex.Pattern;

/**
 * Các loại giấy tờ tùy thân được chấp nhận. fixedCountry khác null: giấy tờ do Việt Nam cấp,
 * quốc gia cấp luôn là VN; bằng null: người dùng phải chọn quốc gia cấp.
 */
public enum IdDocumentType {

    VN_CITIZEN_ID("Căn cước công dân",
            "^\\d{12}$", "Số căn cước phải gồm 12 chữ số", "VN"),
    VN_DRIVING_LICENSE_PET("Giấy phép lái xe Việt Nam (thẻ PET)",
            "^\\d{12}$", "Số giấy phép lái xe thẻ PET phải gồm 12 chữ số", "VN"),
    VN_DRIVING_LICENSE_PAPER("Giấy phép lái xe Việt Nam (bìa giấy)",
            "^[A-Z0-9]{6,15}$", "Số giấy phép lái xe bìa giấy gồm 6 đến 15 chữ cái hoặc chữ số", "VN"),
    VN_PASSPORT("Hộ chiếu Việt Nam",
            "^[A-Z]\\d{7}$", "Số hộ chiếu Việt Nam gồm 1 chữ cái và 7 chữ số, ví dụ C1234567", "VN"),
    INTERNATIONAL_DRIVING_PERMIT("Giấy phép lái xe quốc tế",
            "^[A-Z0-9-]{5,20}$", "Số giấy phép lái xe quốc tế gồm 5 đến 20 chữ cái, chữ số hoặc dấu gạch ngang", null),
    FOREIGN_PASSPORT("Hộ chiếu nước ngoài",
            "^[A-Z0-9]{5,20}$", "Số hộ chiếu gồm 5 đến 20 chữ cái hoặc chữ số", null);

    private final String displayName;
    private final Pattern numberPattern;
    private final String numberMessage;
    private final String fixedCountry;

    IdDocumentType(String displayName, String numberPattern, String numberMessage, String fixedCountry) {
        this.displayName = displayName;
        this.numberPattern = Pattern.compile(numberPattern);
        this.numberMessage = numberMessage;
        this.fixedCountry = fixedCountry;
    }

    public String displayName() { return displayName; }
    public Pattern numberPattern() { return numberPattern; }
    public String numberMessage() { return numberMessage; }
    public String fixedCountry() { return fixedCountry; }
}