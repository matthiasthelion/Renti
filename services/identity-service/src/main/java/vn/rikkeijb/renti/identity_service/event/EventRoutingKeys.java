package vn.rikkeijb.renti.identity_service.event;

/** Routing key của các sự kiện identity-service gửi đi (tài liệu mục 5.2) */
public final class EventRoutingKeys {

    public static final String USER_REGISTERED = "user.registered";
    public static final String USER_VERIFICATION_RESENT = "user.verification_resent";
    public static final String PASSWORD_RESET_REQUESTED = "user.password_reset_requested";

    private EventRoutingKeys() {
    }
}