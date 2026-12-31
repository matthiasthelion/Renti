package vn.rikkeijb.renti.house_service.service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkeijb.renti.house_service.common.exception.BusinessException;
import vn.rikkeijb.renti.house_service.dto.amenity.AdminAmenityResponse;
import vn.rikkeijb.renti.house_service.dto.amenity.AmenityRequest;
import vn.rikkeijb.renti.house_service.dto.amenity.AmenityResponse;
import vn.rikkeijb.renti.house_service.entity.Amenity;
import vn.rikkeijb.renti.house_service.repository.AmenityRepository;

/** FA-04: danh mục tiện ích. Admin quản lý; chủ trọ và người thuê chỉ đọc */
@Service
public class AmenityService {

    private final AmenityRepository amenityRepository;

    public AmenityService(AmenityRepository amenityRepository) {
        this.amenityRepository = amenityRepository;
    }

    @Transactional(readOnly = true)
    public List<AmenityResponse> listPublic() {
        return amenityRepository.findAllByOrderByNameAsc().stream().map(AmenityResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<AdminAmenityResponse> listForAdmin() {
        Map<Long, Long> usage = amenityRepository.countLiveRoomsPerAmenity().stream()
                .collect(Collectors.toMap(AmenityRepository.AmenityUsage::getAmenityId, AmenityRepository.AmenityUsage::getTotal));
        return amenityRepository.findAllByOrderByNameAsc().stream()
                .map(a -> AdminAmenityResponse.from(a, usage.getOrDefault(a.getId(), 0L)))
                .toList();
    }

    @Transactional
    public AdminAmenityResponse create(AmenityRequest request) {
        String name = request.name().strip();
        if (amenityRepository.existsByNameIgnoreCase(name)) {
            throw nameExists(name);
        }
        return AdminAmenityResponse.from(saveUnique(new Amenity(name, request.icon()), name), 0);
    }

    @Transactional
    public AdminAmenityResponse update(Long id, AmenityRequest request) {
        Amenity amenity = load(id);
        String name = request.name().strip();
        if (amenityRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw nameExists(name);
        }
        amenity.update(name, request.icon());
        return AdminAmenityResponse.from(saveUnique(amenity, name), amenityRepository.countLiveRooms(id));
    }

    @Transactional
    public void delete(Long id) {
        Amenity amenity = load(id);
        long inUse = amenityRepository.countLiveRooms(id);
        if (inUse > 0) {
            throw new BusinessException(HttpStatus.CONFLICT, "AMENITY_IN_USE",
                    "Tiện ích đang được " + inUse + " phòng sử dụng, hãy sửa tên thay vì xóa");
        }
        amenityRepository.deleteRoomLinks(id);   // chỉ còn liên kết với phòng đã xóa mềm
        amenityRepository.delete(amenity);
    }

    private Amenity load(Long id) {
        return amenityRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "AMENITY_NOT_FOUND", "Không tìm thấy tiện ích"));
    }

    /** Hai Admin thêm cùng một tên đúng lúc: unique index trong DB chặn người sau, báo 409 thay vì 500 */
    private Amenity saveUnique(Amenity amenity, String name) {
        try {
            return amenityRepository.saveAndFlush(amenity);
        } catch (DataIntegrityViolationException ex) {
            throw nameExists(name);
        }
    }

    private static BusinessException nameExists(String name) {
        return new BusinessException(HttpStatus.CONFLICT, "AMENITY_NAME_EXISTS", "Đã có tiện ích \"" + name + "\"");
    }
}