package vn.rikkeijb.renti.house_service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;
import vn.rikkeijb.renti.house_service.common.id.SnowflakeId;

@Entity
@Table(name = "room_images")
public class RoomImage {

    @Id
    @SnowflakeId
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Column(nullable = false, length = 500)
    private String url;

    @Column(name = "public_id", nullable = false, length = 255)
    private String publicId;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected RoomImage() {
    }

    void changeSortOrder(int newOrder) {
        this.sortOrder = newOrder;
    }

    RoomImage(Room room, String url, String publicId, int sortOrder) {
        this.room = room;
        this.url = url;
        this.publicId = publicId;
        this.sortOrder = sortOrder;
    }

    public Long getId() { return id; }
    public Room getRoom() { return room; }
    public String getUrl() { return url; }
    public String getPublicId() { return publicId; }
    public Integer getSortOrder() { return sortOrder; }
    public Instant getCreatedAt() { return createdAt; }
}