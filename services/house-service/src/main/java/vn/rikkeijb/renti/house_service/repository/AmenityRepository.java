package vn.rikkeijb.renti.house_service.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.rikkeijb.renti.house_service.entity.Amenity;

public interface AmenityRepository extends JpaRepository<Amenity, Long> {

    List<Amenity> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);
}