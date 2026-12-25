
package web.HotelBooking.controller;

import web.HotelBooking.DAO.AdminLoginRequest;
import web.HotelBooking.DAO.AdminLoginResponse;
import web.HotelBooking.Entity.Admin;
import web.HotelBooking.JPA.AdminRepository;
import web.HotelBooking.security.JwtService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/auth")
public class AdminAuthController {

    private final AuthenticationManager authenticationManager;
    private final AdminRepository adminRepository;
    private final JwtService jwtService;

    public AdminAuthController(
            AuthenticationManager authenticationManager,
            AdminRepository adminRepository,
            JwtService jwtService) {

        this.authenticationManager = authenticationManager;
        this.adminRepository = adminRepository;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public AdminLoginResponse login(
            @Valid @RequestBody AdminLoginRequest request) {

        String email = request.email().trim().toLowerCase();

        // Verify admin email and password
        Authentication authentication =
                authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                email,
                                request.password()
                        )
                );

        // Find admin details
        Admin admin = adminRepository
                .findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid email or password"
                ));

        // Check admin account status
        if (!admin.isEnabled()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Admin account is disabled"
            );
        }

        // Generate JWT token
        String token = jwtService.generateToken(
                admin.getEmail(),
                admin.getRole()
        );

        // Return login response
        return new AdminLoginResponse(
                token,
                admin.getEmail(),
                admin.getRole()
        );
    }
}
