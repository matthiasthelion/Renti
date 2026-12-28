package vn.rikkeijb.renti.house_service.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.rikkeijb.renti.house_service.entity.Room;

public interface RoomRepository extends JpaRepository<Room, Long> {

    List<Room> findAllByBoardingHouse_IdOrderByRoomNumberAsc(Long boardingHouseId);

    Optional<Room> findByIdAndBoardingHouse_LandlordId(Long id, Long landlordId);

    boolean existsByBoardingHouse_IdAndRoomNumberIgnoreCase(Long boardingHouseId, String roomNumber);
}