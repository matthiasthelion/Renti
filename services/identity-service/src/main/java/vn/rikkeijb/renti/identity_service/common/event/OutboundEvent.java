package vn.rikkeijb.renti.identity_service.common.event;

/** Sự kiện cần gửi lên RabbitMQ. Service phát nó trong transaction; publisher chỉ gửi sau khi transaction commit. */
public record OutboundEvent(String routingKey, Object payload) {
}