package ECom.ec_proj.user.dto;

import ECom.ec_proj.user.User;

public record UserResponse(
        Long id,
        String username,
        String email,
        boolean isAdmin
) {
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), user.checkAdmin());
    }
}
