package vn.rikkeijb.renti.house_service.storage;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Chữ ký cho Upload API của Cloudinary: các tham số sắp theo tên, nối "tên=giá trị" bằng "&",
 * nối thẳng API secret vào cuối rồi băm SHA-1, lấy chuỗi hex.
 * file, api_key, cloud_name, resource_type không nằm trong chuỗi ký.
 */
public final class CloudinarySigner {

    private static final Set<String> EXCLUDED = Set.of("file", "api_key", "cloud_name", "resource_type", "signature");

    private CloudinarySigner() {
    }

    public static String sign(Map<String, String> params, String apiSecret) {
        String toSign = new TreeMap<>(params).entrySet().stream()
                .filter(e -> !EXCLUDED.contains(e.getKey()) && e.getValue() != null && !e.getValue().isEmpty())
                .map(e -> e.getKey() + "=" + e.getValue())
                .collect(Collectors.joining("&"));
        try {
            byte[] hash = MessageDigest.getInstance("SHA-1").digest((toSign + apiSecret).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("JVM không có SHA-1", ex);
        }
    }
}