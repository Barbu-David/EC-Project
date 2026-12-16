package ECom.ec_proj.product.dto;

import jakarta.validation.constraints.*;

import java.util.List;

public record ProductRequest(
        @NotBlank @Size(max = 255) String name,
        @NotBlank @Size(max = 2000) String description,
        @NotNull @PositiveOrZero Long priceCents,
        @NotNull @PositiveOrZero Integer stock,
        @Size(max = 10) List<@NotBlank String> images,
        Long categoryId   // optional
) {}
