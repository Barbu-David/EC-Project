package ECom.ec_proj.product.dto;

public record ProductResponse(
        Long id,
        String name,
        String description,
        long priceCents,
        int stock
) {}