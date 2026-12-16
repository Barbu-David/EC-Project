package ECom.ec_proj.order;

import ECom.ec_proj.cart.CartService;
import ECom.ec_proj.address.AddressInput;
import ECom.ec_proj.order.dto.CheckoutRequest;
import ECom.ec_proj.order.dto.CheckoutResponse;
import ECom.ec_proj.payment.PaymentGateway;
import ECom.ec_proj.product.Product;
import ECom.ec_proj.product.ProductRepository;
import ECom.ec_proj.user.User;
import ECom.ec_proj.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** A7 stock management and the payment confirmation that drives it (A6). Stripe is mocked. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class StockTests {

    @Autowired private OrderService orderService;
    @Autowired private CartService cartService;
    @Autowired private UserService userService;
    @Autowired private ProductRepository productRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private JdbcTemplate jdbc;

    @MockitoBean private PaymentGateway paymentGateway;

    @BeforeEach
    void mockStripe() {
        when(paymentGateway.createPayment(anyLong(), anyLong())).thenAnswer(inv ->
                new PaymentGateway.CreatedPayment("pi_" + inv.getArgument(1), "secret_" + inv.getArgument(1)));
    }

    // ---------------------------------------------------------------- helpers

    private User customer(String name) {
        return userService.registerUser(name, name + "@example.com", "password-123");
    }

    private Product product(String name, int stock) {
        return productRepository.save(new Product(name, "test product", 1_000, stock));
    }

    private void addToCart(User user, Product product, int quantity) {
        Long cartId = cartService.getOrCreateUserCart(user.getId()).id();
        cartService.addItem(cartId, user.getId(), product.getId(), quantity);
    }

    private CheckoutResponse checkout(User user) {
        AddressInput address = new AddressInput("Romania", "Cluj-Napoca", "400000", "Strada Lunga", "1", null);
        return orderService.checkout(user.getId(), new CheckoutRequest(null, address, false, DeliveryMethod.STANDARD, null));
    }

    // read straight from the table, not from Hibernate's cache
    private int stockInDb(Product product) {
        return jdbc.queryForObject("select stock from products where id = ?", Integer.class, product.getId());
    }

    private OrderStatus statusOf(CheckoutResponse order) {
        return orderRepository.findById(order.orderId()).orElseThrow().getStatus();
    }

    // ---------------------------------------------------------------- tests

    @Test
    void stockDecreasesOnlyWhenPaymentIsConfirmed() {
        User ana = customer("ana");
        Product mug = product("Mug", 5);
        addToCart(ana, mug, 2);

        CheckoutResponse order = checkout(ana);
        assertThat(statusOf(order)).isEqualTo(OrderStatus.NEW);
        assertThat(stockInDb(mug)).isEqualTo(5);

        orderService.markOrderPaid(order.orderId());

        assertThat(statusOf(order)).isEqualTo(OrderStatus.PAID);
        assertThat(stockInDb(mug)).isEqualTo(3);
        assertThat(cartService.getOrCreateUserCart(ana.getId()).items()).isEmpty();
    }

    @Test
    void repeatedWebhookDoesNotTakeStockTwice() {
        User ana = customer("ana");
        Product mug = product("Mug", 5);
        addToCart(ana, mug, 2);
        CheckoutResponse order = checkout(ana);

        orderService.markOrderPaid(order.orderId());
        orderService.markOrderPaid(order.orderId());

        assertThat(stockInDb(mug)).isEqualTo(3);
    }

    @Test
    void secondCustomerCannotCheckOutTheLastUnitWhileItIsHeld() {
        User ana = customer("ana");
        User ben = customer("ben");
        Product lamp = product("Lamp", 1);
        addToCart(ana, lamp, 1);
        addToCart(ben, lamp, 1);

        checkout(ana);

        assertThatThrownBy(() -> checkout(ben))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("no longer available");
    }

    @Test
    void lastUnitPaidByTwoCustomersGoesToOnlyOneAndTheOtherIsRefunded() {
        User ana = customer("ana");
        User ben = customer("ben");
        Product lamp = product("Lamp", 2);
        addToCart(ana, lamp, 1);
        addToCart(ben, lamp, 1);
        CheckoutResponse anaOrder = checkout(ana);
        CheckoutResponse benOrder = checkout(ben);

        // one unit disappears after both started paying (e.g. the admin corrected the stock)
        jdbc.update("update products set stock = 1 where id = ?", lamp.getId());

        orderService.markOrderPaid(anaOrder.orderId());
        orderService.markOrderPaid(benOrder.orderId());

        assertThat(statusOf(anaOrder)).isEqualTo(OrderStatus.PAID);
        assertThat(statusOf(benOrder)).isEqualTo(OrderStatus.CANCELLED);
        assertThat(stockInDb(lamp)).isZero();
        verify(paymentGateway).refund("pi_" + benOrder.orderId());
        verify(paymentGateway, never()).refund("pi_" + anaOrder.orderId());
    }

    @Test
    void failedStockCheckPutsBackItemsAlreadyTaken() {
        User ana = customer("ana");
        Product cup = product("Cup", 10);
        Product pot = product("Pot", 1);
        addToCart(ana, cup, 3);
        addToCart(ana, pot, 1);
        CheckoutResponse order = checkout(ana);

        jdbc.update("update products set stock = 0 where id = ?", pot.getId());
        orderService.markOrderPaid(order.orderId());

        assertThat(statusOf(order)).isEqualTo(OrderStatus.CANCELLED);
        assertThat(stockInDb(cup)).isEqualTo(10);
        assertThat(stockInDb(pot)).isZero();
    }

    @Test
    void cancellingAPaidOrderRestoresStockAndRefunds() {
        User ana = customer("ana");
        Product mug = product("Mug", 5);
        addToCart(ana, mug, 2);
        CheckoutResponse order = checkout(ana);
        orderService.markOrderPaid(order.orderId());
        assertThat(stockInDb(mug)).isEqualTo(3);

        orderService.updateStatus(order.orderId(), OrderStatus.SHIPPED);
        orderService.updateStatus(order.orderId(), OrderStatus.CANCELLED);

        assertThat(statusOf(order)).isEqualTo(OrderStatus.CANCELLED);
        assertThat(stockInDb(mug)).isEqualTo(5);
        verify(paymentGateway).refund("pi_" + order.orderId());
    }

    @Test
    void cancellingAnUnpaidOrderDoesNotChangeStock() {
        User ana = customer("ana");
        Product mug = product("Mug", 5);
        addToCart(ana, mug, 2);
        CheckoutResponse order = checkout(ana);

        orderService.updateStatus(order.orderId(), OrderStatus.CANCELLED);

        assertThat(stockInDb(mug)).isEqualTo(5);
        verify(paymentGateway, never()).refund(anyString());
    }

    @Test
    void adminCannotMarkPaidOrSkipStatuses() {
        User ana = customer("ana");
        Product mug = product("Mug", 5);
        addToCart(ana, mug, 1);
        CheckoutResponse order = checkout(ana);

        // A6: only the payment processor confirms payment
        assertThatThrownBy(() -> orderService.updateStatus(order.orderId(), OrderStatus.PAID))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> orderService.updateStatus(order.orderId(), OrderStatus.SHIPPED))
                .isInstanceOf(ResponseStatusException.class);

        orderService.markOrderPaid(order.orderId());
        orderService.updateStatus(order.orderId(), OrderStatus.SHIPPED);
        orderService.updateStatus(order.orderId(), OrderStatus.DELIVERED);
        assertThatThrownBy(() -> orderService.updateStatus(order.orderId(), OrderStatus.CANCELLED))
                .isInstanceOf(ResponseStatusException.class);
        assertThat(stockInDb(mug)).isEqualTo(4);
    }

    @Test
    void paymentForAReplacedCheckoutIsRefundedNotCounted() {
        User ana = customer("ana");
        Product mug = product("Mug", 5);
        addToCart(ana, mug, 1);
        CheckoutResponse first = checkout(ana);
        CheckoutResponse second = checkout(ana); // starting again cancels the first unpaid order

        assertThat(statusOf(first)).isEqualTo(OrderStatus.CANCELLED);

        orderService.markOrderPaid(first.orderId());

        assertThat(statusOf(first)).isEqualTo(OrderStatus.CANCELLED);
        assertThat(stockInDb(mug)).isEqualTo(5);
        verify(paymentGateway).refund("pi_" + first.orderId());

        orderService.markOrderPaid(second.orderId());
        assertThat(stockInDb(mug)).isEqualTo(4);
    }
}
