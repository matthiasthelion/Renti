package vn.rikkeijb.renti.house_service.controller;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkeijb.renti.house_service.IntegrationTest;
import vn.rikkeijb.renti.house_service.entity.BoardingHouse;
import vn.rikkeijb.renti.house_service.entity.Room;
import vn.rikkeijb.renti.house_service.repository.BoardingHouseRepository;
import vn.rikkeijb.renti.house_service.repository.RoomRepository;

/** FL-01 trên PostgreSQL thật; mỗi test tự rollback. Header X-User-* giả lập những gì Gateway gắn vào */
@IntegrationTest
@Transactional
class LandlordBoardingHouseControllerTest {

    private static final String BASE = "/api/v1/landlord/boarding-houses";
    private static final AtomicLong SEQ = new AtomicLong(System.nanoTime());

    @Autowired MockMvc mockMvc;
    @Autowired BoardingHouseRepository houses;
    @Autowired RoomRepository rooms;
    @Autowired EntityManager entityManager;
    @Autowired JdbcTemplate jdbc;

    private final long landlord = SEQ.incrementAndGet();
    private final long otherLandlord = SEQ.incrementAndGet();

    @Test
    void createReturns201AndNormalizesBankAccountName() throws Exception {
        send(post(BASE), landlord, "LANDLORD", body("Khu trọ An Bình", "970436", "0123456789", "Nguyễn Văn Ánh"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").isString())
                .andExpect(jsonPath("$.data.name").value("Khu trọ An Bình"))
                .andExpect(jsonPath("$.data.bankAccountName").value("NGUYEN VAN ANH"))
                .andExpect(jsonPath("$.data.waterPricing").value("PER_M3"))
                .andExpect(jsonPath("$.data.roomCount").value(0));
    }

    @Test
    void listReturnsOnlyOwnHousesWithRoomCount() throws Exception {
        String first = createHouse(landlord, "Khu A");
        createHouse(landlord, "Khu B");
        createHouse(otherLandlord, "Khu của người khác");
        addRoom(first, "101");

        send(get(BASE), landlord, "LANDLORD", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[?(@.id == '%s')].roomCount", first).value(contains(1)));
    }

    @Test
    void otherLandlordCannotReadUpdateOrDelete() throws Exception {
        String id = createHouse(landlord, "Khu A");

        send(get(BASE + "/" + id), otherLandlord, "LANDLORD", null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_BOARDING_HOUSE_OWNER"));
        send(put(BASE + "/" + id), otherLandlord, "LANDLORD", body("Chiếm quyền", null, null, null))
                .andExpect(status().isForbidden());
        send(delete(BASE + "/" + id), otherLandlord, "LANDLORD", null)
                .andExpect(status().isForbidden());
    }

    @Test
    void unknownOrMalformedIdIsRejected() throws Exception {
        send(get(BASE + "/123456789012345678"), landlord, "LANDLORD", null)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("BOARDING_HOUSE_NOT_FOUND"));
        send(get(BASE + "/abc"), landlord, "LANDLORD", null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));
    }

    @Test
    void tenantCannotUseLandlordApi() throws Exception {
        send(get(BASE), landlord, "TENANT", null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void invalidLocationIsRejected() throws Exception {
        String outsideVietnam = body("Khu A", null, null, null)
                .replace("\"latitude\": 10.87", "\"latitude\": 35.68")   // Tokyo
                .replace("\"wardCode\": \"26734\"", "\"wardCode\": \"123\"");

        send(post(BASE), landlord, "LANDLORD", outsideVietnam)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void bankAccountMustBeCompleteAndNameMustBeLetters() throws Exception {
        send(post(BASE), landlord, "LANDLORD", body("Khu A", "970436", null, "Nguyễn Văn A"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BANK_ACCOUNT_INCOMPLETE"));
        send(post(BASE), landlord, "LANDLORD", body("Khu A", "970436", "0123456789", "Nguyen Van A1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_BANK_ACCOUNT_NAME"));
    }

    @Test
    void updateChangesFieldsAndCanClearBankAccount() throws Exception {
        String id = createHouse(landlord, "Khu A");
        String updated = body("Khu A (đã sửa)", null, null, null)
                .replace("\"electricPrice\": 3500", "\"electricPrice\": 3800")
                .replace("\"waterPricing\": \"PER_M3\"", "\"waterPricing\": \"PER_PERSON\"");

        send(put(BASE + "/" + id), landlord, "LANDLORD", updated)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Khu A (đã sửa)"))
                .andExpect(jsonPath("$.data.electricPrice").value(3800))
                .andExpect(jsonPath("$.data.waterPricing").value("PER_PERSON"))
                .andExpect(jsonPath("$.data.bankBin").doesNotExist());
    }

    @Test
    void deleteSoftDeletesHouseAndItsRooms() throws Exception {
        String id = createHouse(landlord, "Khu A");
        addRoom(id, "101");

        send(delete(BASE + "/" + id), landlord, "LANDLORD", null).andExpect(status().isOk());
        entityManager.flush();
        entityManager.clear();   // bỏ bản đã nạp trong bộ nhớ, để lần đọc sau đi thẳng xuống DB

        send(get(BASE + "/" + id), landlord, "LANDLORD", null).andExpect(status().isNotFound());
        Integer liveRooms = jdbc.queryForObject(
                "select count(*) from rooms where boarding_house_id = ? and deleted_at is null", Integer.class, Long.parseLong(id));
        org.assertj.core.api.Assertions.assertThat(liveRooms).isZero();
    }

    @Test
    void houseWithRentedRoomCannotBeDeleted() throws Exception {
        String id = createHouse(landlord, "Khu A");
        Room room = addRoom(id, "101");
        jdbc.update("update rooms set status = 'RENTED' where id = ?", room.getId());

        send(delete(BASE + "/" + id), landlord, "LANDLORD", null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BOARDING_HOUSE_HAS_RENTED_ROOMS"));
    }

    // ---- Tiện ích ----

    private ResultActions send(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request,
                               long userId, String role, String json) throws Exception {
        request.header("X-User-Id", String.valueOf(userId)).header("X-User-Role", role);
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request);
    }

    private String createHouse(long owner, String name) throws Exception {
        String response = send(post(BASE), owner, "LANDLORD", body(name, null, null, null))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.data.id");
    }

    private Room addRoom(String houseId, String number) {
        BoardingHouse house = houses.findById(Long.parseLong(houseId)).orElseThrow();
        return rooms.saveAndFlush(new Room(house, number, "Phòng " + number, new BigDecimal("18.5"),
                2_500_000, 1_000_000, 2, null));
    }

    private static String body(String name, String bankBin, String bankAccountNo, String bankAccountName) {
        return """
                {
                  "name": "%s",
                  "address": "12 Đường số 6",
                  "provinceCode": "79",
                  "wardCode": "26734",
                  "latitude": 10.87,
                  "longitude": 106.80,
                  "electricPrice": 3500,
                  "waterPrice": 20000,
                  "waterPricing": "PER_M3",
                  "serviceFee": 100000,
                  "bankBin": %s,
                  "bankAccountNo": %s,
                  "bankAccountName": %s
                }
                """.formatted(name, quote(bankBin), quote(bankAccountNo), quote(bankAccountName));
    }

    private static String quote(String value) {
        return value == null ? "null" : "\"" + value + "\"";
    }
}