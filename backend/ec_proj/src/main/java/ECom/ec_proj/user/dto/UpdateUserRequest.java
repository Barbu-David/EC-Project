package ECom.ec_proj.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/** Profile changes. Every field is optional; changing the password requires the current one. */
public record UpdateUserRequest(
        @Email(message = "Email address is not valid")
        @Size(max = 254)
        String email,

        String currentPassword,

        @Size(min = 8, max = 72, message = "New password must be 8-72 characters")
        String newPassword
) {}
