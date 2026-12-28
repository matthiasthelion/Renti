package vn.rikkeijb.renti.identity_service.common.event;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
public class OutboundEventPublisher {

    private final AmqpTemplate amqpTemplate;
    private final String exchange;

    public OutboundEventPublisher(AmqpTemplate amqpTemplate, @Value("${app.events.exchange}") String exchange) {
        this.amqpTemplate = amqpTemplate;
        this.exchange = exchange;
    }

    /**
     * Chỉ gửi khi dữ liệu đã lưu xong, để không bao giờ báo một việc chưa xảy ra.
     * RabbitMQ lỗi thì ghi log, không làm hỏng request: người dùng có thể yêu cầu gửi lại.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(OutboundEvent event) {
        try {
            amqpTemplate.convertAndSend(exchange, event.routingKey(), event.payload());
        } catch (AmqpException ex) {
            log.error("Không gửi được sự kiện {} lên RabbitMQ", event.routingKey(), ex);
        }
    }
}