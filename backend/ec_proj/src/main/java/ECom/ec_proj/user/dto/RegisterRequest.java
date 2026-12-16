package ECom.ec_proj.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank
        @Size(min = 3, max = 50, message = "Username must be 3-50 characters")
        @Pattern(regexp = "[A-Za-z0-9._-]+", message = "Username may only contain letters, digits, '.', '_' and '-'")
        String username,

        @NotBlank
        @Email(message = "Email address is not valid")
        @Size(max = 254)
        String email,

        // bcrypt only uses the first 72 bytes of a password
        @NotBlank
        @Size(min = 8, max = 72, message = "Password must be 8-72 characters")
        String password
) {}
