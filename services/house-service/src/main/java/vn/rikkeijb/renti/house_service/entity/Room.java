package vn.rikkeijb.renti.house_service.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.annotations.UpdateTimestamp;
import vn.rikkeijb.renti.house_service.common.id.SnowflakeId;
import java.util.Optional;
import java.util.Comparator;
//import java.util.HashSet;
//import java.util.Set;

@Entity
@Table(name = "rooms")
@SQLRestriction("deleted_at IS NULL")
public class Room {

    @Id
    @SnowflakeId
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "boarding_house_id", nullable = false)
    private BoardingHouse boardingHouse;

    @Column(name = "room_number", nullable = false, length = 20)
    private String roomNumber;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(name = "area_m2", nullable = false, precision = 5, scale = 1)
    private BigDecimal areaM2;

    @Column(nullable = false)
    private Long price;

    @Column(nullable = false)
    private Long deposit;

    @Column(name = "max_occupants", nullable = false)
    private Integer maxOccupants;

    @Column(length = 5000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoomStatus status = RoomStatus.VACANT;

    @Enumerated(EnumType.STRING)
    @Column(name = "listing_status", nullable = false, length = 20)
    private ListingStatus listingStatus = ListingStatus.DRAFT;

    @Column(name = "reject_reason", length = 500)
    private String rejectReason;

    @Column(name = "published_at")
    private Instant publishedAt;

        @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "reviewed_by")
    private Long reviewedBy;

    @OneToMany(mappedBy = "room", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC")
    private List<RoomImage> images = new ArrayList<>();

    @ManyToMany
    @JoinTable(name = "room_amenities",
            joinColumns = @JoinColumn(name = "room_id"),
            inverseJoinColumns = @JoinColumn(name = "amenity_id"))
    private Set<Amenity> amenities = new HashSet<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    protected Room() {
    }

    public Room(BoardingHouse boardingHouse, String roomNumber, String title, BigDecimal areaM2,
                long price, long deposit, int maxOccupants, String description) {
        this.boardingHouse = boardingHouse;
        this.roomNumber = roomNumber;
        this.title = title;
        this.areaM2 = areaM2;
        this.price = price;
        this.deposit = deposit;
        this.maxOccupants = maxOccupants;
        this.description = description;
    }

    /** Ảnh mới xếp cuối danh sách; ảnh đầu tiên (sortOrder nhỏ nhất) là ảnh đại diện */
    public RoomImage addImage(String url, String publicId) {
        int nextOrder = images.stream().mapToInt(RoomImage::getSortOrder).max().orElse(-1) + 1;
        RoomImage image = new RoomImage(this, url, publicId, nextOrder);
        images.add(image);
        return image;
    }

    public void replaceAmenities(Collection<Amenity> newAmenities) {
        amenities.clear();
        amenities.addAll(newAmenities);
    }

    public void markDeleted(Instant now) {
        this.deletedAt = now;
    }

    public Long getId() { return id; }
    public BoardingHouse getBoardingHouse() { return boardingHouse; }
    public String getRoomNumber() { return roomNumber; }
    public String getTitle() { return title; }
    public BigDecimal getAreaM2() { return areaM2; }
    public Long getPrice() { return price; }
    public Long getDeposit() { return deposit; }
    public Integer getMaxOccupants() { return maxOccupants; }
    public String getDescription() { return description; }
    public RoomStatus getStatus() { return status; }
    public ListingStatus getListingStatus() { return listingStatus; }
    public String getRejectReason() { return rejectReason; }
    public Instant getPublishedAt() { return publishedAt; }
    public List<RoomImage> getImages() { return images; }
    public Set<Amenity> getAmenities() { return amenities; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getDeletedAt() { return deletedAt; }

        public void update(String roomNumber, String title, BigDecimal areaM2, long price, long deposit,
                       int maxOccupants, String description) {
        this.roomNumber = roomNumber;
        this.title = title;
        this.areaM2 = areaM2;
        this.price = price;
        this.deposit = deposit;
        this.maxOccupants = maxOccupants;
        this.description = description;
    }

    public void changeStatus(RoomStatus newStatus) {
        this.status = newStatus;
    }

    public Optional<RoomImage> removeImage(Long imageId) {
        Optional<RoomImage> image = images.stream().filter(i -> i.getId().equals(imageId)).findFirst();
        image.ifPresent(images::remove);   // orphanRemoval xóa dòng trong room_images
        return image;
    }

    /** orderedIds phải chứa đúng tất cả ảnh của phòng, mỗi ảnh một lần */
    public void reorderImages(java.util.List<Long> orderedIds) {
        Set<Long> current = new HashSet<>();
        images.forEach(i -> current.add(i.getId()));
        if (orderedIds.size() != images.size() || !current.equals(new HashSet<>(orderedIds))) {
            throw new IllegalArgumentException("Danh sách ảnh không khớp với ảnh hiện có của phòng");
        }
        for (int position = 0; position < orderedIds.size(); position++) {
            Long id = orderedIds.get(position);
            int order = position;
            images.stream().filter(i -> i.getId().equals(id)).findFirst().ifPresent(i -> i.changeSortOrder(order));
        }
        images.sort(Comparator.comparing(RoomImage::getSortOrder));
    }
    
    /** DRAFT hoặc REJECTED → PENDING; xóa lý do từ chối cũ */
    public void submitForReview(Instant now) {
        requireListing(ListingStatus.DRAFT, ListingStatus.REJECTED);
        this.listingStatus = ListingStatus.PENDING;
        this.rejectReason = null;
        this.submittedAt = now;
    }

    /** PENDING → APPROVED; giữ ngày đăng đầu tiên nếu tin từng được duyệt rồi quay lại chờ duyệt */
    public void approve(Long adminId, Instant now) {
        requireListing(ListingStatus.PENDING);
        this.listingStatus = ListingStatus.APPROVED;
        if (this.publishedAt == null) {
            this.publishedAt = now;
        }
        this.reviewedBy = adminId;
        this.reviewedAt = now;
    }

    public void reject(Long adminId, String reason, Instant now) {
        requireListing(ListingStatus.PENDING);
        this.listingStatus = ListingStatus.REJECTED;
        this.rejectReason = reason;
        this.reviewedBy = adminId;
        this.reviewedAt = now;
    }

    /** Chủ trọ gỡ tin (ẩn khỏi sàn): PENDING hoặc APPROVED → DRAFT */
    public void withdraw() {
        requireListing(ListingStatus.PENDING, ListingStatus.APPROVED);
        this.listingStatus = ListingStatus.DRAFT;
        this.publishedAt = null;
    }

    /** Tin đã duyệt bị sửa nội dung, giá hay ảnh: quay lại hàng chờ để Admin xem lại */
    public void contentChanged(Instant now) {
        if (this.listingStatus == ListingStatus.APPROVED) {
            this.listingStatus = ListingStatus.PENDING;
            this.submittedAt = now;
        }
    }

    private void requireListing(ListingStatus... allowed) {
        for (ListingStatus status : allowed) {
            if (this.listingStatus == status) {
                return;
            }
        }
        throw new IllegalStateException("Tin đang ở trạng thái " + listingStatus);
    }

    public Instant getSubmittedAt() { return submittedAt; }
    public Instant getReviewedAt() { return reviewedAt; }
    public Long getReviewedBy() { return reviewedBy; }

}