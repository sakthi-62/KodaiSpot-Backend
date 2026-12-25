package web.HotelBooking.Entity;

import jakarta.persistence.*;

@Entity
@Table(name = "room_entity")
public class RoomEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getAmenities() {
        return amenities;
    }

    public void setAmenities(String amenities) {
        this.amenities = amenities;
    }

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(columnDefinition = "TEXT")
    private String amenities;

    @Column(name = "RoomName")
    private String roomName;

    @Column(name = "Location")
    private String location;

    @Column(name = "Amount")
    private Integer amount;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    public RoomEntity() {
    }

    public Integer getId() {
        return id;
    }

    public String getRoomName() {
        return roomName;
    }

    public String getLocation() {
        return location;
    }

    public Integer getAmount() {
        return amount;
    }

    public boolean isActive() {
        return active;
    }

    public void setRoomName(String roomName) {
        this.roomName = roomName;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public void setAmount(Integer amount) {
        this.amount = amount;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}