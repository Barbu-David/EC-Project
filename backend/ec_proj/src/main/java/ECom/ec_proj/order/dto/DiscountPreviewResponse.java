package ECom.ec_proj.order.dto;

import java.math.BigDecimal;

public record DiscountPreviewResponse(
        String code,
        BigDecimal discountPercentage
) {}