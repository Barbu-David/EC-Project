package ECom.ec_proj.code.dto;

import ECom.ec_proj.code.DiscountType;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record DiscountCodeRequest(
        @NotBlank
        @Pattern(regexp = "[A-Za-z0-9]{3,30}", message = "Code must be 3-30 letters or digits")
        String code,

        @NotNull DiscountType type,

        // percent for PERCENTAGE, cents for FIXED_AMOUNT
        @Positive long value,

        @NotNull
        @FutureOrPresent(message = "Expiry date cannot be in the past")
        LocalDate expiresOn,

        @Positive Integer maxUses   // optional
) {}
