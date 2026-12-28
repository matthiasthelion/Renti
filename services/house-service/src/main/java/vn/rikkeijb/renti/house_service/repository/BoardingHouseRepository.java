package vn.rikkeijb.renti.house_service.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.rikkeijb.renti.house_service.entity.BoardingHouse;

public interface BoardingHouseRepository extends JpaRepository<BoardingHouse, Long> {

    List<BoardingHouse> findAllByLandlordIdOrderByCreatedAtDesc(Long landlordId);

    /** Tìm kèm kiểm tra chủ sở hữu: khu trọ của người khác coi như không tồn tại */
    Optional<BoardingHouse> findByIdAndLandlordId(Long id, Long landlordId);
}