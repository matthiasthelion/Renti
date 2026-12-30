package vn.rikkeijb.renti.house_service.controller;

import static org.assertj.core.api.Assertions.assertThat;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkeijb.renti.house_service.IntegrationTest;
import vn.rikkeijb.renti.house_service.entity.Amenity;
import vn.rikkeijb.renti.house_service.entity.BoardingHouse;
import vn.rikkeijb.renti.house_service.entity.WaterPricing;
import vn.rikkeijb.renti.house_service.repository.AmenityRepository;
import vn.rikkeijb.renti.house_service.repository.BoardingHouseRepository;
import vn.rikkeijb.renti.house_service.storage.FakeImageStorage;

/** FL-02 trên PostgreSQL thật, Cloudinary thay bằng FakeImageStorage; mỗi test tự rollback trừ khi ghi rõ */
@IntegrationTest
@Transactional
class LandlordRoomControllerTest {

    private static final String BASE = "/api/v1/landlord/rooms";
    private static final AtomicLong SEQ = new AtomicLong(System.nanoTime());
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};

    @Autowired MockMvc mockMvc;
    @Autowired BoardingHouseRepository houses;
    @Autowired AmenityRepository amenities;
    @Autowired JdbcTemplate jdbc;
    @Autowired FakeImageStorage imageStorage;
    @Autowired jakarta.persistence.EntityManager entityManager;

    private final long landlord = SEQ.incrementAndGet();
    private final long otherLandlord = SEQ.incrementAndGet();

    @BeforeEach
    void resetStorage() {
        imageStorage.reset();
    }

    @Test
    void createsRoomWithAmenities() throws Exception {
        String houseId = newHouse(landlord);
        List<Amenity> two = amenities.findAllByOrderByNameAsc().subList(0, 2);

        send(post(BASE), landlord, roomBody(houseId, "A1", "[\"%s\",\"%s\"]".formatted(two.get(0).getId(), two.get(1).getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").isString())
                .andExpect(jsonPath("$.data.roomNumber").value("A1"))
                .andExpect(jsonPath("$.data.status").value("VACANT"))
                .andExpect(jsonPath("$.data.listingStatus").value("DRAFT"))
                .andExpect(jsonPath("$.data.amenities.length()").value(2));
    }

    @Test
    void roomNumberMustBeUniqueInHouseIgnoringCase() throws Exception {
        String houseId = newHouse(landlord);
        createRoom(houseId, "A1");

        send(post(BASE), landlord, roomBody(houseId, "a1", "[]"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ROOM_NUMBER_EXISTS"));
    }

    @Test
    void otherLandlordCannotAddRoomOrReadRoom() throws Exception {
        String houseId = newHouse(landlord);
        String roomId = createRoom(houseId, "A1");

        send(post(BASE), otherLandlord, roomBody(houseId, "B1", "[]"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_BOARDING_HOUSE_OWNER"));
        send(get(BASE + "/" + roomId), otherLandlord, null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_ROOM_OWNER"));
    }

    @Test
    void unknownAmenityIsRejected() throws Exception {
        send(post(BASE), landlord, roomBody(newHouse(landlord), "A1", "[\"123456789012345678\"]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNKNOWN_AMENITY"));
    }

    @Test
    void statusRulesAreEnforced() throws Exception {
        String roomId = createRoom(newHouse(landlord), "A1");

        send(patch(BASE + "/" + roomId + "/status"), landlord, "{\"status\":\"MAINTENANCE\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("MAINTENANCE"));
        send(patch(BASE + "/" + roomId + "/status"), landlord, "{\"status\":\"RENTED\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("STATUS_SET_BY_CONTRACT"));

        entityManager.flush();   // ghi hết thay đổi đang chờ trước khi sửa thẳng DB
        jdbc.update("update rooms set status = 'RENTED' where id = ?", Long.parseLong(roomId));
        entityManager.clear();   // bỏ bản phòng cũ trong bộ nhớ, lần đọc sau lấy trạng thái RENTED từ DB
        send(patch(BASE + "/" + roomId + "/status"), landlord, "{\"status\":\"VACANT\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ROOM_IS_RENTED"));
        entityManager.flush();
        send(delete(BASE + "/" + roomId), landlord, null)
                .andExpect(status().isConflict());
    }

    @Test
    void uploadsImagesToRoomFolder() throws Exception {
        String roomId = createRoom(newHouse(landlord), "A1");

        upload(roomId, 2)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.images.length()").value(2))
                .andExpect(jsonPath("$.data.images[0].sortOrder").value(0))
                .andExpect(jsonPath("$.data.images[1].sortOrder").value(1))
                .andExpect(jsonPath("$.data.images[0].url").value(org.hamcrest.Matchers.startsWith("https://")));
        assertThat(imageStorage.uploadedFolders).containsOnly("renti/rooms/" + roomId);
    }

    @Test
    void nonImageFileIsRejectedBeforeAnyUpload() throws Exception {
        String roomId = createRoom(newHouse(landlord), "A1");
        MockMultipartHttpServletRequestBuilder request = multipart(BASE + "/" + roomId + "/images");
        request.file(new MockMultipartFile("files", "anh.png", "image/png", PNG));
        request.file(new MockMultipartFile("files", "virus.jpg", "image/jpeg", "MZ fake exe".getBytes()));

        send(request, landlord, null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_IMAGE_TYPE"));
        assertThat(imageStorage.uploadedFolders).as("ảnh hợp lệ cũng không được tải lên").isEmpty();
    }

    @Test
    void moreThanTenImagesIsRejected() throws Exception {
        String roomId = createRoom(newHouse(landlord), "A1");

        upload(roomId, 11)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("TOO_MANY_IMAGES"));
    }

    @Test
    void imagesCanBeReordered() throws Exception {
        String roomId = createRoom(newHouse(landlord), "A1");
        String body = upload(roomId, 3).andReturn().getResponse().getContentAsString();
        List<String> ids = JsonPath.read(body, "$.data.images[*].id");

        send(put(BASE + "/" + roomId + "/images/order"), landlord,
                "{\"imageIds\":[\"%s\",\"%s\",\"%s\"]}".formatted(ids.get(2), ids.get(0), ids.get(1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.images[0].id").value(ids.get(2)))
                .andExpect(jsonPath("$.data.images[0].sortOrder").value(0));
        send(put(BASE + "/" + roomId + "/images/order"), landlord, "{\"imageIds\":[\"%s\"]}".formatted(ids.get(0)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_IMAGE_ORDER"));
    }

    @Test
    void deletingImageRemovesItFromCloudinaryOnlyAfterCommit() throws Exception {
        String roomId = createRoom(newHouse(landlord), "A1");
        String body = upload(roomId, 2).andReturn().getResponse().getContentAsString();
        String imageId = JsonPath.read(body, "$.data.images[0].id");

        send(delete(BASE + "/" + roomId + "/images/" + imageId), landlord, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.images.length()").value(1));
        assertThat(imageStorage.deleted).as("chưa commit thì chưa xóa trên Cloudinary").isEmpty();

        TestTransaction.flagForCommit();
        TestTransaction.end();
        assertThat(imageStorage.deleted).hasSize(1);
    }

    @Test
    void deletingRoomRemovesAllItsImagesAfterCommit() throws Exception {
        String roomId = createRoom(newHouse(landlord), "A1");
        upload(roomId, 2);

        send(delete(BASE + "/" + roomId), landlord, null).andExpect(status().isOk());
        assertThat(imageStorage.deleted).isEmpty();

        TestTransaction.flagForCommit();
        TestTransaction.end();
        assertThat(imageStorage.deleted).hasSize(2).allMatch(id -> id.startsWith("renti/rooms/" + roomId));
    }

    // ---- Tiện ích ----

    private ResultActions send(AbstractMockHttpServletRequestBuilder<?> request, long userId, String json) throws Exception {
        request.header("X-User-Id", String.valueOf(userId)).header("X-User-Role", "LANDLORD");
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request);
    }

    private ResultActions upload(String roomId, int count) throws Exception {
        MockMultipartHttpServletRequestBuilder request = multipart(BASE + "/" + roomId + "/images");
        for (int i = 0; i < count; i++) {
            request.file(new MockMultipartFile("files", "anh-" + i + ".png", "image/png", PNG));
        }
        return send(request, landlord, null);
    }

    private String newHouse(long owner) {
        return String.valueOf(houses.save(new BoardingHouse(owner, "Khu trọ test", "12 Đường số 6", "79", "26734",
                10.87, 106.80, 3_500, 20_000, WaterPricing.PER_M3, 100_000)).getId());
    }

    private String createRoom(String houseId, String number) throws Exception {
        String body = send(post(BASE), landlord, roomBody(houseId, number, "[]"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.data.id");
    }

    private static String roomBody(String houseId, String number, String amenityIdsJson) {
        return """
                {"boardingHouseId":"%s","roomNumber":"%s","title":"Phòng %s có ban công","areaM2":18.5,
                 "price":2500000,"deposit":1000000,"maxOccupants":2,"description":"Gần chợ","amenityIds":%s}
                """.formatted(houseId, number, number, amenityIdsJson);
    }
}