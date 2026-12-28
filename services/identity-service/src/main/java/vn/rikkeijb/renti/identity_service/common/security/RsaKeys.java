package vn.rikkeijb.renti.identity_service.common.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PublicKey;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;

/** Đọc khóa RSA ký JWT từ biến môi trường (PEM PKCS#8 đã mã hóa Base64), hoặc sinh khóa tạm khi chạy thử. */
public final class RsaKeys {

    private static final int MIN_KEY_BITS = 2048;

    private RsaKeys() {
    }

    /**
     * @param base64Pem nội dung file PEM ("-----BEGIN PRIVATE KEY-----"…) đã mã hóa Base64 thành một dòng
     * @return cặp khóa; khóa công khai được tính lại từ khóa bí mật nên chỉ cần cấu hình một biến
     */
    public static KeyPair fromBase64Pem(String base64Pem) {
        String pem;
        try {
            pem = new String(Base64.getMimeDecoder().decode(base64Pem.trim()), StandardCharsets.US_ASCII);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("IDENTITY_JWT_PRIVATE_KEY không phải chuỗi Base64 hợp lệ", ex);
        }
        if (pem.contains("BEGIN RSA PRIVATE KEY")) {
            throw new IllegalStateException("Khóa đang ở dạng PKCS#1. Hãy tạo bằng \"openssl genpkey\" "
                    + "(dạng PKCS#8, dòng đầu là -----BEGIN PRIVATE KEY-----)");
        }
        if (!pem.contains("BEGIN PRIVATE KEY")) {
            throw new IllegalStateException("IDENTITY_JWT_PRIVATE_KEY không phải khóa PEM PKCS#8 đã mã hóa Base64");
        }

        String body = pem.replaceAll("-----(BEGIN|END) PRIVATE KEY-----", "").replaceAll("\\s", "");
        try {
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            RSAPrivateCrtKey privateKey = (RSAPrivateCrtKey) keyFactory.generatePrivate(
                    new PKCS8EncodedKeySpec(Base64.getDecoder().decode(body)));
            if (privateKey.getModulus().bitLength() < MIN_KEY_BITS) {
                throw new IllegalStateException("Khóa RSA phải dài ít nhất " + MIN_KEY_BITS + " bit");
            }
            PublicKey publicKey = keyFactory.generatePublic(
                    new RSAPublicKeySpec(privateKey.getModulus(), privateKey.getPublicExponent()));
            return new KeyPair(publicKey, privateKey);
        } catch (GeneralSecurityException | IllegalArgumentException | ClassCastException ex) {
            throw new IllegalStateException("Không đọc được khóa RSA trong IDENTITY_JWT_PRIVATE_KEY", ex);
        }
    }

    /** Khóa tạm cho máy cá nhân: mất khi service khởi động lại, kéo theo mọi token đã cấp hết hiệu lực */
    public static KeyPair generate() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(MIN_KEY_BITS);
            return generator.generateKeyPair();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("JVM không sinh được khóa RSA", ex);
        }
    }
}