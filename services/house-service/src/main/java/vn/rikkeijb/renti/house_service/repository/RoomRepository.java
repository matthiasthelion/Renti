package vn.rikkeijb.renti.house_service.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.rikkeijb.renti.house_service.entity.Room;
import vn.rikkeijb.renti.house_service.entity.RoomStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import vn.rikkeijb.renti.house_service.entity.ListingStatus;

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

    /** Khóa dòng khi duyệt: hai Admin bấm cùng lúc thì người sau thấy tin đã hết PENDING */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Room r where r.id = :id")
    Optional<Room> findByIdForUpdate(@Param("id") Long id);

    /** Hàng chờ duyệt của Admin; nạp kèm khu trọ để không truy vấn lại từng dòng */
    @EntityGraph(attributePaths = "boardingHouse")
    Page<Room> findByListingStatus(ListingStatus listingStatus, Pageable pageable);
}