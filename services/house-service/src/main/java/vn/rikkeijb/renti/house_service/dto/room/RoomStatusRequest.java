package vn.rikkeijb.renti.house_service.dto.room;

import jakarta.validation.constraints.NotNull;
import vn.rikkeijb.renti.house_service.entity.RoomStatus;

public record RoomStatusRequest(@NotNull(message = "Chọn trạng thái") RoomStatus status) {
}