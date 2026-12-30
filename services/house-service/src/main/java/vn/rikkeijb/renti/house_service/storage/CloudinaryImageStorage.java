package vn.rikkeijb.renti.house_service.storage;

import java.time.Clock;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import vn.rikkeijb.renti.house_service.common.exception.BusinessException;

/** Gọi thẳng Upload API của Cloudinary (image/upload, image/destroy) bằng chữ ký SHA-1 */
@Component
public class CloudinaryImageStorage implements ImageStorage {

    private final RestClient restClient;
    private final Clock clock;
    private final String cloudName;
    private final String apiKey;
    private final String apiSecret;

    public CloudinaryImageStorage(Clock clock,
                                  @Value("${app.cloudinary.base-url}") String baseUrl,
                                  @Value("${app.cloudinary.cloud-name}") String cloudName,
                                  @Value("${app.cloudinary.api-key}") String apiKey,
                                  @Value("${app.cloudinary.api-secret}") String apiSecret) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.clock = clock;
        this.cloudName = cloudName;
        this.apiKey = apiKey;
        this.apiSecret = apiSecret;
    }

    @Override
    public StoredImage upload(byte[] content, String filename, String folder) {
        requireConfigured();
        Map<String, String> params = new TreeMap<>();
        params.put("folder", folder);
        params.put("timestamp", String.valueOf(clock.instant().getEpochSecond()));

        MultiValueMap<String, Object> form = signedForm(params);
        form.add("file", new ByteArrayResource(content) {
            @Override
            public String getFilename() {
                return filename;   // multipart cần tên file, nếu không Cloudinary coi như thiếu file
            }
        });
        try {
            Map<?, ?> result = restClient.post().uri("/{cloud}/image/upload", cloudName)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(form)
                    .retrieve()
                    .body(Map.class);
            if (result == null || result.get("secure_url") == null || result.get("public_id") == null) {
                throw new BusinessException(HttpStatus.BAD_GATEWAY, "IMAGE_UPLOAD_FAILED", "Kho ảnh trả về dữ liệu không hợp lệ");
            }
            return new StoredImage(result.get("secure_url").toString(), result.get("public_id").toString());
        } catch (RestClientException ex) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "IMAGE_UPLOAD_FAILED",
                    "Không tải được ảnh lên kho ảnh, vui lòng thử lại");
        }
    }

    @Override
    public void delete(String publicId) {
        requireConfigured();
        Map<String, String> params = new TreeMap<>();
        params.put("public_id", publicId);
        params.put("invalidate", "true");   // xóa luôn bản lưu tạm trên CDN
        params.put("timestamp", String.valueOf(clock.instant().getEpochSecond()));
        restClient.post().uri("/{cloud}/image/destroy", cloudName)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(signedForm(params))
                .retrieve()
                .toBodilessEntity();
    }

    private MultiValueMap<String, Object> signedForm(Map<String, String> params) {
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        params.forEach(form::add);
        form.add("api_key", apiKey);
        form.add("signature", CloudinarySigner.sign(params, apiSecret));
        return form;
    }

    private void requireConfigured() {
        if (cloudName.isBlank() || apiKey.isBlank() || apiSecret.isBlank()) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "IMAGE_STORAGE_NOT_CONFIGURED",
                    "Chưa cấu hình kho ảnh: điền CLOUDINARY_* trong deploy/.env");
        }
    }
}