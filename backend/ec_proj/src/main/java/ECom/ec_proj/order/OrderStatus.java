package ECom.ec_proj.order;

import java.util.Set;

/**
 * Order life cycle: NEW (created, unpaid) -> PAID -> SHIPPED -> DELIVERED, or CANCELLED.
 * NEW -> PAID happens only when Stripe confirms the payment (webhook), never by hand.
 */
public enum OrderStatus {
    NEW,
    PAID,
    SHIPPED,
    DELIVERED,
    CANCELLED;

    /** Statuses an administrator may move an order to from this one. */
    public Set<OrderStatus> adminTransitions() {
        return switch (this) {
            case NEW -> Set.of(CANCELLED);
            case PAID -> Set.of(SHIPPED, CANCELLED);
            case SHIPPED -> Set.of(DELIVERED, CANCELLED);
            case DELIVERED, CANCELLED -> Set.of();
        };
    }

    /** True once the payment was confirmed (and the order was not cancelled): it counts as a sale. */
    public boolean isPaid() {
        return this == PAID || this == SHIPPED || this == DELIVERED;
    }

    public static final Set<OrderStatus> PAID_STATUSES = Set.of(PAID, SHIPPED, DELIVERED);
}
