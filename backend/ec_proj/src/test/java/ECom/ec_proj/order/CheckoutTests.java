package ECom.ec_proj.order;

import ECom.ec_proj.address.AddressInput;
import ECom.ec_proj.cart.CartService;
import ECom.ec_proj.code.DiscountCode;
import ECom.ec_proj.code.DiscountCodeRepository;
import ECom.ec_proj.code.DiscountType;
import ECom.ec_proj.order.dto.CheckoutRequest;
import ECom.ec_proj.order.dto.CheckoutResponse;
import ECom.ec_proj.order.dto.QuoteRequest;
import ECom.ec_proj.order.dto.QuoteResponse;
import ECom.ec_proj.payment.PaymentGateway;
import ECom.ec_proj.product.Product;
import ECom.ec_proj.product.ProductRepository;
import ECom.ec_proj.user.User;
import ECom.ec_proj.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** A5 checkout totals, B5 discount codes and A8 order history. Stripe is mocked. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CheckoutTests {

    @Autowired private OrderService orderService;
    @Autowired private CartService cartService;
    @Autowired private UserService userService;
    @Autowired private ProductRepository productRepository;
    @Autowired private DiscountCodeRepository discountCodeRepository;
    @Autowired private OrderRepository orderRepository;

    @MockitoBean private PaymentGateway paymentGateway;

    private User customer;

    @BeforeEach
    void setUp() {
        when(paymentGateway.createPayment(anyLong(), anyLong())).thenAnswer(inv ->
                new PaymentGateway.CreatedPayment("pi_" + inv.getArgument(1), "secret"));

        // a cart worth $100.00
        customer = userService.registerUser("lena", "lena@example.com", "password-123");
        Product set = productRepository.save(new Product("Chess set", "test", 4_000, 10));
        Product book = productRepository.save(new Product("Chess book", "test", 2_000, 10));
        Long cartId = cartService.getOrCreateUserCart(customer.getId()).id();
        cartService.addItem(cartId, customer.getId(), set.getId(), 2);
        cartService.addItem(cartId, customer.getId(), book.getId(), 1);
    }

    private DiscountCode code(String code, DiscountType type, long value, LocalDate expiresOn, Integer maxUses) {
        return discountCodeRepository.save(new DiscountCode(code, type, value, expiresOn, maxUses));
    }

    private QuoteResponse quote(DeliveryMethod delivery, String code) {
        return orderService.quote(customer.getId(), new QuoteRequest(delivery, code));
    }

    private CheckoutResponse checkout(DeliveryMethod delivery, String code) {
        AddressInput address = new AddressInput("Romania", "Cluj-Napoca", "400000", "Strada Lunga", "1", "");
        return orderService.checkout(customer.getId(), new CheckoutRequest(null, address, false, delivery, code));
    }

    @Test
    void deliveryMethodsHaveDifferentCosts() {
        assertThat(quote(DeliveryMethod.STANDARD, null).totalCents()).isEqualTo(10_000 + 1_500);
        assertThat(quote(DeliveryMethod.EXPRESS, null).totalCents()).isEqualTo(10_000 + 3_000);
    }

    @Test
    void percentageAndFixedDiscountsApplyToProductsOnly() {
        code("TEN", DiscountType.PERCENTAGE, 10, LocalDate.now().plusDays(1), null);
        code("FIVE", DiscountType.FIXED_AMOUNT, 500, LocalDate.now().plusDays(1), null);

        QuoteResponse percent = quote(DeliveryMethod.EXPRESS, " ten "); // codes are not case sensitive
        assertThat(percent.discountCents()).isEqualTo(1_000);
        assertThat(percent.totalCents()).isEqualTo(10_000 - 1_000 + 3_000);
        assertThat(percent.discountCode()).isEqualTo("TEN");

        assertThat(quote(DeliveryMethod.STANDARD, "FIVE").totalCents()).isEqualTo(10_000 - 500 + 1_500);
    }

    @Test
    void discountNeverMakesTheProductsNegative() {
        DiscountCode big = new DiscountCode("BIG", DiscountType.FIXED_AMOUNT, 50_000, LocalDate.now(), null);
        assertThat(big.discountFor(10_000)).isEqualTo(10_000);
        assertThat(OrderTotals.of(10_000, big, DeliveryMethod.STANDARD).totalCents()).isEqualTo(1_500);
    }

    @Test
    void expiredUsedUpUnknownAndInactiveCodesAreRejected() {
        code("OLD", DiscountType.PERCENTAGE, 10, LocalDate.now().minusDays(1), null);
        DiscountCode once = code("ONCE", DiscountType.PERCENTAGE, 10, LocalDate.now(), 1);
        once.recordUse();
        code("OFF", DiscountType.PERCENTAGE, 10, LocalDate.now(), null).setActive(false);

        assertThatThrownBy(() -> quote(DeliveryMethod.STANDARD, "OLD")).hasMessageContaining("expired");
        assertThatThrownBy(() -> quote(DeliveryMethod.STANDARD, "ONCE")).hasMessageContaining("usage limit");
        assertThatThrownBy(() -> quote(DeliveryMethod.STANDARD, "OFF")).hasMessageContaining("no longer active");
        assertThatThrownBy(() -> quote(DeliveryMethod.STANDARD, "NOPE")).hasMessageContaining("Invalid");
        assertThatThrownBy(() -> checkout(DeliveryMethod.STANDARD, "OLD")).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void customerIsChargedTheServerTotalAndTheCodeIsCountedOnPayment() {
        DiscountCode ten = code("TEN", DiscountType.PERCENTAGE, 10, LocalDate.now(), 5);

        CheckoutResponse order = checkout(DeliveryMethod.STANDARD, "TEN");

        assertThat(order.totalCents()).isEqualTo(10_000 - 1_000 + 1_500);
        verify(paymentGateway).createPayment(eq(10_500L), eq(order.orderId()));
        assertThat(ten.getTimesUsed()).isZero(); // not paid yet

        orderService.markOrderPaid(order.orderId());
        assertThat(ten.getTimesUsed()).isEqualTo(1);
    }

    @Test
    void orderHistoryShowsTheCustomersOwnOrdersOnly() {
        CheckoutResponse placed = checkout(DeliveryMethod.EXPRESS, null);
        User other = userService.registerUser("mike", "mike@example.com", "password-123");

        Order order = orderService.orderOf(customer.getId(), placed.orderId());
        assertThat(order.getItems()).hasSize(2);
        assertThat(order.getTotalCents()).isEqualTo(13_000);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.NEW);
        assertThat(orderService.ordersOf(customer.getId())).extracting(Order::getId).containsExactly(placed.orderId());

        assertThat(orderService.ordersOf(other.getId())).isEmpty();
        assertThatThrownBy(() -> orderService.orderOf(other.getId(), placed.orderId()))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("not found");
    }

    @Test
    void emptyCartCannotBeCheckedOut() {
        orderService.markOrderPaid(checkout(DeliveryMethod.STANDARD, null).orderId()); // paying empties the cart

        assertThatThrownBy(() -> checkout(DeliveryMethod.STANDARD, null)).hasMessageContaining("empty");
        assertThat(orderRepository.findByUserIdOrderByPlacedAtDesc(customer.getId())).hasSize(1);
    }
}
