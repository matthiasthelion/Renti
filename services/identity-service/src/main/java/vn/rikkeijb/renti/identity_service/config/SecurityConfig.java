package vn.rikkeijb.renti.identity_service.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import vn.rikkeijb.renti.common.security.RentiSecurity;
//import vn.rikkeijb.renti.identity_service.common.security.GatewayUserFilter; - class này bị xóa và được thay thế bằng thư viện mới

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return RentiSecurity.configure(http)
                .authorizeHttpRequests(auth -> {
                    // Luật riêng của identity-service, đặt trước luật chung
                    auth.requestMatchers("/api/v1/auth/**", "/.well-known/jwks.json").permitAll();
                    RentiSecurity.defaultRules().customize(auth);
                })
                .build();
    }
}