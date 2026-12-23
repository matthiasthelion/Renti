package vn.rikkeijb.renti.identity_service.config;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import java.security.KeyPair;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import vn.rikkeijb.renti.identity_service.common.security.RsaKeys;

@Slf4j
@Configuration(proxyBeanMethods = false)
public class JwtConfig {

    /** Khóa ký JWT, kèm kid (thumbprint của khóa công khai) để Gateway chọn đúng khóa trong JWKS */
    @Bean
    public RSAKey jwtSigningKey(@Value("${app.jwt.private-key}") String privateKeyBase64) throws JOSEException {
        KeyPair keyPair;
        if (privateKeyBase64 == null || privateKeyBase64.isBlank()) {
            log.warn("Chưa cấu hình IDENTITY_JWT_PRIVATE_KEY: đang dùng khóa RSA tạm. "
                    + "Mọi token sẽ mất hiệu lực khi service khởi động lại. Không dùng cách này khi triển khai.");
            keyPair = RsaKeys.generate();
        } else {
            keyPair = RsaKeys.fromBase64Pem(privateKeyBase64);
        }

        return new RSAKey.Builder((RSAPublicKey) keyPair.getPublic())
                .privateKey((RSAPrivateKey) keyPair.getPrivate())
                .keyUse(KeyUse.SIGNATURE)
                .algorithm(JWSAlgorithm.RS256)
                .keyIDFromThumbprint()
                .build();
    }

    @Bean
    public JwtEncoder jwtEncoder(RSAKey jwtSigningKey) {
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(jwtSigningKey)));
    }
}