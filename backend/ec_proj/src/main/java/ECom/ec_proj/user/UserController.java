package ECom.ec_proj.user;

import ECom.ec_proj.auth.AppUserPrincipal;
import ECom.ec_proj.user.dto.UpdateUserRequest;
import ECom.ec_proj.user.dto.UserResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** The logged-in user's own account. */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public UserResponse getProfile(@AuthenticationPrincipal AppUserPrincipal principal) {
        return UserResponse.from(userService.getUserById(principal.getId()));
    }

    @PutMapping("/me")
    public UserResponse updateProfile(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @Valid @RequestBody UpdateUserRequest request
    ) {
        return UserResponse.from(userService.updateUserProfile(principal.getId(), request));
    }
}
