package vn.rikkeijb.renti.house_service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;
import vn.rikkeijb.renti.house_service.common.id.SnowflakeId;

@Entity
@Table(name = "amenities")
public class Amenity {

    @Id
    @SnowflakeId
    private Long id;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(nullable = false, length = 50)
    private String icon;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Amenity() {
    }

    public Amenity(String name, String icon) {
        this.name = name;
        this.icon = icon;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getIcon() { return icon; }
    public Instant getCreatedAt() { return createdAt; }

    public void update(String name, String icon) {
        this.name = name;
        this.icon = icon;
    }
}