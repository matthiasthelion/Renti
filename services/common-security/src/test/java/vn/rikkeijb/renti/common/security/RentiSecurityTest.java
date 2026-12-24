package vn.rikkeijb.renti.common.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest(classes = RentiSecurityTest.TestApp.class)
@AutoConfigureMockMvc
class RentiSecurityTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void protectedRouteWithoutHeadersReturnsJson401() throws Exception {
        mockMvc.perform(get("/api/v1/me/contracts"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void tenantCannotUseLandlordRoutes() throws Exception {
        mockMvc.perform(get("/api/v1/landlord/contracts").header("X-User-Id", "1").header("X-User-Role", "TENANT"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void landlordReachesControllerAsCurrentUser() throws Exception {
        mockMvc.perform(get("/api/v1/landlord/contracts").header("X-User-Id", "42").header("X-User-Role", "LANDLORD"))
                .andExpect(status().isOk())
                .andExpect(content().string("42:LANDLORD"));
    }

    @Test
    void publicRoomListingNeedsNoHeaders() throws Exception {
        mockMvc.perform(get("/api/v1/rooms/1")).andExpect(status().isOk());
    }

    @Test
    void internalApisAreOpenInsideTheNetwork() throws Exception {
        mockMvc.perform(get("/api/v1/internal/rooms/1")).andExpect(status().isOk());
    }

    @SpringBootApplication
    static class TestApp {

        @Bean
        SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
            return RentiSecurity.configure(http)
                    .authorizeHttpRequests(RentiSecurity.defaultRules())
                    .build();
        }

        @RestController
        static class TestController {

            @GetMapping({"/api/v1/me/contracts", "/api/v1/landlord/contracts"})
            String whoAmI(@AuthenticationPrincipal CurrentUser user) {
                return user.id() + ":" + user.role();
            }

            @GetMapping({"/api/v1/rooms/1", "/api/v1/internal/rooms/1"})
            String open() {
                return "ok";
            }
        }
    }
}