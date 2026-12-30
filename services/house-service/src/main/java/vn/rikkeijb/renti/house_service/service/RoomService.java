package vn.rikkeijb.renti.house_service.service;

import java.io.IOException;
import java.time.Clock;
//import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import vn.rikkeijb.renti.house_service.common.exception.BusinessException;
import vn.rikkeijb.renti.house_service.common.image.ImageFormat;
import vn.rikkeijb.renti.house_service.common.tx.AfterTransaction;
import vn.rikkeijb.renti.house_service.dto.room.ImageOrderRequest;
import vn.rikkeijb.renti.house_service.dto.room.RoomRequest;
import vn.rikkeijb.renti.house_service.dto.room.RoomResponse;
import vn.rikkeijb.renti.house_service.entity.Amenity;
import vn.rikkeijb.renti.house_service.entity.BoardingHouse;
import vn.rikkeijb.renti.house_service.entity.ListingStatus;
import vn.rikkeijb.renti.house_service.entity.Room;
import vn.rikkeijb.renti.house_service.entity.RoomImage;
import vn.rikkeijb.renti.house_service.entity.RoomStatus;
import vn.rikkeijb.renti.house_service.repository.AmenityRepository;
import vn.rikkeijb.renti.house_service.repository.BoardingHouseRepository;
import vn.rikkeijb.renti.house_service.repository.RoomRepository;
import vn.rikkeijb.renti.house_service.storage.ImageStorage;
import vn.rikkeijb.renti.house_service.storage.StoredImage;

/** FL-02: chủ trọ quản lý phòng và ảnh phòng */
@Service
public class RoomService {

    static final int MAX_IMAGES_PER_ROOM = 10;
    static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;

    private final BoardingHouseRepository houseRepository;
    private final RoomRepository roomRepository;
    private final AmenityRepository amenityRepository;
    private final ImageStorage imageStorage;
    private final Clock clock;

