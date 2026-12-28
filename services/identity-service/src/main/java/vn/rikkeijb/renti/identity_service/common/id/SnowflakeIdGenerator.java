package vn.rikkeijb.renti.identity_service.common.id;

import java.util.EnumSet;
import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.generator.BeforeExecutionGenerator;
import org.hibernate.generator.EventType;
import org.hibernate.generator.EventTypeSets;

/**
 * Hibernate gọi lớp này để gán Snowflake ID cho entity ngay trước khi INSERT.
 * Worker id do {@link SnowflakeConfig} đặt lúc ứng dụng khởi động, từ cấu hình snowflake.worker-id.
 */
public class SnowflakeIdGenerator implements BeforeExecutionGenerator {

    /** Một bộ sinh cho cả tiến trình, để không có hai ID trùng nhau trong cùng một mili giây */
    private static volatile Snowflake snowflake;
    private static long configuredWorkerId = -1;

    /** Gọi từ SnowflakeConfig khi khởi động, hoặc từ test. Gọi lại với cùng worker id thì bỏ qua. */
    public static synchronized void init(long workerId) {
        if (snowflake != null) {
            if (configuredWorkerId == workerId) {
                return;
            }
            throw new IllegalStateException("Snowflake đã khởi tạo với worker id " + configuredWorkerId + ", không đổi sang " + workerId);
        }
        snowflake = new Snowflake(workerId);
        configuredWorkerId = workerId;
    }

    /** Dùng khi cần ID ngoài entity, ví dụ eventId của sự kiện RabbitMQ */
    public static long nextId() {
        Snowflake current = snowflake;
        if (current == null) {
            throw new IllegalStateException("Snowflake chưa được khởi tạo: kiểm tra cấu hình snowflake.worker-id");
        }
        return current.nextId();
    }

    @Override
    public Object generate(SharedSessionContractImplementor session, Object owner, Object currentValue, EventType eventType) {
        return nextId();
    }

    @Override
    public EnumSet<EventType> getEventTypes() {
        return EventTypeSets.INSERT_ONLY;
    }
}