package ECom.ec_proj.cart.dto;

import java.util.List;

public record CartResponse(
        Long id,
        Long userId,
        List<CartItemResponse> items,
        int totalItems,
        long totalPriceCents
) {}