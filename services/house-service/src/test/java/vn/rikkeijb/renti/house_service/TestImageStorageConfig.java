package vn.rikkeijb.renti.house_service;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import vn.rikkeijb.renti.house_service.storage.FakeImageStorage;

/** Test không gọi Cloudinary thật: không cần mạng, không tốn hạn mức */
@TestConfiguration(proxyBeanMethods = false)
public class TestImageStorageConfig {

    @Bean
    @Primary
    FakeImageStorage fakeImageStorage() {
        return new FakeImageStorage();
    }
}