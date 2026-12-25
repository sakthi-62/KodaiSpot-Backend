
package web.HotelBooking.controller;

import web.HotelBooking.Entity.RoomEntity;
import web.HotelBooking.Entity.RoomImage;
import web.HotelBooking.JPA.RoomRepository;
import web.HotelBooking.JPA.RoomImageRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

@RestController
@RequestMapping("/api/admin/rooms")
@CrossOrigin(origins = {
        "http://localhost:5173",
        "http://localhost:5174"
})
public class AdminRoomController {

    private final RoomRepository roomRepository;
    private final RoomImageRepository roomImageRepository;

    @Value("${app.upload.room-images:uploads/room-images}")
    private String uploadDirectory;

    public AdminRoomController(
            RoomRepository roomRepository,
            RoomImageRepository roomImageRepository) {

        this.roomRepository = roomRepository;
        this.roomImageRepository = roomImageRepository;
    }

    // GET ALL ROOMS FOR ADMIN
    // Supports both /rooms and /all
    @GetMapping({"/rooms", "/all"})
    public List<RoomEntity> getAllRooms() {
        return roomRepository.findAll();
    }

    // ADD NEW ROOM WITH IMAGES
    @PostMapping(consumes = "multipart/form-data")
    @Transactional(rollbackFor = Exception.class)
    public ResponseEntity<?> addRoom(
            @RequestParam String roomName,
            @RequestParam String location,
            @RequestParam Integer amount,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String amenities,
            @RequestParam(required = false) List<MultipartFile> images) {

        List<Path> savedFiles = new ArrayList<>();

        try {
            // Validate room details
            if (roomName == null || roomName.isBlank()) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "Room name is required."));
            }

            if (location == null || location.isBlank()) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "Location is required."));
            }

            if (amount == null || amount <= 0) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "Enter a valid room price."));
            }

            // Validate image count
            if (images != null && images.size() > 5) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "Maximum 5 images allowed."));
            }

            // Validate all images before saving
            if (images != null) {
                for (MultipartFile image : images) {

                    if (image == null || image.isEmpty()) {
                        continue;
                    }

                    if (image.getSize() > 5 * 1024 * 1024) {
                        return ResponseEntity.badRequest()
                                .body(Map.of("message",
                                        "Each image must be 5 MB or smaller."));
                    }

                    String contentType = image.getContentType();

                    if (contentType == null ||
                            !Set.of("image/jpeg", "image/png", "image/webp")
                                    .contains(contentType.toLowerCase(Locale.ROOT))) {

                        return ResponseEntity.badRequest()
                                .body(Map.of("message",
                                        "Only JPG, PNG and WEBP images are allowed."));
                    }
                }
            }

            // Save room details in MySQL
            RoomEntity room = new RoomEntity();

            room.setRoomName(roomName.trim());
            room.setLocation(location.trim());
            room.setAmount(amount);
            room.setActive(true);
            room.setDescription(description == null ? "" : description.trim());
            room.setAmenities(amenities == null ? "" : amenities.trim());

            RoomEntity savedRoom = roomRepository.saveAndFlush(room);

            // Save images
            if (images != null && !images.isEmpty()) {

                Path uploadPath = Paths.get(uploadDirectory)
                        .toAbsolutePath()
                        .normalize();

                Files.createDirectories(uploadPath);

                for (MultipartFile image : images) {

                    if (image == null || image.isEmpty()) {
                        continue;
                    }

                    String contentType = image.getContentType()
                            .toLowerCase(Locale.ROOT);

                    String extension = switch (contentType) {
                        case "image/jpeg" -> ".jpg";
                        case "image/png" -> ".png";
                        case "image/webp" -> ".webp";
                        default -> throw new IllegalArgumentException(
                                "Invalid image type.");
                    };

                    String filename = UUID.randomUUID() + extension;

                    Path destination = uploadPath.resolve(filename).normalize();

                    if (!destination.startsWith(uploadPath)) {
                        throw new IllegalArgumentException("Invalid file path.");
                    }

                    Files.copy(
                            image.getInputStream(),
                            destination,
                            StandardCopyOption.REPLACE_EXISTING
                    );

                    savedFiles.add(destination);

                    RoomImage roomImage = new RoomImage();
                    roomImage.setRoomId(savedRoom.getId());
                    roomImage.setImageUrl(filename);

                    roomImageRepository.save(roomImage);
                }
            }

            return ResponseEntity.ok(Map.of(
                    "message", "Room and images saved successfully.",
                    "roomId", savedRoom.getId(),
                    "roomName", savedRoom.getRoomName()
            ));

        } catch (Exception e) {

            // Remove uploaded files if saving fails
            for (Path file : savedFiles) {
                try {
                    Files.deleteIfExists(file);
                } catch (IOException cleanupError) {
                    e.addSuppressed(cleanupError);
                }
            }

            // Rethrow so the database transaction can roll back
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to save room.",
                    e
            );
        }
    }

    // EDIT ROOM DETAILS
    @PutMapping("/{id}")
    public ResponseEntity<?> updateRoom(
            @PathVariable Integer id,
            @RequestBody RoomEntity updatedRoom) {

        Optional<RoomEntity> optionalRoom = roomRepository.findById(id);

        if (optionalRoom.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Room not found."));
        }

        if (updatedRoom.getRoomName() == null ||
                updatedRoom.getRoomName().isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Room name is required."));
        }

        if (updatedRoom.getLocation() == null ||
                updatedRoom.getLocation().isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Location is required."));
        }

        if (updatedRoom.getAmount() == null ||
                updatedRoom.getAmount() <= 0) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Enter a valid room price."));
        }

        RoomEntity room = optionalRoom.get();

        room.setRoomName(updatedRoom.getRoomName().trim());
        room.setLocation(updatedRoom.getLocation().trim());
        room.setAmount(updatedRoom.getAmount());

        // Update description and amenities
        room.setDescription(
                updatedRoom.getDescription() == null
                        ? ""
                        : updatedRoom.getDescription().trim()
        );

        room.setAmenities(
                updatedRoom.getAmenities() == null
                        ? ""
                        : updatedRoom.getAmenities().trim()
        );

        RoomEntity savedRoom = roomRepository.save(room);

        return ResponseEntity.ok(savedRoom);
    }

    // ENABLE / DISABLE ROOM
    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateRoomStatus(
            @PathVariable Integer id,
            @RequestBody Map<String, Boolean> request) {

        Optional<RoomEntity> optionalRoom = roomRepository.findById(id);

        if (optionalRoom.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Room not found."));
        }

        Boolean active = request.get("active");

        if (active == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Active status is required."));
        }

        RoomEntity room = optionalRoom.get();
        room.setActive(active);

        roomRepository.save(room);

        return ResponseEntity.ok(Map.of(
                "message", active
                        ? "Room enabled successfully."
                        : "Room disabled successfully.",
                "roomId", room.getId(),
                "active", room.isActive()
        ));
    }
}
