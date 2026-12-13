package ECom.ec_proj.cart.dto;

public record CartItemResponse(
        Long productId,
        String productName,
        long unitPriceCents,
        int quantity,
        long lineTotalCents,
        String thumbnailUrl
) {}