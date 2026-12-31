package vn.rikkeijb.renti.house_service.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import vn.rikkeijb.renti.common.security.RentiSecurity;
import org.springframework.http.HttpMethod;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return RentiSecurity.configure(http)
                .authorizeHttpRequests(auth -> {
                    // Danh mục tiện ích công khai, đặt trước luật chung
                    auth.requestMatchers(HttpMethod.GET, "/api/v1/amenities/**").permitAll();
                    RentiSecurity.defaultRules().customize(auth);
                })
                .build();
    }
}