    public RoomService(BoardingHouseRepository houseRepository, RoomRepository roomRepository,
                       AmenityRepository amenityRepository, ImageStorage imageStorage, Clock clock) {
        this.houseRepository = houseRepository;
        this.roomRepository = roomRepository;
        this.amenityRepository = amenityRepository;
        this.imageStorage = imageStorage;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<RoomResponse> list(Long boardingHouseId, Long landlordId) {
        loadOwnedHouse(boardingHouseId, landlordId);
        return roomRepository.findAllByBoardingHouse_IdOrderByRoomNumberAsc(boardingHouseId).stream()
                .map(RoomResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public RoomResponse get(Long id, Long landlordId) {
        return RoomResponse.from(loadOwnedRoom(id, landlordId));
    }

    @Transactional
    public RoomResponse create(RoomRequest request, Long landlordId) {
        if (request.boardingHouseId() == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "BOARDING_HOUSE_REQUIRED", "Chọn khu trọ cho phòng");
        }
        BoardingHouse house = loadOwnedHouse(Long.valueOf(request.boardingHouseId()), landlordId);
        String number = request.roomNumber().strip();
        if (roomRepository.existsByBoardingHouse_IdAndRoomNumberIgnoreCase(house.getId(), number)) {
            throw roomNumberExists(number);
        }
        Room room = new Room(house, number, request.title().strip(), request.areaM2(), request.price(),
                request.deposit(), request.maxOccupants(), blankToNull(request.description()));
        room.replaceAmenities(resolveAmenities(request.amenityIds()));
        return RoomResponse.from(roomRepository.saveAndFlush(room));
    }

    @Transactional
    public RoomResponse update(Long id, RoomRequest request, Long landlordId) {
        Room room = loadOwnedRoom(id, landlordId);
        Long houseId = room.getBoardingHouse().getId();
        if (request.boardingHouseId() != null && !Long.valueOf(request.boardingHouseId()).equals(houseId)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "CANNOT_MOVE_ROOM",
                    "Không chuyển được phòng sang khu trọ khác; hãy xóa và tạo phòng mới");
        }
        String number = request.roomNumber().strip();
        if (!number.equalsIgnoreCase(room.getRoomNumber())
                && roomRepository.existsByBoardingHouse_IdAndRoomNumberIgnoreCase(houseId, number)) {
            throw roomNumberExists(number);
        }
        room.update(number, request.title().strip(), request.areaM2(), request.price(), request.deposit(),
                request.maxOccupants(), blankToNull(request.description()));
        room.replaceAmenities(resolveAmenities(request.amenityIds()));
        room.contentChanged(clock.instant());
        return RoomResponse.from(roomRepository.saveAndFlush(room));
    }

    /** RENTED do contract-service đặt khi hợp đồng có hiệu lực; chủ trọ chỉ chuyển VACANT ↔ MAINTENANCE */
    @Transactional
    public RoomResponse changeStatus(Long id, RoomStatus newStatus, Long landlordId) {
        Room room = loadOwnedRoom(id, landlordId);
        if (newStatus == RoomStatus.RENTED) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "STATUS_SET_BY_CONTRACT",
                    "Trạng thái Đang thuê được cập nhật tự động khi hợp đồng có hiệu lực");
        }
        requireNotRented(room);
        room.changeStatus(newStatus);
        return RoomResponse.from(roomRepository.saveAndFlush(room));
    }

    @Transactional
    public void delete(Long id, Long landlordId) {
        Room room = loadOwnedRoom(id, landlordId);
        requireNotRented(room);
        List<String> publicIds = room.getImages().stream().map(RoomImage::getPublicId).toList();
        room.markDeleted(clock.instant());
        AfterTransaction.onCommit(() -> publicIds.forEach(imageStorage::deleteQuietly));
    }

    @Transactional
    public RoomResponse addImages(Long id, List<MultipartFile> files, Long landlordId) {
        Room room = loadOwnedRoom(id, landlordId);
        if (files == null || files.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "NO_IMAGE", "Chọn ít nhất một ảnh");
        }
        int existing = room.getImages().size();
        if (existing + files.size() > MAX_IMAGES_PER_ROOM) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "TOO_MANY_IMAGES",
                    "Mỗi phòng tối đa " + MAX_IMAGES_PER_ROOM + " ảnh, phòng đang có " + existing + " ảnh");
        }

        // Kiểm tra hết mọi file trước khi tải lên file đầu tiên
        List<byte[]> contents = new ArrayList<>();
        List<ImageFormat> formats = new ArrayList<>();
        for (MultipartFile file : files) {
            if (file.getSize() > MAX_IMAGE_BYTES) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "IMAGE_TOO_LARGE",
                        "Ảnh " + file.getOriginalFilename() + " vượt quá 5 MB");
            }
            byte[] bytes = readBytes(file);
            ImageFormat format = ImageFormat.detect(bytes).orElseThrow(() -> new BusinessException(
                    HttpStatus.BAD_REQUEST, "UNSUPPORTED_IMAGE_TYPE",
                    "File " + file.getOriginalFilename() + " không phải ảnh JPEG, PNG hoặc WEBP"));
            contents.add(bytes);
            formats.add(format);
        }

        // Lỗi giữa chừng (Cloudinary hay DB) thì giao dịch rollback: xóa lại các ảnh đã tải lên
        List<String> uploaded = new ArrayList<>();
        AfterTransaction.onRollback(() -> uploaded.forEach(imageStorage::deleteQuietly));
        String folder = "renti/rooms/" + room.getId();
        for (int i = 0; i < contents.size(); i++) {
            String filename = "image." + formats.get(i).name().toLowerCase();
            StoredImage stored = imageStorage.upload(contents.get(i), filename, folder);
            uploaded.add(stored.publicId());
            room.addImage(stored.url(), stored.publicId());
        }
        room.contentChanged(clock.instant());
        return RoomResponse.from(roomRepository.saveAndFlush(room));
    }

    @Transactional
    public RoomResponse deleteImage(Long id, Long imageId, Long landlordId) {
        Room room = loadOwnedRoom(id, landlordId);
        RoomImage image = room.removeImage(imageId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "IMAGE_NOT_FOUND", "Không tìm thấy ảnh"));
        String publicId = image.getPublicId();
        AfterTransaction.onCommit(() -> imageStorage.deleteQuietly(publicId));
        room.contentChanged(clock.instant());
        return RoomResponse.from(roomRepository.saveAndFlush(room));
    }

    @Transactional
    public RoomResponse reorderImages(Long id, ImageOrderRequest request, Long landlordId) {
        Room room = loadOwnedRoom(id, landlordId);
        try {
            room.reorderImages(request.imageIds().stream().map(Long::valueOf).toList());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE_ORDER", ex.getMessage());
        }
        return RoomResponse.from(roomRepository.saveAndFlush(room));
    }

    // ---- Kiểm tra quyền và dữ liệu ----

    private BoardingHouse loadOwnedHouse(Long houseId, Long landlordId) {
        BoardingHouse house = houseRepository.findById(houseId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "BOARDING_HOUSE_NOT_FOUND",
                        "Không tìm thấy khu trọ"));
        if (!house.isOwnedBy(landlordId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "NOT_BOARDING_HOUSE_OWNER",
                    "Bạn không phải chủ của khu trọ này");
        }
        return house;
    }

    /** Không tồn tại: 404. Thuộc khu trọ của chủ khác: 403 */
    private Room loadOwnedRoom(Long id, Long landlordId) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "ROOM_NOT_FOUND", "Không tìm thấy phòng"));
        if (!room.getBoardingHouse().isOwnedBy(landlordId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "NOT_ROOM_OWNER", "Bạn không phải chủ của phòng này");
        }
        return room;
    }

    private static void requireNotRented(Room room) {
        if (room.getStatus() == RoomStatus.RENTED) {
            throw new BusinessException(HttpStatus.CONFLICT, "ROOM_IS_RENTED",
                    "Phòng đang cho thuê, hãy thanh lý hợp đồng trước");
        }
    }

    private List<Amenity> resolveAmenities(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        Set<Long> wanted = ids.stream().map(Long::valueOf).collect(Collectors.toSet());
        List<Amenity> found = amenityRepository.findAllById(wanted);
        if (found.size() != wanted.size()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "UNKNOWN_AMENITY", "Có tiện ích không tồn tại");
        }
        return found;
    }

    private static BusinessException roomNumberExists(String number) {
        return new BusinessException(HttpStatus.CONFLICT, "ROOM_NUMBER_EXISTS",
                "Khu trọ đã có phòng số " + number);
    }

    private static byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException ex) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "IMAGE_READ_FAILED",
                    "Không đọc được file " + file.getOriginalFilename());
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    /** FL-03: gửi tin lên sàn. Chỉ phòng đang trống, có ít nhất 1 ảnh */
    @Transactional
    public RoomResponse submitListing(Long id, Long landlordId) {
        Room room = loadOwnedRoom(id, landlordId);
        if (room.getListingStatus() != ListingStatus.DRAFT && room.getListingStatus() != ListingStatus.REJECTED) {
            throw new BusinessException(HttpStatus.CONFLICT, "LISTING_NOT_SUBMITTABLE",
                    "Tin đang chờ duyệt hoặc đã được duyệt");
        }
        if (room.getStatus() != RoomStatus.VACANT) {
            throw new BusinessException(HttpStatus.CONFLICT, "ROOM_NOT_VACANT", "Chỉ đăng tin cho phòng đang trống");
        }
        if (room.getImages().isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "LISTING_NEEDS_IMAGE", "Tin đăng cần ít nhất 1 ảnh phòng");
        }
        room.submitForReview(clock.instant());
        return RoomResponse.from(roomRepository.saveAndFlush(room));
    }

    /** Gỡ tin khỏi sàn (ẩn phòng): PENDING hoặc APPROVED → DRAFT */
    @Transactional
    public RoomResponse withdrawListing(Long id, Long landlordId) {
        Room room = loadOwnedRoom(id, landlordId);
        if (room.getListingStatus() != ListingStatus.PENDING && room.getListingStatus() != ListingStatus.APPROVED) {
            throw new BusinessException(HttpStatus.CONFLICT, "LISTING_NOT_PUBLISHED", "Tin chưa được gửi lên sàn");
        }
        room.withdraw();
        return RoomResponse.from(roomRepository.saveAndFlush(room));
    }

}