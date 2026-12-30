package vn.rikkeijb.renti.house_service.service;

import java.time.Clock;
import java.time.Instant;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkeijb.renti.house_service.common.api.PageResponse;
import vn.rikkeijb.renti.house_service.common.event.OutboundEvent;
import vn.rikkeijb.renti.house_service.common.exception.BusinessException;
import vn.rikkeijb.renti.house_service.common.id.SnowflakeIdGenerator;
import vn.rikkeijb.renti.house_service.dto.listing.ListingDetail;
import vn.rikkeijb.renti.house_service.dto.listing.ListingSummary;
import vn.rikkeijb.renti.house_service.entity.ListingStatus;
import vn.rikkeijb.renti.house_service.entity.Room;
import vn.rikkeijb.renti.house_service.event.HouseEventRoutingKeys;
import vn.rikkeijb.renti.house_service.event.ListingReviewedEvent;
import vn.rikkeijb.renti.house_service.repository.RoomRepository;

/** FA-01: Admin kiểm duyệt tin đăng */
@Service
public class ListingReviewService {

    private final RoomRepository roomRepository;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public ListingReviewService(RoomRepository roomRepository, ApplicationEventPublisher events, Clock clock) {
        this.roomRepository = roomRepository;
        this.events = events;
        this.clock = clock;
    }

    /** Tin chờ duyệt: gửi sớm nhất lên trước. Các trạng thái khác: duyệt gần nhất lên trước */
    @Transactional(readOnly = true)
    public PageResponse<ListingSummary> list(ListingStatus status, int page, int size) {
        Sort sort = status == ListingStatus.PENDING
                ? Sort.by("submittedAt").ascending()
                : Sort.by("reviewedAt").descending();
        PageRequest request = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100), sort);
        return PageResponse.from(roomRepository.findByListingStatus(status, request).map(ListingSummary::from));
    }

    @Transactional(readOnly = true)
    public ListingDetail get(Long roomId) {
        return ListingDetail.from(roomRepository.findById(roomId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "ROOM_NOT_FOUND", "Không tìm thấy tin đăng")));
    }

    @Transactional
    public ListingDetail approve(Long roomId, Long adminId) {
        Room room = lockPending(roomId);
        Instant now = clock.instant();
        room.approve(adminId, now);
        publishReviewed(room, now, adminId);
        return ListingDetail.from(roomRepository.saveAndFlush(room));
    }

    @Transactional
    public ListingDetail reject(Long roomId, String reason, Long adminId) {
        Room room = lockPending(roomId);
        Instant now = clock.instant();
        room.reject(adminId, reason.strip(), now);
        publishReviewed(room, now, adminId);
        return ListingDetail.from(roomRepository.saveAndFlush(room));
    }

    private Room lockPending(Long roomId) {
        Room room = roomRepository.findByIdForUpdate(roomId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "ROOM_NOT_FOUND", "Không tìm thấy tin đăng"));
        if (room.getListingStatus() != ListingStatus.PENDING) {
            throw new BusinessException(HttpStatus.CONFLICT, "LISTING_NOT_PENDING",
                    "Tin không ở trạng thái chờ duyệt (hiện tại: " + room.getListingStatus() + ")");
        }
        return room;
    }

    /** Ghi nhận ngay, nhưng OutboundEventPublisher chỉ gửi lên RabbitMQ sau khi commit */
    private void publishReviewed(Room room, Instant now, Long adminId) {
        events.publishEvent(new OutboundEvent(HouseEventRoutingKeys.LISTING_REVIEWED, new ListingReviewedEvent(
                String.valueOf(SnowflakeIdGenerator.nextId()), now,
                String.valueOf(room.getId()), String.valueOf(room.getBoardingHouse().getId()),
                String.valueOf(room.getBoardingHouse().getLandlordId()), room.getTitle(),
                room.getListingStatus().name(), room.getRejectReason(), String.valueOf(adminId))));
    }
}