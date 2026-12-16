package ECom.ec_proj.order;

import ECom.ec_proj.cart.CartItem;
import ECom.ec_proj.code.DiscountCode;

import java.util.List;

/**
 * The price of an order, in cents. Totals are only computed here, so the summary shown at
 * checkout and the amount charged are always the same.
 */
public record OrderTotals(long subtotalCents, long discountCents, long deliveryCents, long totalCents) {

    public static OrderTotals calculate(List<CartItem> items, DiscountCode code, DeliveryMethod delivery) {
        long subtotal = items.stream()
                .mapToLong(item -> item.getProduct().getPriceCents() * item.getQuantity())
                .sum();
        return of(subtotal, code, delivery);
    }

    /** The discount applies to the products only, never to the delivery cost. */
    public static OrderTotals of(long subtotalCents, DiscountCode code, DeliveryMethod delivery) {
        long discount = code == null ? 0 : code.discountFor(subtotalCents);
        long deliveryCost = delivery.getCostCents();
        return new OrderTotals(subtotalCents, discount, deliveryCost, subtotalCents - discount + deliveryCost);
    }
}
