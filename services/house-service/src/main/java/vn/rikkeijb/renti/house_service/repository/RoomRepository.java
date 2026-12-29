package vn.rikkeijb.renti.house_service.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.rikkeijb.renti.house_service.entity.Room;
import vn.rikkeijb.renti.house_service.entity.RoomStatus;

public interface RoomRepository extends JpaRepository<Room, Long> {

    List<Room> findAllByBoardingHouse_IdOrderByRoomNumberAsc(Long boardingHouseId);

    Optional<Room> findByIdAndBoardingHouse_LandlordId(Long id, Long landlordId);

    boolean existsByBoardingHouse_IdAndRoomNumberIgnoreCase(Long boardingHouseId, String roomNumber);

        boolean existsByBoardingHouse_IdAndStatus(Long boardingHouseId, RoomStatus status);

    long countByBoardingHouse_Id(Long boardingHouseId);

    /** Số phòng (chưa xóa) của từng khu trọ thuộc một chủ trọ, đếm trong một câu truy vấn */
    @Query("select r.boardingHouse.id as boardingHouseId, count(r) as total "
            + "from Room r where r.boardingHouse.landlordId = :landlordId group by r.boardingHouse.id")
    List<RoomCount> countRoomsByLandlord(@Param("landlordId") Long landlordId);

    interface RoomCount {
        Long getBoardingHouseId();
        Long getTotal();
    }
}