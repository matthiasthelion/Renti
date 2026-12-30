package vn.rikkeijb.renti.house_service.common.image;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ImageFormatTest {

    @Test
    void detectsJpegPngAndWebp() {
        assertThat(ImageFormat.detect(new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0})).contains(ImageFormat.JPEG);
        assertThat(ImageFormat.detect(new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A})).contains(ImageFormat.PNG);
        assertThat(ImageFormat.detect(new byte[] {'R', 'I', 'F', 'F', 1, 0, 0, 0, 'W', 'E', 'B', 'P'})).contains(ImageFormat.WEBP);
    }

    @Test
    void rejectsOtherFormatsAndRenamedExecutables() {
        assertThat(ImageFormat.detect(new byte[] {'G', 'I', 'F', '8', '9', 'a'})).isEmpty();
        assertThat(ImageFormat.detect(new byte[] {'M', 'Z', (byte) 0x90, 0})).isEmpty();   // file .exe
    }

    @Test
    void rejectsEmptyOrTruncatedFiles() {
        assertThat(ImageFormat.detect(new byte[0])).isEmpty();
        assertThat(ImageFormat.detect(new byte[] {(byte) 0xFF})).isEmpty();
        assertThat(ImageFormat.detect(null)).isEmpty();
    }
}