package vn.rikkeijb.renti.house_service.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkeijb.renti.house_service.IntegrationTest;
import vn.rikkeijb.renti.house_service.entity.BoardingHouse;
import vn.rikkeijb.renti.house_service.entity.Room;
import vn.rikkeijb.renti.house_service.entity.RoomStatus;
import vn.rikkeijb.renti.house_service.entity.WaterPricing;
import vn.rikkeijb.renti.house_service.repository.BoardingHouseRepository;
import vn.rikkeijb.renti.house_service.repository.RoomRepository;

/** FL-03 + FA-01: chủ trọ gửi tin, Admin duyệt/từ chối, sự kiện listing.reviewed lên RabbitMQ thật */
@IntegrationTest
@Transactional
class ListingWorkflowTest {

    private static final AtomicLong SEQ = new AtomicLong(System.nanoTime());

    @Autowired MockMvc mockMvc;
    @Autowired BoardingHouseRepository houses;
    @Autowired RoomRepository rooms;
    @Autowired EntityManager entityManager;
    @Autowired JdbcTemplate jdbc;
    @Autowired AmqpAdmin amqpAdmin;
    @Autowired RabbitTemplate rabbitTemplate;

    private final long landlord = SEQ.incrementAndGet();
    private final long admin = SEQ.incrementAndGet();

