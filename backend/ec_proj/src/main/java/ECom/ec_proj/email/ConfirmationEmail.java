package ECom.ec_proj.email;

import ECom.ec_proj.order.Order;
import ECom.ec_proj.order.OrderItem;

import java.util.Locale;

/** B6: the order confirmation email (plain text). */
public record ConfirmationEmail(String to, String subject, String text) {

    public static ConfirmationEmail forOrder(Order order) {
        StringBuilder text = new StringBuilder()
                .append("Hello ").append(order.getUser().getUsername()).append(",\n\n")
                .append("Thank you for your order! We received your payment for order #")
                .append(order.getId()).append(".\n\n");
        for (OrderItem item : order.getItems()) {
            text.append(item.getQuantity()).append(" x ").append(item.getProduct().getName())
                    .append("  ").append(money(item.getLineTotalCents())).append('\n');
        }
        text.append("\nSubtotal: ").append(money(order.getSubtotalCents())).append('\n');
        if (order.getDiscountCents() > 0) {
            text.append("Discount: -").append(money(order.getDiscountCents())).append('\n');
        }
        text.append("Delivery (").append(order.getDeliveryMethod().getLabel()).append("): ")
                .append(money(order.getDeliveryCents())).append('\n')
                .append("Total: ").append(money(order.getTotalCents())).append("\n\n")
                .append("Shipping to: ").append(order.getShippingAddress().toSingleLine()).append("\n\n")
                .append("Chess Corner");

        return new ConfirmationEmail(order.getUser().getEmail(),
                "Chess Corner order #" + order.getId() + " confirmed", text.toString());
    }

    private static String money(long cents) {
        return String.format(Locale.US, "$%d.%02d", cents / 100, cents % 100);
    }
}
