package ECom.ec_proj.order.dto;

import jakarta.validation.constraints.NotNull;

public record CheckoutRequest(
        @NotNull Long userId,
        Long savedAddressId,      // either savedAddressId OR newAddress
        AddressInput newAddress,
        boolean saveAddress,
        String discountCode       // opt
) {}