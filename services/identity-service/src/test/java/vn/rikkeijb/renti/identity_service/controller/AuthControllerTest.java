package vn.rikkeijb.renti.identity_service.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import vn.rikkeijb.renti.identity_service.TestcontainersConfiguration;
import vn.rikkeijb.renti.identity_service.common.event.OutboundEvent;
import vn.rikkeijb.renti.identity_service.entity.User;
import vn.rikkeijb.renti.identity_service.entity.UserStatus;
import vn.rikkeijb.renti.identity_service.event.EmailVerificationRequestedEvent;
import vn.rikkeijb.renti.identity_service.repository.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@RecordApplicationEvents
class AuthControllerTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ApplicationEvents events;

    @Autowired
    UserRepository users;

    @Test
    void registerThenVerifyActivatesAccount() throws Exception {
        String email = uniqueEmail();

        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(registerJson(email)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").isString()) // Snowflake ID dạng chuỗi
                .andExpect(jsonPath("$.data.status").value("UNVERIFIED"));

        String token = events.stream(OutboundEvent.class)
                .map(OutboundEvent::payload)
                .map(EmailVerificationRequestedEvent.class::cast)
                .filter(event -> event.email().equals(email))
                .findFirst().orElseThrow()
                .verificationToken();

        mvc.perform(post("/api/v1/auth/verify-email").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"%s\"}".formatted(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        assertThat(users.findByEmail(email)).get().extracting(User::getStatus).isEqualTo(UserStatus.ACTIVE);
    }

    @Test
    void registerWithInvalidDataReturnsFieldErrors() throws Exception {
        String body = """
                {"fullName":"","email":"khong-phai-email","phone":"123","password":"ngan","role":"TENANT"}
                """;

        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors.fullName").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.phone").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void registerWithExistingEmailReturnsConflict() throws Exception {
        String email = uniqueEmail();
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(registerJson(email)))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(email.toUpperCase())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_EXISTS"));
    }

    @Test
    void verifyWithUnknownTokenReturnsBadRequest() throws Exception {
        mvc.perform(post("/api/v1/auth/verify-email").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"khong-ton-tai\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_VERIFICATION_TOKEN"));
    }

    private static String uniqueEmail() {
        return "user" + System.nanoTime() + "@demo.vn";
    }

    private static String registerJson(String email) {
        return """
                {"fullName":"Nguyễn Văn An","email":"%s","phone":"0912345678","password":"matkhau123","role":"TENANT"}
                """.formatted(email);
    }
}