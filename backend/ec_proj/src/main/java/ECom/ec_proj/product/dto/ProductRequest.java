package ECom.ec_proj.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.List;

public record ProductRequest(

        @NotBlank
        String name,


        @NotNull
        String description,

        @NotNull
        @PositiveOrZero
        Long priceCents,

        @NotNull
        @PositiveOrZero
        Integer stock,

        List<String> images
) {}