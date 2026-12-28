package vn.rikkeijb.renti.identity_service.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import vn.rikkeijb.renti.identity_service.entity.Role;
import vn.rikkeijb.renti.identity_service.entity.User;
import vn.rikkeijb.renti.identity_service.entity.UserStatus;
import vn.rikkeijb.renti.identity_service.repository.UserRepository;
import vn.rikkeijb.renti.identity_service.IntegrationTest;

@IntegrationTest
class SessionControllerTest {

    private static final String PASSWORD = "matkhau123";

    @Autowired
    MockMvc mvc;

    @Autowired
    UserRepository users;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Test
    void loginIssuesJwtSignedWithPublishedKey() throws Exception {
        User user = createUser(UserStatus.ACTIVE);

        String body = mvc.perform(login(user.getEmail(), PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.user.id").value(String.valueOf(user.getId())))
                .andExpect(jsonPath("$.data.user.role").value("LANDLORD"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String accessToken = JsonPath.read(body, "$.data.accessToken");

        String jwks = mvc.perform(get("/.well-known/jwks.json"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        RSAKey publishedKey = JWKSet.parse(jwks).getKeys().getFirst().toRSAKey();
        assertThat(publishedKey.isPrivate()).isFalse(); // JWKS không được lộ khóa bí mật

        Jwt jwt = NimbusJwtDecoder.withPublicKey(publishedKey.toRSAPublicKey()).build().decode(accessToken);
        assertThat(jwt.getSubject()).isEqualTo(String.valueOf(user.getId()));
        assertThat(jwt.getClaimAsString("role")).isEqualTo("LANDLORD");
        assertThat(jwt.getHeaders()).containsEntry("kid", publishedKey.getKeyID());
    }

    @Test
    void refreshThenLogoutRevokesSession() throws Exception {
        User user = createUser(UserStatus.ACTIVE);
        String body = mvc.perform(login(user.getEmail(), PASSWORD))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String refreshToken = JsonPath.read(body, "$.data.refreshToken");
        String tokenJson = "{\"refreshToken\":\"%s\"}".formatted(refreshToken);

        mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON).content(tokenJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isString())
                .andExpect(jsonPath("$.data.refreshToken").value(refreshToken));

        mvc.perform(post("/api/v1/auth/logout").contentType(MediaType.APPLICATION_JSON).content(tokenJson))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON).content(tokenJson))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
    }

    @Test
    void unknownEmailAndWrongPasswordReturnDifferentErrors() throws Exception {
        User user = createUser(UserStatus.ACTIVE);

        String wrongPassword = mvc.perform(login(user.getEmail(), "sai-mat-khau"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("WRONG_PASSWORD"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String notFound = mvc.perform(login("khongco" + System.nanoTime() + "@demo.vn", PASSWORD))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_FOUND"))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertThat((String) JsonPath.read(wrongPassword, "$.message"))
                .isNotEqualTo(JsonPath.read(notFound, "$.message"));
    }

    @Test
    void unverifiedAccountCannotLogIn() throws Exception {
        User user = createUser(UserStatus.UNVERIFIED);

        mvc.perform(login(user.getEmail(), PASSWORD))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("EMAIL_NOT_VERIFIED"));
    }

    private User createUser(UserStatus status) {
        User user = new User("user" + System.nanoTime() + "@demo.vn", passwordEncoder.encode(PASSWORD),
                "Nguyễn Văn An", Role.LANDLORD);
        user.setStatus(status);
        return users.save(user);
    }

    private static org.springframework.test.web.servlet.RequestBuilder login(String email, String password) {
        return post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password));
    }
}