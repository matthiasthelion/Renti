package vn.rikkeijb.renti.house_service.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.rikkeijb.renti.house_service.entity.Amenity;

public interface AmenityRepository extends JpaRepository<Amenity, Long> {

    List<Amenity> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long excludedId);

    /** Số phòng còn hoạt động đang dùng từng tiện ích (Room có @SQLRestriction nên phòng đã xóa không tính) */
    @Query("select a.id as amenityId, count(r) as total from Room r join r.amenities a group by a.id")
    List<AmenityUsage> countLiveRoomsPerAmenity();

    @Query("select count(r) from Room r join r.amenities a where a.id = :amenityId")
    long countLiveRooms(@Param("amenityId") Long amenityId);

    /** Dọn liên kết với các phòng đã xóa mềm, để khóa ngoại ON DELETE RESTRICT không chặn việc xóa tiện ích */
    @Modifying(flushAutomatically = true)
    @Query(value = "delete from room_amenities where amenity_id = :amenityId", nativeQuery = true)
    int deleteRoomLinks(@Param("amenityId") Long amenityId);

    interface AmenityUsage {
        Long getAmenityId();
        Long getTotal();
    }
}