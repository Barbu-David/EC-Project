package ECom.ec_proj.order.dto;

import ECom.ec_proj.address.AddressInput;
import ECom.ec_proj.order.DeliveryMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/** The customer is the logged-in user (from the session), so no userId is sent. */
public record CheckoutRequest(
        Long savedAddressId,              // either a saved address...
        @Valid AddressInput newAddress,   // ...or a new one
        boolean saveAddress,
        @NotNull DeliveryMethod deliveryMethod,
        String discountCode               // optional
) {}
