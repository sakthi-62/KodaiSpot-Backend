
package web.HotelBooking.controller;

import java.util.List;
import java.util.Map;
import java.util.HashMap;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import web.HotelBooking.Entity.GuestDetails;
import web.HotelBooking.Entity.RoomEntity;
import web.HotelBooking.JPA.GuestDetailsRepository;
import web.HotelBooking.JPA.RoomRepository;
import web.HotelBooking.JPA.RoomImageRepository;

@RestController
@RequestMapping("/api/rooms")
@CrossOrigin(origins = {
        "http://localhost:5173",
        "http://localhost:5174"
})
public class RoomController {

    private final RoomRepository repository;
    private final RoomImageRepository roomImageRepository;
    private final GuestDetailsRepository guestDetailsRepository;

    public RoomController(
            RoomRepository repository,
            RoomImageRepository roomImageRepository,
            GuestDetailsRepository guestDetailsRepository) {

        this.repository = repository;
        this.roomImageRepository = roomImageRepository;
        this.guestDetailsRepository = guestDetailsRepository;
    }

    // GET ALL ROOMS
    @GetMapping("/admin/all")
    public List<RoomEntity> getAllRoomsForAdmin() {
        return repository.findAll();
    }

    @GetMapping("/rooms")
    public List<RoomEntity> getRooms() {
        return repository.findByActiveTrue();
    }
    // GET ROOM BY ID
    @GetMapping("/{id}")
    public ResponseEntity<?> getRoomById(@PathVariable Integer id) {

        return repository.findById(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // GET ROOM IMAGES
    @GetMapping("/{id}/images")
    public List<String> getRoomImages(@PathVariable Integer id) {
        return roomImageRepository.findImageUrlsByRoomId(id);
    }

    // EDIT ROOM
    @PutMapping("/{id}")
    public ResponseEntity<?> updateRoom(
            @PathVariable Integer id,
            @RequestBody Map<String, Object> request) {

        RoomEntity room = repository.findById(id).orElse(null);

        if (room == null) {
            return ResponseEntity.notFound().build();
        }

        try {
            if (request.containsKey("roomName")) {
                String roomName = String.valueOf(request.get("roomName")).trim();

                if (roomName.isEmpty()) {
                    return ResponseEntity.badRequest()
                            .body(Map.of("message", "Room name cannot be empty"));
                }

                room.setRoomName(roomName);
            }

            if (request.containsKey("location")) {
                String location = String.valueOf(request.get("location")).trim();

                if (location.isEmpty()) {
                    return ResponseEntity.badRequest()
                            .body(Map.of("message", "Location cannot be empty"));
                }

                room.setLocation(location);
            }

            if (request.containsKey("amount")) {
                Integer amount = Integer.valueOf(
                        String.valueOf(request.get("amount"))
                );

                if (amount <= 0) {
                    return ResponseEntity.badRequest()
                            .body(Map.of("message", "Price must be greater than zero"));
                }

                room.setAmount(amount);
            }

            RoomEntity savedRoom = repository.save(room);

            return ResponseEntity.ok(savedRoom);

        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid room price"));
        }
    }

    // ENABLE / DISABLE ROOM
    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateRoomStatus(
            @PathVariable Integer id,
            @RequestBody Map<String, Boolean> request) {

        RoomEntity room = repository.findById(id).orElse(null);

        if (room == null) {
            return ResponseEntity.notFound().build();
        }

        Boolean active = request.get("active");

        if (active == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Active status is required"));
        }

        room.setActive(active);

        RoomEntity savedRoom = repository.save(room);

        return ResponseEntity.ok(savedRoom);
    }

    // SAVE GUEST DETAILS
    @PostMapping("/guestDetils")
    public ResponseEntity<Map<String, Object>> saveGuest(
            @RequestBody GuestDetails guestDetails) {

        guestDetails.setId(null);
        guestDetails.setOtpVerified(false);
        guestDetails.setBookingStatus("PENDING_OTP");

        GuestDetails savedGuest =
                guestDetailsRepository.saveAndFlush(guestDetails);

        Long guestId = savedGuest.getId();

        Map<String, Object> response = new HashMap<>();
        response.put("id", guestId);
        response.put("message", "Guest saved successfully");

        return ResponseEntity.ok(response);
    }
}
