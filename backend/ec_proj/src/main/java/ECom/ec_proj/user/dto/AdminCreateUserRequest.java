package ECom.ec_proj.user.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record AdminCreateUserRequest(
        @Valid @NotNull RegisterRequest account,
        boolean isAdmin
) {}
