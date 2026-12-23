package vn.rikkeijb.renti.identity_service.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class RsaKeysTest {

    @Test
    void readsPkcs8KeyAndDerivesMatchingPublicKey() {
        KeyPair original = RsaKeys.generate();
        String pem = "-----BEGIN PRIVATE KEY-----\n"
                + Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII)).encodeToString(original.getPrivate().getEncoded())
                + "\n-----END PRIVATE KEY-----\n";

        KeyPair loaded = RsaKeys.fromBase64Pem(base64(pem));

        assertThat(loaded.getPublic().getEncoded()).isEqualTo(original.getPublic().getEncoded());
    }

    @Test
    void rejectsPkcs1Key() {
        String pem = "-----BEGIN RSA PRIVATE KEY-----\nAAAA\n-----END RSA PRIVATE KEY-----\n";

        assertThatThrownBy(() -> RsaKeys.fromBase64Pem(base64(pem)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("PKCS#1");
    }

    @Test
    void rejectsValueThatIsNotPem() {
        assertThatThrownBy(() -> RsaKeys.fromBase64Pem(base64("hello")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("PKCS#8");
    }

    private static String base64(String text) {
        return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.US_ASCII));
    }
}