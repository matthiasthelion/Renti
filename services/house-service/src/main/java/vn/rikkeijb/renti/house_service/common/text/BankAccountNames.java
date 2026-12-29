package vn.rikkeijb.renti.house_service.common.text;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Tên chủ tài khoản theo cách ngân hàng in và VietQR dùng: chữ in hoa, không dấu, một khoảng trắng giữa các từ.
 * Chủ trọ gõ "Nguyễn Văn Ánh" thì lưu "NGUYEN VAN ANH".
 */
public final class BankAccountNames {

    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern SPACES = Pattern.compile("\\s+");
    private static final Pattern VALID = Pattern.compile("^[A-Z]+( [A-Z]+)*$");

    private BankAccountNames() {
    }

    /** Trả null nếu đầu vào rỗng; ném IllegalArgumentException nếu còn ký tự không phải chữ cái */
    public static String normalize(String input) {
        if (input == null || input.isBlank()) {
            return null;
        }
        // Đ/đ không tách được bằng NFD nên đổi tay trước
        String noD = input.replace('Đ', 'D').replace('đ', 'd');
        String noMarks = COMBINING_MARKS.matcher(Normalizer.normalize(noD, Normalizer.Form.NFD)).replaceAll("");
        String result = SPACES.matcher(noMarks.strip()).replaceAll(" ").toUpperCase(Locale.ROOT);
        if (!VALID.matcher(result).matches()) {
            throw new IllegalArgumentException("Tên chủ tài khoản chỉ gồm chữ cái và khoảng trắng");
        }
        return result;
    }
}