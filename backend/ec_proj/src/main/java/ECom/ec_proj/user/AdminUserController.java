package ECom.ec_proj.user;

import ECom.ec_proj.auth.AppUserPrincipal;
import ECom.ec_proj.user.dto.AdminCreateUserRequest;
import ECom.ec_proj.user.dto.UserResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** User management. /api/admin/** is restricted to ROLE_ADMIN in SecurityConfig. */
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public List<UserResponse> getAllUsers() {
        return userService.getAllUsers().stream().map(UserResponse::from).toList();
    }

    @PostMapping
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody AdminCreateUserRequest request) {
        User user = userService.registerUser(
                request.account().username(), request.account().email(), request.account().password());
        if (request.isAdmin()) {
            user = userService.setAdminStatus(user.getId(), true);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.from(user));
    }

    @PutMapping("/{id}/admin")
    public UserResponse updateAdminStatus(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @PathVariable Long id,
            @RequestParam boolean isAdmin
    ) {
        if (id.equals(principal.getId()) && !isAdmin) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot remove your own administrator role.");
        }
        return UserResponse.from(userService.setAdminStatus(id, isAdmin));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @PathVariable Long id
    ) {
        if (id.equals(principal.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot delete your own account.");
        }
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }
}