    @Test
    void landlordSubmitsDraftForReview() throws Exception {
        Room room = newRoom(true);

        asLandlord(post(submit(room)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.listingStatus").value("PENDING"))
                .andExpect(jsonPath("$.data.submittedAt").exists());
    }

    @Test
    void submitRequiresImageAndVacantRoom() throws Exception {
        asLandlord(post(submit(newRoom(false))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("LISTING_NEEDS_IMAGE"));

        Room underRepair = newRoom(true);
        underRepair.changeStatus(RoomStatus.MAINTENANCE);
        rooms.saveAndFlush(underRepair);
        asLandlord(post(submit(underRepair)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ROOM_NOT_VACANT"));
    }

    @Test
    void pendingListingCannotBeSubmittedAgain() throws Exception {
        Room room = newRoom(true);
        asLandlord(post(submit(room))).andExpect(status().isOk());

        asLandlord(post(submit(room)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("LISTING_NOT_SUBMITTABLE"));
    }

    @Test
    void adminQueueShowsOldestSubmissionFirst() throws Exception {
        Room older = newRoom(true);
        Room newer = newRoom(true);
        asLandlord(post(submit(newer))).andExpect(status().isOk());
        asLandlord(post(submit(older))).andExpect(status().isOk());
        entityManager.flush();
        jdbc.update("update rooms set submitted_at = '2026-01-01T00:00:00Z' where id = ?", older.getId());
        jdbc.update("update rooms set submitted_at = '2026-01-02T00:00:00Z' where id = ?", newer.getId());
        entityManager.clear();

        String body = asAdmin(get("/api/v1/admin/listings?status=PENDING&size=100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").isNumber())
                .andReturn().getResponse().getContentAsString();
        List<String> ids = JsonPath.read(body, "$.data.content[*].id");
        assertThat(ids.indexOf(String.valueOf(older.getId())))
                .isGreaterThanOrEqualTo(0)
                .isLessThan(ids.indexOf(String.valueOf(newer.getId())));
    }

    @Test
    void adminApprovesListing() throws Exception {
        Room room = submittedRoom();

        asAdmin(post(review(room, "approve")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.room.listingStatus").value("APPROVED"))
                .andExpect(jsonPath("$.data.room.publishedAt").exists())
                .andExpect(jsonPath("$.data.reviewedBy").value(String.valueOf(admin)));
    }

    @Test
    void rejectedListingShowsReasonAndCanBeResubmitted() throws Exception {
        Room room = submittedRoom();

        asAdmin(post(review(room, "reject")), "{\"reason\":\"Ảnh mờ, chụp lại giúp mình nhé\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.room.listingStatus").value("REJECTED"));
        asLandlord(get("/api/v1/landlord/rooms/" + room.getId()))
                .andExpect(jsonPath("$.data.rejectReason").value("Ảnh mờ, chụp lại giúp mình nhé"));

        asLandlord(post(submit(room)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.listingStatus").value("PENDING"))
                .andExpect(jsonPath("$.data.rejectReason").doesNotExist());
    }

    @Test
    void rejectionNeedsMeaningfulReason() throws Exception {
        Room room = submittedRoom();

        asAdmin(post(review(room, "reject")), "{\"reason\":\"\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        asAdmin(post(review(room, "reject")), "{\"reason\":\"không ổn\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void onlyPendingListingsCanBeReviewed() throws Exception {
        asAdmin(post(review(newRoom(true), "approve")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("LISTING_NOT_PENDING"));
    }

    @Test
    void landlordCannotUseAdminApi() throws Exception {
        asLandlord(post(review(submittedRoom(), "approve")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void editingApprovedListingSendsItBackForReview() throws Exception {
        Room room = submittedRoom();
        asAdmin(post(review(room, "approve"))).andExpect(status().isOk());

        asLandlord(put("/api/v1/landlord/rooms/" + room.getId()), """
                {"roomNumber":"%s","title":"Đổi tiêu đề sau khi được duyệt","areaM2":18.5,
                 "price":3000000,"deposit":1000000,"maxOccupants":2,"amenityIds":[]}
                """.formatted(room.getRoomNumber()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.listingStatus").value("PENDING"));
    }

    @Test
    void landlordCanWithdrawApprovedListing() throws Exception {
        Room room = submittedRoom();
        asAdmin(post(review(room, "approve"))).andExpect(status().isOk());

        asLandlord(post("/api/v1/landlord/rooms/" + room.getId() + "/withdraw"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.listingStatus").value("DRAFT"))
                .andExpect(jsonPath("$.data.publishedAt").doesNotExist());
    }

    @Test
    void approvalPublishesListingReviewedAfterCommit() throws Exception {
        Queue queue = amqpAdmin.declareQueue();   // hàng đợi tạm, tự xóa khi test xong
        amqpAdmin.declareExchange(new TopicExchange("boarding.events"));
        amqpAdmin.declareBinding(new Binding(queue.getName(), Binding.DestinationType.QUEUE,
                "boarding.events", "listing.reviewed", null));
        Room room = submittedRoom();

        asAdmin(post(review(room, "approve"))).andExpect(status().isOk());
        assertThat(rabbitTemplate.receive(queue.getName())).as("chưa commit thì chưa gửi").isNull();

        TestTransaction.flagForCommit();
        TestTransaction.end();

        Message message = rabbitTemplate.receive(queue.getName(), 5_000);
        assertThat(message).isNotNull();
        assertThat(message.getMessageProperties().getReceivedRoutingKey()).isEqualTo("listing.reviewed");
        String json = new String(message.getBody(), StandardCharsets.UTF_8);
        assertThat(json)
                .contains("\"roomId\":\"" + room.getId() + "\"")
                .contains("\"landlordId\":\"" + landlord + "\"")
                .contains("\"decision\":\"APPROVED\"");
    }

    // ---- Tiện ích ----

    private Room newRoom(boolean withImage) {
        BoardingHouse house = houses.save(new BoardingHouse(landlord, "Khu trọ test", "12 Đường số 6", "79", "26734",
                10.87, 106.80, 3_500, 20_000, WaterPricing.PER_M3, 100_000));
        Room room = new Room(house, "P" + SEQ.incrementAndGet() % 100_000, "Phòng có ban công",
                new BigDecimal("18.5"), 2_500_000, 1_000_000, 2, null);
        if (withImage) {
            room.addImage("https://res.cloudinary.com/test/image/upload/a.png", "renti/rooms/test/a");
        }
        return rooms.saveAndFlush(room);
    }

    private Room submittedRoom() throws Exception {
        Room room = newRoom(true);
        asLandlord(post(submit(room))).andExpect(status().isOk());
        return room;
    }

    private static String submit(Room room) {
        return "/api/v1/landlord/rooms/" + room.getId() + "/submit";
    }

    private static String review(Room room, String action) {
        return "/api/v1/admin/listings/" + room.getId() + "/" + action;
    }

    private ResultActions asLandlord(AbstractMockHttpServletRequestBuilder<?> request) throws Exception {
        return asLandlord(request, null);
    }

    private ResultActions asLandlord(AbstractMockHttpServletRequestBuilder<?> request, String json) throws Exception {
        return send(request, landlord, "LANDLORD", json);
    }

    private ResultActions asAdmin(AbstractMockHttpServletRequestBuilder<?> request) throws Exception {
        return asAdmin(request, null);
    }

    private ResultActions asAdmin(AbstractMockHttpServletRequestBuilder<?> request, String json) throws Exception {
        return send(request, admin, "ADMIN", json);
    }

    private ResultActions send(AbstractMockHttpServletRequestBuilder<?> request, long userId, String role, String json)
            throws Exception {
        request.header("X-User-Id", String.valueOf(userId)).header("X-User-Role", role);
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request);
    }
}