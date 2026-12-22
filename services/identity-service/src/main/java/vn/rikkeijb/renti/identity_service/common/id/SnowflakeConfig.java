package vn.rikkeijb.renti.identity_service.common.id;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/** Đọc snowflake.worker-id (từ deploy/.env qua application.yml) và khởi tạo bộ sinh ID khi ứng dụng chạy */
@Configuration(proxyBeanMethods = false)
public class SnowflakeConfig {

    public SnowflakeConfig(@Value("${snowflake.worker-id}") long workerId) {
        SnowflakeIdGenerator.init(workerId);
    }
}