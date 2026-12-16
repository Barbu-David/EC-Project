package ECom.ec_proj.order.dto;

import ECom.ec_proj.order.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record AdminOrderResponse(
        Long id,
        String username,
        String userEmail,
        OrderStatus status,
        BigDecimal totalPrice,
        String discountCode,
        LocalDateTime placedAt,
        String shippingAddress,
        List<AdminOrderItemResponse> items
) {
    public record AdminOrderItemResponse(
            String productName,
            int quantity,
            BigDecimal pricePerUnit
    ) {}
}