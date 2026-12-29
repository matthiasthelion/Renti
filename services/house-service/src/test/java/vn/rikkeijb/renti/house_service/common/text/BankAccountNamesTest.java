package vn.rikkeijb.renti.house_service.common.text;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class BankAccountNamesTest {

    @Test
    void removesDiacriticsAndUppercases() {
        assertThat(BankAccountNames.normalize("Nguyễn Văn Ánh")).isEqualTo("NGUYEN VAN ANH");
        assertThat(BankAccountNames.normalize("ĐẶNG QUỐC HUY")).isEqualTo("DANG QUOC HUY");
        assertThat(BankAccountNames.normalize("Lê Thị Thuỷ")).isEqualTo("LE THI THUY");
        // Chữ có dấu ở dạng tổ hợp (một số bàn phím trên macOS gõ ra dạng này)
        assertThat(BankAccountNames.normalize("Nguye\u0302\u0303n")).isEqualTo("NGUYEN");
    }

    @Test
    void collapsesSpacesAndTreatsBlankAsNull() {
        assertThat(BankAccountNames.normalize("  trần   thị  đào ")).isEqualTo("TRAN THI DAO");
        assertThat(BankAccountNames.normalize("   ")).isNull();
        assertThat(BankAccountNames.normalize(null)).isNull();
    }

    @Test
    void rejectsDigitsAndPunctuation() {
        assertThatThrownBy(() -> BankAccountNames.normalize("Nguyen Van A1")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BankAccountNames.normalize("Công ty ABC.")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BankAccountNames.normalize("Nguyễn-Văn")).isInstanceOf(IllegalArgumentException.class);
    }
}