package vn.rikkeijb.renti.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.rate-limit.login.capacity=3")
class GatewaySecurityTest {

    private static final String ISSUER = "renti-identity";
    private static final RSAKey SIGNING_KEY = newKey("test-key");
    private static final HttpServer BACKEND = startBackend();

    private final HttpClient http = HttpClient.newHttpClient();

    @LocalServerPort
    int port;

    /** Mọi service (và JWKS) đều trỏ về service giả */
    @DynamicPropertySource
    static void backendUrls(DynamicPropertyRegistry registry) {
        String url = "http://localhost:" + BACKEND.getAddress().getPort();
        for (String name : List.of("IDENTITY_SERVICE_URL", "HOUSE_SERVICE_URL", "CONTRACT_SERVICE_URL",
                "PAYMENT_SERVICE_URL", "NOTIFICATION_SERVICE_URL")) {
            registry.add(name, () -> url);
        }
    }

    @AfterAll
    static void stopBackend() {
        BACKEND.stop(0);
    }

    @Test
    void publicRoomListingIsForwardedWithoutUserHeaders() throws Exception {
        HttpResponse<String> response = get("/api/v1/rooms?minPrice=1000000");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"path\":\"/api/v1/rooms\"").contains("\"userId\":\"\"");
    }

    @Test
    void protectedRouteWithoutTokenReturns401() throws Exception {
        HttpResponse<String> response = get("/api/v1/me/invoices");

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.body()).contains("\"code\":\"UNAUTHORIZED\"");
    }

    @Test
    void validTokenForwardsUserHeadersAndIgnoresSpoofedOnes() throws Exception {
        String token = token(SIGNING_KEY, "123", "TENANT", ISSUER, Instant.now(), Instant.now().plusSeconds(600));

        HttpResponse<String> response = get("/api/v1/me/invoices",
                "Authorization", "Bearer " + token,
                "X-User-Id", "999",          // Client tự gửi để giả danh: phải bị thay
                "X-User-Role", "ADMIN");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"userId\":\"123\"").contains("\"role\":\"TENANT\"");
    }

    @Test
    void routesAreRestrictedByRole() throws Exception {
        String tenant = token(SIGNING_KEY, "1", "TENANT", ISSUER, Instant.now(), Instant.now().plusSeconds(600));
        String landlord = token(SIGNING_KEY, "2", "LANDLORD", ISSUER, Instant.now(), Instant.now().plusSeconds(600));

        assertThat(get("/api/v1/landlord/rooms", "Authorization", "Bearer " + tenant).statusCode()).isEqualTo(403);
        assertThat(get("/api/v1/landlord/rooms", "Authorization", "Bearer " + landlord).statusCode()).isEqualTo(200);
        assertThat(get("/api/v1/admin/users", "Authorization", "Bearer " + landlord).statusCode()).isEqualTo(403);
    }

    @Test
    void invalidTokensAreRejected() throws Exception {
        RSAKey otherKey = newKey("test-key"); // Cùng kid nhưng khóa khác: chữ ký không khớp
        String forged = token(otherKey, "1", "ADMIN", ISSUER, Instant.now(), Instant.now().plusSeconds(600));
        String expired = token(SIGNING_KEY, "1", "TENANT", ISSUER,
                Instant.now().minus(Duration.ofHours(2)), Instant.now().minus(Duration.ofHours(1)));
        String wrongIssuer = token(SIGNING_KEY, "1", "TENANT", "someone-else", Instant.now(), Instant.now().plusSeconds(600));

        assertThat(get("/api/v1/me/invoices", "Authorization", "Bearer " + forged).statusCode()).isEqualTo(401);
        assertThat(get("/api/v1/me/invoices", "Authorization", "Bearer " + expired).statusCode()).isEqualTo(401);
        assertThat(get("/api/v1/me/invoices", "Authorization", "Bearer " + wrongIssuer).statusCode()).isEqualTo(401);
    }

    @Test
    void internalApisAreNeverExposed() throws Exception {
        String admin = token(SIGNING_KEY, "1", "ADMIN", ISSUER, Instant.now(), Instant.now().plusSeconds(600));

        assertThat(get("/api/v1/internal/rooms/1", "Authorization", "Bearer " + admin).statusCode()).isEqualTo(403);
    }

    @Test
    void loginIsRateLimitedPerIp() throws Exception {
        for (int i = 0; i < 3; i++) {
            assertThat(postJson("/api/v1/auth/login", "{}").statusCode()).isEqualTo(200);
        }

        HttpResponse<String> blocked = postJson("/api/v1/auth/login", "{}");

        assertThat(blocked.statusCode()).isEqualTo(429);
        assertThat(blocked.headers().firstValue("Retry-After")).isPresent();
        assertThat(blocked.body()).contains("\"code\":\"TOO_MANY_REQUESTS\"");
    }

    @Test
    void corsPreflightFromFrontendIsAllowed() throws Exception {
        HttpRequest preflight = HttpRequest.newBuilder(uri("/api/v1/rooms"))
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
                .header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "GET")
                .build();

        HttpResponse<String> response = http.send(preflight, HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Access-Control-Allow-Origin")).contains("http://localhost:5173");
    }

    // ---- Tiện ích ----

    private HttpResponse<String> get(String path, String... headers) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri(path)).GET();
        if (headers.length > 0) {
            builder.headers(headers);
        }
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> postJson(String path, String json) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private static String token(RSAKey key, String subject, String role, String issuer, Instant issuedAt, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer).subject(subject).issuedAt(issuedAt).expiresAt(expiresAt).claim("role", role).build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).keyId(key.getKeyID()).build();
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)))
                .encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private static RSAKey newKey(String keyId) {
        try {
            return new RSAKeyGenerator(2048).keyID(keyId).generate();
        } catch (JOSEException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /** Service giả: phục vụ JWKS, và trả lại method, path, X-User-Id, X-User-Role nó nhận được */
    private static HttpServer startBackend() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/.well-known/jwks.json",
                    exchange -> respond(exchange, new JWKSet(SIGNING_KEY.toPublicJWK()).toString()));
            server.createContext("/", exchange -> {
                exchange.getRequestBody().readAllBytes();
                Headers headers = exchange.getRequestHeaders();
                respond(exchange, "{\"method\":\"%s\",\"path\":\"%s\",\"userId\":\"%s\",\"role\":\"%s\"}".formatted(
                        exchange.getRequestMethod(), exchange.getRequestURI().getPath(),
                        valueOrEmpty(headers.getFirst("X-User-Id")), valueOrEmpty(headers.getFirst("X-User-Role"))));
            });
            server.start();
            return server;
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private static void respond(HttpExchange exchange, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }
}