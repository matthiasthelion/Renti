package vn.rikkeijb.renti.house_service.storage;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CloudinarySignerTest {

    /** Ví dụ trong tài liệu Cloudinary (authentication_signatures), API secret "abcd" */
    private static Map<String, String> documentedParams() {
        Map<String, String> params = new HashMap<>();
        params.put("timestamp", "1315060510");
        params.put("public_id", "sample_image");
        params.put("eager", "w_400,h_300,c_pad|w_260,h_200,c_crop");
        return params;
    }

    @Test
    void matchesDocumentedExample() {
        assertThat(CloudinarySigner.sign(documentedParams(), "abcd"))
                .isEqualTo("bfd09f95f331f558cbd1320e67aa8d488770583e");
    }

    @Test
    void ignoresFileApiKeyAndResourceType() {
        Map<String, String> params = documentedParams();
        params.put("api_key", "1234");
        params.put("file", "binary");
        params.put("resource_type", "image");

        assertThat(CloudinarySigner.sign(params, "abcd")).isEqualTo("bfd09f95f331f558cbd1320e67aa8d488770583e");
    }
}