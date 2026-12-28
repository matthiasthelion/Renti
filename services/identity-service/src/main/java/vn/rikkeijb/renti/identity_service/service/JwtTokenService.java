package vn.rikkeijb.renti.identity_service.service;

import com.nimbusds.jose.jwk.RSAKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import vn.rikkeijb.renti.identity_service.common.id.SnowflakeIdGenerator;
import vn.rikkeijb.renti.identity_service.entity.User;

/** Cấp access token JWT ký RS256. Gateway kiểm tra chữ ký bằng khóa công khai ở /.well-known/jwks.json */
@Service
public class JwtTokenService {

    private final JwtEncoder jwtEncoder;
    private final RSAKey signingKey;
    private final Clock clock;
    private final String issuer;
    private final Duration accessTokenTtl;

    public JwtTokenService(JwtEncoder jwtEncoder,
                           RSAKey jwtSigningKey,
                           Clock clock,
                           @Value("${app.jwt.issuer}") String issuer,
                           @Value("${app.jwt.access-token-ttl}") Duration accessTokenTtl) {
        this.jwtEncoder = jwtEncoder;
        this.signingKey = jwtSigningKey;
        this.clock = clock;
        this.issuer = issuer;
        this.accessTokenTtl = accessTokenTtl;
    }

    public AccessToken issueAccessToken(User user) {
        Instant now = clock.instant();
        // 1. Nội dung token (payload)
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer(issuer)
            .subject(String.valueOf(user.getId()))
            .issuedAt(now)
            .expiresAt(now.plus(accessTokenTtl))
            .id(String.valueOf(SnowflakeIdGenerator.nextId()))
            .claim("role", user.getRole().name())
            .claim("email", user.getEmail())
            .build();

        // 2. Header: thuật toán RS256 và kid của khóa
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).keyId(signingKey.getKeyID()).build();

        // 3. Ký: ghép header + payload, ký bằng khóa bí mật RSA, trả về chuỗi "header.payload.signature"
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new AccessToken(token, accessTokenTtl.toSeconds());
    }
}