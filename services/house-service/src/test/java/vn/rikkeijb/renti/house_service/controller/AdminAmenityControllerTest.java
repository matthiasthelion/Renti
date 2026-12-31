package vn.rikkeijb.renti.house_service.controller;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkeijb.renti.house_service.IntegrationTest;
import vn.rikkeijb.renti.house_service.entity.Amenity;
import vn.rikkeijb.renti.house_service.entity.BoardingHouse;
import vn.rikkeijb.renti.house_service.entity.Room;
import vn.rikkeijb.renti.house_service.entity.WaterPricing;
import vn.rikkeijb.renti.house_service.repository.AmenityRepository;
import vn.rikkeijb.renti.house_service.repository.BoardingHouseRepository;
import vn.rikkeijb.renti.house_service.repository.RoomRepository;

/** FA-04 trên PostgreSQL thật; mỗi test tự rollback */
@IntegrationTest
@Transactional
class AdminAmenityControllerTest {

    private static final String ADMIN_BASE = "/api/v1/admin/amenities";
    private static final AtomicLong SEQ = new AtomicLong(System.nanoTime());

    @Autowired MockMvc mockMvc;
    @Autowired AmenityRepository amenities;
    @Autowired BoardingHouseRepository houses;
    @Autowired RoomRepository rooms;
    @Autowired EntityManager entityManager;

    @Test
    void adminListShowsHowManyRoomsUseEachAmenity() throws Exception {
        Amenity wifi = seeded("Wi-Fi");
        newRoomUsing(wifi);

        String body = asAdmin(get(ADMIN_BASE)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<Integer> counts = JsonPath.read(body, "$.data[?(@.name == 'Wi-Fi')].roomCount");
        org.assertj.core.api.Assertions.assertThat(counts).hasSize(1);
        org.assertj.core.api.Assertions.assertThat(counts.get(0)).isGreaterThanOrEqualTo(1);
    }

    @Test
    void createsAmenityAndRejectsDuplicateNameIgnoringCase() throws Exception {
        String name = "Hồ bơi " + SEQ.incrementAndGet();

        asAdmin(post(ADMIN_BASE), body(name, "pool"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").isString())
                .andExpect(jsonPath("$.data.roomCount").value(0));
        asAdmin(post(ADMIN_BASE), body(name.toUpperCase(), "pool"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("AMENITY_NAME_EXISTS"));
    }

    @Test
    void updatesAmenityButNotToAnotherExistingName() throws Exception {
        String id = create("Sân phơi " + SEQ.incrementAndGet(), "drying-yard");

        asAdmin(put(ADMIN_BASE + "/" + id), body("Sân phơi đồ", "drying-yard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Sân phơi đồ"));
        // Đổi hoa thường của chính nó: không coi là trùng
        asAdmin(put(ADMIN_BASE + "/" + id), body("SÂN PHƠI ĐỒ", "drying-yard"))
                .andExpect(status().isOk());
        asAdmin(put(ADMIN_BASE + "/" + id), body("wi-fi", "wifi"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("AMENITY_NAME_EXISTS"));
    }

    @Test
    void invalidIconKeyIsRejected() throws Exception {
        asAdmin(post(ADMIN_BASE), body("Gác lửng " + SEQ.incrementAndGet(), "Gác Lửng!"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void unusedAmenityCanBeDeleted() throws Exception {
        String name = "Phòng gym " + SEQ.incrementAndGet();
        String id = create(name, "gym");

        asAdmin(delete(ADMIN_BASE + "/" + id)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/amenities"))
                .andExpect(jsonPath("$.data[*].name", not(hasItem(name))));
    }

    @Test
    void amenityUsedByLiveRoomCannotBeDeleted() throws Exception {
        Amenity wifi = seeded("Wi-Fi");
        newRoomUsing(wifi);

        asAdmin(delete(ADMIN_BASE + "/" + wifi.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("AMENITY_IN_USE"));
    }

    @Test
    void amenityUsedOnlyByDeletedRoomsCanBeDeleted() throws Exception {
        String id = create("Gác lửng " + SEQ.incrementAndGet(), "mezzanine");
        Room room = newRoomUsing(amenities.findById(Long.parseLong(id)).orElseThrow());
        room.markDeleted(Instant.now());
        rooms.flush();
        entityManager.clear();

        asAdmin(delete(ADMIN_BASE + "/" + id)).andExpect(status().isOk());
    }

    @Test
    void unknownAmenityReturns404() throws Exception {
        asAdmin(put(ADMIN_BASE + "/123456789012345678"), body("Không có " + SEQ.incrementAndGet(), "none"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("AMENITY_NOT_FOUND"));
    }

    @Test
    void landlordCannotManageAmenities() throws Exception {
        send(post(ADMIN_BASE), "LANDLORD", body("Lén thêm " + SEQ.incrementAndGet(), "sneaky"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void publicListNeedsNoLogin() throws Exception {
        mockMvc.perform(get("/api/v1/amenities"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].name", hasItem("Máy lạnh")))
                .andExpect(jsonPath("$.data[0].roomCount").doesNotExist());   // công khai không lộ số phòng
    }

    // ---- Tiện ích ----

    private Amenity seeded(String name) {
        return amenities.findAllByOrderByNameAsc().stream().filter(a -> a.getName().equals(name)).findFirst().orElseThrow();
    }

    private Room newRoomUsing(Amenity amenity) {
        BoardingHouse house = houses.save(new BoardingHouse(SEQ.incrementAndGet(), "Khu trọ test", "12 Đường số 6",
                "79", "26734", 10.87, 106.80, 3_500, 20_000, WaterPricing.PER_M3, 100_000));
        Room room = new Room(house, "A1", "Phòng test", new BigDecimal("18.5"), 2_500_000, 1_000_000, 2, null);
        room.replaceAmenities(List.of(amenity));
        return rooms.saveAndFlush(room);
    }

    private String create(String name, String icon) throws Exception {
        String response = asAdmin(post(ADMIN_BASE), body(name, icon))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.data.id");
    }

    private static String body(String name, String icon) {
        return "{\"name\":\"%s\",\"icon\":\"%s\"}".formatted(name, icon);
    }

    private ResultActions asAdmin(AbstractMockHttpServletRequestBuilder<?> request) throws Exception {
        return send(request, "ADMIN", null);
    }

    private ResultActions asAdmin(AbstractMockHttpServletRequestBuilder<?> request, String json) throws Exception {
        return send(request, "ADMIN", json);
    }

    private ResultActions send(AbstractMockHttpServletRequestBuilder<?> request, String role, String json) throws Exception {
        request.header("X-User-Id", String.valueOf(SEQ.incrementAndGet())).header("X-User-Role", role);
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request);
    }
}