package ECom.ec_proj.order.dto;

import ECom.ec_proj.order.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderResponse(
        Long id,
        OrderStatus status,
        BigDecimal totalPrice,
        String discountCode,
        LocalDateTime placedAt,
        String clientSecret
) {}