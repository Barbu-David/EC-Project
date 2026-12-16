package ECom.ec_proj.order.dto;

import ECom.ec_proj.order.Order;
import ECom.ec_proj.order.OrderItem;
import ECom.ec_proj.order.OrderStatus;

import java.time.LocalDateTime;
import java.util.List;

/** An order as shown to its customer (A8) and in the admin panel (A9). Amounts in cents. */
public record OrderResponse(
        Long id,
        OrderStatus status,
        List<OrderStatus> allowedNextStatuses,
        LocalDateTime placedAt,
        String username,
        String email,
        String shippingAddress,
        String deliveryMethod,
        List<Item> items,
        long subtotalCents,
        String discountCode,
        long discountCents,
        long deliveryCents,
        long totalCents
) {
    public record Item(Long productId, String productName, int quantity, long unitPriceCents, long lineTotalCents) {
        static Item from(OrderItem i) {
            return new Item(i.getProduct().getId(), i.getProduct().getName(), i.getQuantity(),
                    i.getUnitPriceCents(), i.getLineTotalCents());
        }
    }

    public static OrderResponse from(Order o) {
        return new OrderResponse(
                o.getId(),
                o.getStatus(),
                o.getStatus().adminTransitions().stream().sorted().toList(),
                o.getPlacedAt(),
                o.getUser().getUsername(),
                o.getUser().getEmail(),
                o.getShippingAddress().toSingleLine(),
                o.getDeliveryMethod().getLabel(),
                o.getItems().stream().map(Item::from).toList(),
                o.getSubtotalCents(),
                o.getDiscountCode() == null ? null : o.getDiscountCode().getCode(),
                o.getDiscountCents(),
                o.getDeliveryCents(),
                o.getTotalCents()
        );
    }
}
