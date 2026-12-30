package vn.rikkeijb.renti.house_service.service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkeijb.renti.house_service.common.exception.BusinessException;
import vn.rikkeijb.renti.house_service.common.text.BankAccountNames;
import vn.rikkeijb.renti.house_service.dto.boardinghouse.BoardingHouseRequest;
import vn.rikkeijb.renti.house_service.dto.boardinghouse.BoardingHouseResponse;
import vn.rikkeijb.renti.house_service.entity.BoardingHouse;
import vn.rikkeijb.renti.house_service.entity.RoomStatus;
import vn.rikkeijb.renti.house_service.repository.BoardingHouseRepository;
import vn.rikkeijb.renti.house_service.repository.RoomRepository;
import vn.rikkeijb.renti.house_service.common.tx.AfterTransaction;
import vn.rikkeijb.renti.house_service.storage.ImageStorage;

/** FL-01: chủ trọ quản lý khu trọ của mình */
@Service
public class BoardingHouseService {

    private final BoardingHouseRepository houseRepository;
    private final RoomRepository roomRepository;
    private final Clock clock;
    private final ImageStorage imageStorage;

    public BoardingHouseService(BoardingHouseRepository houseRepository, RoomRepository roomRepository, Clock clock, ImageStorage imageStorage) {
        this.houseRepository = houseRepository;
        this.roomRepository = roomRepository;
        this.clock = clock;
        this.imageStorage = imageStorage;
    }

    @Transactional(readOnly = true)
    public List<BoardingHouseResponse> listMine(Long landlordId) {
        Map<Long, Long> roomCounts = roomRepository.countRoomsByLandlord(landlordId).stream()
                .collect(Collectors.toMap(RoomRepository.RoomCount::getBoardingHouseId, RoomRepository.RoomCount::getTotal));
        return houseRepository.findAllByLandlordIdOrderByCreatedAtDesc(landlordId).stream()
                .map(h -> BoardingHouseResponse.from(h, roomCounts.getOrDefault(h.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public BoardingHouseResponse get(Long id, Long landlordId) {
        BoardingHouse house = loadOwned(id, landlordId);
        return BoardingHouseResponse.from(house, roomRepository.countByBoardingHouse_Id(id));
    }

    @Transactional
    public BoardingHouseResponse create(BoardingHouseRequest request, Long landlordId) {
        BoardingHouse house = new BoardingHouse(landlordId, request.name().strip(), request.address().strip(),
                request.provinceCode(), request.wardCode(), request.latitude(), request.longitude(),
                request.electricPrice(), request.waterPrice(), request.waterPricing(), request.serviceFee());
        applyBankAccount(house, request);
        return BoardingHouseResponse.from(houseRepository.saveAndFlush(house), 0);
    }

    @Transactional
    public BoardingHouseResponse update(Long id, BoardingHouseRequest request, Long landlordId) {
        BoardingHouse house = loadOwned(id, landlordId);
        house.update(request.name().strip(), request.address().strip(), request.provinceCode(), request.wardCode(),
                request.latitude(), request.longitude(), request.electricPrice(), request.waterPrice(),
                request.waterPricing(), request.serviceFee());
        applyBankAccount(house, request);
        // saveAndFlush để updatedAt trong phản hồi là giá trị mới
        return BoardingHouseResponse.from(houseRepository.saveAndFlush(house), roomRepository.countByBoardingHouse_Id(id));
    }

    /** Xóa mềm khu trọ và mọi phòng của nó; không cho xóa khi còn phòng đang cho thuê
     * Edit 30/12: khi khu trọ bị xóa thì ảnh của nó cũng bị xóa theo
    */
    @Transactional
    public void delete(Long id, Long landlordId) {
        BoardingHouse house = loadOwned(id, landlordId);
        if (roomRepository.existsByBoardingHouse_IdAndStatus(id, RoomStatus.RENTED)) {
            throw new BusinessException(HttpStatus.CONFLICT, "BOARDING_HOUSE_HAS_RENTED_ROOMS",
                    "Khu trọ còn phòng đang cho thuê, hãy thanh lý hợp đồng trước khi xóa");
        }
        Instant now = clock.instant();
        List<String> publicIds = new java.util.ArrayList<>();
        roomRepository.findAllByBoardingHouse_IdOrderByRoomNumberAsc(id).forEach(room -> {
            room.getImages().forEach(image -> publicIds.add(image.getPublicId()));
            room.markDeleted(now);
        });
        house.markDeleted(now);
        AfterTransaction.onCommit(() -> publicIds.forEach(imageStorage::deleteQuietly));
    }

    /** Không tồn tại: 404. Của chủ trọ khác: 403 (tài liệu NF-05: truy cập chéo trả về 403) */
    private BoardingHouse loadOwned(Long id, Long landlordId) {
        BoardingHouse house = houseRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "BOARDING_HOUSE_NOT_FOUND",
                        "Không tìm thấy khu trọ"));
        if (!house.isOwnedBy(landlordId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "NOT_BOARDING_HOUSE_OWNER",
                    "Bạn không phải chủ của khu trọ này");
        }
        return house;
    }

    private static void applyBankAccount(BoardingHouse house, BoardingHouseRequest request) {
        String bin = blankToNull(request.bankBin());
        String accountNo = blankToNull(request.bankAccountNo());
        String accountName;
        try {
            accountName = BankAccountNames.normalize(request.bankAccountName());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_BANK_ACCOUNT_NAME", ex.getMessage());
        }
        boolean any = bin != null || accountNo != null || accountName != null;
        boolean all = bin != null && accountNo != null && accountName != null;
        if (any && !all) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "BANK_ACCOUNT_INCOMPLETE",
                    "Thông tin ngân hàng phải khai đủ mã ngân hàng, số tài khoản và tên chủ tài khoản, hoặc để trống cả ba");
        }
        house.setBankAccount(bin, accountNo == null ? null : accountNo.toUpperCase(Locale.ROOT), accountName);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}