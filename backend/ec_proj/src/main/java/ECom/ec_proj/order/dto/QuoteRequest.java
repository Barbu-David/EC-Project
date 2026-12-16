package ECom.ec_proj.order.dto;

import ECom.ec_proj.order.DeliveryMethod;
import jakarta.validation.constraints.NotNull;

public record QuoteRequest(
        @NotNull DeliveryMethod deliveryMethod,
        String discountCode   // optional
) {}
