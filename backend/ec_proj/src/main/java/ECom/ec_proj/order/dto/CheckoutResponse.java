package ECom.ec_proj.order.dto;

/** clientSecret is what Stripe.js needs to show the card form for this order's payment. */
public record CheckoutResponse(Long orderId, long totalCents, String clientSecret) {}
