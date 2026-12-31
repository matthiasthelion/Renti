package vn.rikkeijb.renti.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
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
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Mỗi service có một service giả riêng, trả về tên của nó: kiểm tra từng đường dẫn tới đúng service,
 * giữ nguyên đường dẫn đầy đủ và query string.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.rate-limit.login.capacity=2")
class GatewayRoutingTest {

    private static final RSAKey SIGNING_KEY = newKey();
    private static final AtomicInteger BACKEND_HITS = new AtomicInteger();
    private static final Map<String, HttpServer> BACKENDS = startBackends(
            List.of("identity", "house", "contract", "payment", "notification"));

    private final HttpClient http = HttpClient.newHttpClient();

    @LocalServerPort
    int port;

    @DynamicPropertySource
    static void backendUrls(DynamicPropertyRegistry registry) {
        BACKENDS.forEach((name, server) -> registry.add(name.toUpperCase() + "_SERVICE_URL",
                () -> "http://localhost:" + server.getAddress().getPort()));
    }

    @AfterAll
    static void stopBackends() {
        BACKENDS.values().forEach(server -> server.stop(0));
    }

    @ParameterizedTest(name = "{0} {1} → {3}")
    @CsvSource({
            "POST,  /api/v1/auth/login,                       ,         identity",
            "GET,   /api/v1/me/profile,                       TENANT,   identity",
            "GET,   /api/v1/admin/users,                      ADMIN,    identity",
            "GET,   /api/v1/rooms,                            ,         house",
            "GET,   /api/v1/rooms/123,                        ,         house",
            "POST,  /api/v1/appointments,                     TENANT,   house",
            "GET,   /api/v1/me/appointments,                  TENANT,   house",
            "GET,   /api/v1/landlord/boarding-houses,         LANDLORD, house",
            "GET,   /api/v1/landlord/rooms/5,                 LANDLORD, house",
            "PATCH, /api/v1/landlord/appointments/7,          LANDLORD, house",
            "GET,   /api/v1/admin/listings,                   ADMIN,    house",
            "GET,   /api/v1/admin/amenities,                  ADMIN,    house",
            "GET,   /api/v1/contracts/9/pdf,                  TENANT,   contract",
            "GET,   /api/v1/me/contracts,                     TENANT,   contract",
            "POST,  /api/v1/landlord/contracts,               LANDLORD, contract",
            "GET,   /api/v1/invoices/3/qr,                    TENANT,   payment",
            "GET,   /api/v1/me/invoices,                      TENANT,   payment",
            "POST,  /api/v1/landlord/meter-readings,          LANDLORD, payment",
            "PATCH, /api/v1/landlord/invoices/3/confirm-paid, LANDLORD, payment",
            "GET,   /api/v1/landlord/reports/revenue,         LANDLORD, payment",
            "PATCH, /api/v1/me/notifications/4/read,          TENANT,   notification",
            "GET,   /api/v1/amenities,                        ,         house",
    })
    void routesEachPathToTheRightService(String method, String path, String role, String expectedService) throws Exception {
        HttpResponse<String> response = send(method, path, role, null);

        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        assertThat(response.body())
                .contains("\"service\":\"" + expectedService + "\"")
                .contains("\"path\":\"" + path + "\"");   // Gateway không cắt tiền tố /api/v1
    }

    @Test
    void queryStringIsForwarded() throws Exception {
        HttpResponse<String> response = send("GET", "/api/v1/rooms?minPrice=1000000&district=Q1", null, null);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"query\":\"minPrice=1000000&district=Q1\"");
    }

    @Test
    void unknownPathIsNotForwardedAnywhere() throws Exception {
        int hitsBefore = BACKEND_HITS.get();

        HttpResponse<String> response = send("GET", "/api/v1/khong-ton-tai", "TENANT", null);

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(BACKEND_HITS.get()).as("không service nào nhận request").isEqualTo(hitsBefore);
    }

    @Test
    void loginRateLimitIsCountedSeparatelyPerClientIp() throws Exception {
        // Sau Nginx, IP thật của người dùng nằm trong X-Forwarded-For (Gateway tin proxy nội bộ)
        assertThat(send("POST", "/api/v1/auth/login", null, "203.0.113.10").statusCode()).isEqualTo(200);
        assertThat(send("POST", "/api/v1/auth/login", null, "203.0.113.10").statusCode()).isEqualTo(200);
        assertThat(send("POST", "/api/v1/auth/login", null, "203.0.113.10").statusCode()).isEqualTo(429);

        assertThat(send("POST", "/api/v1/auth/login", null, "203.0.113.20").statusCode())
                .as("IP khác có giới hạn riêng").isEqualTo(200);
    }

    // ---- Tiện ích ----

    private HttpResponse<String> send(String method, String path, String role, String forwardedFor) throws Exception {
        HttpRequest.BodyPublisher body = "GET".equals(method)
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString("{}");
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, body)
                .header("Content-Type", "application/json");
        if (role != null) {
            builder.header("Authorization", "Bearer " + token(role));
        }
        if (forwardedFor != null) {
            builder.header("X-Forwarded-For", forwardedFor);
        }
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String token(String role) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("renti-identity").subject("1")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600))
                .claim("role", role).build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).keyId(SIGNING_KEY.getKeyID()).build();
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(SIGNING_KEY)))
                .encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private static RSAKey newKey() {
        try {
            return new RSAKeyGenerator(2048).keyID("routing-test-key").generate();
        } catch (JOSEException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /** Mỗi service giả trả về tên của nó, đường dẫn và query nhận được; service identity phục vụ thêm JWKS */
    private static Map<String, HttpServer> startBackends(List<String> names) {
        Map<String, HttpServer> servers = new LinkedHashMap<>();
        try {
            for (String name : names) {
                HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
                if (name.equals("identity")) {
                    server.createContext("/.well-known/jwks.json",
                            exchange -> respond(exchange, new JWKSet(SIGNING_KEY.toPublicJWK()).toString()));
                }
                server.createContext("/", exchange -> {
                    BACKEND_HITS.incrementAndGet();
                    exchange.getRequestBody().readAllBytes();
                    String query = exchange.getRequestURI().getRawQuery();
                    respond(exchange, "{\"service\":\"%s\",\"path\":\"%s\",\"query\":\"%s\"}".formatted(
                            name, exchange.getRequestURI().getPath(), query == null ? "" : query));
                });
                server.start();
                servers.put(name, server);
            }
            return servers;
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
}