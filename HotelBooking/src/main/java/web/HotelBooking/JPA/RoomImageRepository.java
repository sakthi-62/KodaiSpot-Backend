
package web.HotelBooking.JPA;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import web.HotelBooking.Entity.RoomImage;

public interface RoomImageRepository
        extends JpaRepository<RoomImage, Integer> {

    // Get all image URLs for a particular room
    @Query(value = """
            SELECT image_url
            FROM room_images
            WHERE room_id = :roomId
            ORDER BY id
            """, nativeQuery = true)
    List<String> findImageUrlsByRoomId(
            @Param("roomId") Integer roomId
    );
}
