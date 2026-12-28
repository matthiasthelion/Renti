package vn.rikkeijb.renti.identity_service.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import vn.rikkeijb.renti.identity_service.IntegrationTest;

@IntegrationTest
class ProfileControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void withoutGatewayHeadersReturns401() throws Exception {
        mockMvc.perform(get("/api/v1/me/profile"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void malformedUserIdIsTreatedAsAnonymous() throws Exception {
        mockMvc.perform(get("/api/v1/me/profile").header("X-User-Id", "abc").header("X-User-Role", "TENANT"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unknownUserReturns404() throws Exception {
        mockMvc.perform(get("/api/v1/me/profile").header("X-User-Id", "999999").header("X-User-Role", "TENANT"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test
    void invalidPhoneReturns400() throws Exception {
        mockMvc.perform(put("/api/v1/me/profile")
                        .header("X-User-Id", "999999").header("X-User-Role", "TENANT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Nguyễn Văn A\",\"phone\":\"12345\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
}