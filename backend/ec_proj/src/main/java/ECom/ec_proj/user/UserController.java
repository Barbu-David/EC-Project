package ECom.ec_proj.user;

import ECom.ec_proj.user.dto.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // Register new user
    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@RequestBody RegisterRequest request) {
        User registeredUser = userService.registerUser(
                request.getUsername(),
                request.getEmail(),
                request.getPassword()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(new UserResponse(registeredUser));
    }

    // Sign in
    @PostMapping("/login")
    public ResponseEntity<UserResponse> login(@RequestBody LoginRequest request) {
            User authenticatedUser = userService.authenticateUser(
            request.getUsername(),
            request.getPassword()
            );

    return ResponseEntity.ok(new UserResponse(authenticatedUser));
    }

    // Fetch account details
    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUserProfile(@PathVariable Long id) {
        User user = userService.getUserById(id);
        return ResponseEntity.ok(new UserResponse(user));
    }

    // Edit account details
    @PutMapping("/{id}")
    public ResponseEntity<UserResponse> updateProfile(
            @PathVariable Long id,
            @RequestBody UpdateUserRequest request
    ) {
        User updatedUser = userService.updateUserProfile(id, request);
        return ResponseEntity.ok(new UserResponse(updatedUser));
    }

    @GetMapping
    public ResponseEntity<List<AdminUserResponse>> getAllUsers() {
        List<AdminUserResponse> users = userService.getAllUsers().stream()
                .map(u -> new AdminUserResponse(u.getId(), u.getUsername(), u.getEmail(), u.checkAdmin()))
                .toList();
        return ResponseEntity.ok(users);
    }

    @PutMapping("/{id}/admin")
    public ResponseEntity<AdminUserResponse> updateAdminStatus(
            @PathVariable Long id,
            @RequestParam boolean isAdmin
    ) {
        User updated = userService.setAdminStatus(id, isAdmin);
        return ResponseEntity.ok(new AdminUserResponse(
                updated.getId(), updated.getUsername(), updated.getEmail(), updated.checkAdmin()
        ));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    public record AdminUserResponse(Long id, String username, String email, boolean isAdmin) {}
}