package vn.rikkeijb.renti.house_service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkeijb.renti.house_service.entity.Amenity;
import vn.rikkeijb.renti.house_service.entity.BoardingHouse;
import vn.rikkeijb.renti.house_service.entity.ListingStatus;
import vn.rikkeijb.renti.house_service.entity.Room;
import vn.rikkeijb.renti.house_service.entity.RoomImage;
import vn.rikkeijb.renti.house_service.entity.RoomStatus;
import vn.rikkeijb.renti.house_service.entity.WaterPricing;
import vn.rikkeijb.renti.house_service.repository.AmenityRepository;
import vn.rikkeijb.renti.house_service.repository.BoardingHouseRepository;
import vn.rikkeijb.renti.house_service.repository.RoomRepository;

/** Kiểm tra migration V1, V2 và ánh xạ entity trên PostgreSQL thật; mỗi test tự rollback */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class HouseSchemaTest {

    @Autowired BoardingHouseRepository houses;
    @Autowired RoomRepository rooms;
    @Autowired AmenityRepository amenities;
    @Autowired EntityManager entityManager;
    @Autowired JdbcTemplate jdbc;

    @Test
    void seededAmenitiesAreAvailable() {
        assertThat(amenities.findAllByOrderByNameAsc())
                .hasSizeGreaterThanOrEqualTo(12)
                .extracting(Amenity::getName)
                .contains("Máy lạnh", "WC riêng", "Wi-Fi");
        assertThat(amenities.existsByNameIgnoreCase("wi-fi")).isTrue();
    }

    @Test
    void roomIsSavedWithSnowflakeIdImagesAndAmenities() {
        BoardingHouse house = houses.save(newHouse(99L));
        Room room = newRoom(house, "A1");
        room.addImage("https://res.cloudinary.com/demo/a.jpg", "rooms/a");
        room.addImage("https://res.cloudinary.com/demo/b.jpg", "rooms/b");
        room.replaceAmenities(amenities.findAllByOrderByNameAsc().subList(0, 3));
        Long id = rooms.saveAndFlush(room).getId();
        entityManager.clear();

        Room loaded = rooms.findById(id).orElseThrow();
        assertThat(id).as("Snowflake lớn hơn 2^53").isGreaterThan(1L << 53);
        assertThat(loaded.getImages()).extracting(RoomImage::getSortOrder).containsExactly(0, 1);
        assertThat(loaded.getAmenities()).hasSize(3);
        assertThat(loaded.getStatus()).isEqualTo(RoomStatus.VACANT);
        assertThat(loaded.getListingStatus()).isEqualTo(ListingStatus.DRAFT);
        assertThat(loaded.getAreaM2()).isEqualByComparingTo("18.5");
        assertThat(loaded.getBoardingHouse().getWaterPricing()).isEqualTo(WaterPricing.PER_M3);
    }

    @Test
    void roomNumberIsUniquePerHouseIgnoringCase() {
        BoardingHouse house = houses.save(newHouse(99L));
        rooms.saveAndFlush(newRoom(house, "A1"));

        assertThatThrownBy(() -> rooms.saveAndFlush(newRoom(house, "a1")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void sameRoomNumberIsAllowedInDifferentHouses() {
        rooms.saveAndFlush(newRoom(houses.save(newHouse(99L)), "101"));
        rooms.saveAndFlush(newRoom(houses.save(newHouse(99L)), "101"));
    }

    @Test
    void softDeletedRoomIsHiddenAndItsNumberCanBeReused() {
        BoardingHouse house = houses.save(newHouse(99L));
        Room room = rooms.saveAndFlush(newRoom(house, "B2"));
        room.markDeleted(Instant.now());
        rooms.flush();
        entityManager.clear();

        assertThat(rooms.findById(room.getId())).isEmpty();
        rooms.saveAndFlush(newRoom(houses.findById(house.getId()).orElseThrow(), "B2"));
    }

    @Test
    void rejectedListingRequiresReason() {
        Room room = rooms.saveAndFlush(newRoom(houses.save(newHouse(99L)), "C3"));

        assertThatThrownBy(() -> jdbc.update("update rooms set listing_status = 'REJECTED' where id = ?", room.getId()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void amenityInUseCannotBeDeleted() {
        Amenity wifi = amenities.findAllByOrderByNameAsc().stream()
                .filter(a -> a.getName().equals("Wi-Fi")).findFirst().orElseThrow();
        Room room = newRoom(houses.save(newHouse(99L)), "D4");
        room.replaceAmenities(java.util.List.of(wifi));
        rooms.saveAndFlush(room);

        assertThatThrownBy(() -> jdbc.update("delete from amenities where id = ?", wifi.getId()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void bankAccountMustBeCompleteOrEmpty() {
        BoardingHouse house = newHouse(99L);

        assertThatThrownBy(() -> house.setBankAccount("970436", null, "NGUYEN VAN A"))
                .isInstanceOf(IllegalArgumentException.class);
        house.setBankAccount("970436", "0123456789", "NGUYEN VAN A");
        houses.saveAndFlush(house);
    }

    private static BoardingHouse newHouse(Long landlordId) {
        return new BoardingHouse(landlordId, "Nhà trọ An Bình", "12 Đường số 6", "79", "26734",
                10.87, 106.80, 3_500, 20_000, WaterPricing.PER_M3, 100_000);
    }

    private static Room newRoom(BoardingHouse house, String number) {
        return new Room(house, number, "Phòng " + number + " có ban công", new BigDecimal("18.5"),
                2_500_000, 1_000_000, 2, "Phòng thoáng, gần chợ");
    }
}