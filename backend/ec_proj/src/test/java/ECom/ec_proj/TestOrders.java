package ECom.ec_proj;

import ECom.ec_proj.address.AddressDetails;
import ECom.ec_proj.order.*;
import ECom.ec_proj.product.Product;
import ECom.ec_proj.user.User;

import java.time.LocalDateTime;

/** Builds orders directly (without checkout and Stripe) for tests that need past purchases. */
public final class TestOrders {

    private TestOrders() {
    }

    public static Order order(User user, Product product, int quantity, OrderStatus status, LocalDateTime placedAt) {
        long subtotal = product.getPriceCents() * quantity;
        AddressDetails address = new AddressDetails("Romania", "Cluj-Napoca", "400000", "Strada Lunga", "1", null);
        Order order = new Order(user, address, DeliveryMethod.STANDARD, null,
                OrderTotals.of(subtotal, null, DeliveryMethod.STANDARD));
        order.addItem(new OrderItem(product, quantity, product.getPriceCents()));
        order.setStatus(status);
        order.setPlacedAt(placedAt);
        return order;
    }
}
