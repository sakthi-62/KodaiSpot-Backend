package web.HotelBooking.JPA;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import web.HotelBooking.Entity.RoomEntity;

public interface RoomRepository
        extends JpaRepository<RoomEntity, Integer> {

    List<RoomEntity> findByActiveTrue();
}