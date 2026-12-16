package ECom.ec_proj.payment;

import ECom.ec_proj.cart.CartService;
import ECom.ec_proj.order.DeliveryMethod;
import ECom.ec_proj.order.OrderRepository;
import ECom.ec_proj.order.OrderService;
import ECom.ec_proj.order.OrderStatus;
import ECom.ec_proj.address.AddressInput;
import ECom.ec_proj.order.dto.CheckoutRequest;
import ECom.ec_proj.order.dto.CheckoutResponse;
import ECom.ec_proj.product.Product;
import ECom.ec_proj.product.ProductRepository;
import ECom.ec_proj.user.User;
import ECom.ec_proj.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** A6: an order becomes PAID only from a correctly signed Stripe webhook. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class StripeWebhookTests {

    private static final String SECRET = "whsec_test_secret"; // same as application-test.properties

    @Autowired private WebApplicationContext context;
    @Autowired private OrderService orderService;
    @Autowired private OrderRepository orderRepository;
    @Autowired private CartService cartService;
    @Autowired private UserService userService;
    @Autowired private ProductRepository productRepository;

    @MockitoBean private PaymentGateway paymentGateway;

    private MockMvc mvc;
    private CheckoutResponse order;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        when(paymentGateway.createPayment(anyLong(), anyLong())).thenAnswer(inv ->
                new PaymentGateway.CreatedPayment("pi_" + inv.getArgument(1), "secret"));

        User user = userService.registerUser("payer", "payer@example.com", "password-123");
        Product product = productRepository.save(new Product("Kettle", "test", 2_500, 3));
        Long cartId = cartService.getOrCreateUserCart(user.getId()).id();
        cartService.addItem(cartId, user.getId(), product.getId(), 1);
        order = orderService.checkout(user.getId(), new CheckoutRequest(
                null, new AddressInput("Romania", "Iasi", "700000", "Strada Mare", "2", null), false, DeliveryMethod.STANDARD, null));
    }

    private String event(String type) {
        return """
                {"id":"evt_test","object":"event","type":"%s","api_version":"2024-06-20",
                 "data":{"object":{"id":"pi_%d","object":"payment_intent","status":"succeeded",
                 "metadata":{"orderId":"%d"}}}}""".formatted(type, order.orderId(), order.orderId());
    }

    // Stripe's signature scheme: HMAC-SHA256 of "timestamp.payload" with the endpoint secret
    private static String sign(String payload, String secret) throws Exception {
        long timestamp = System.currentTimeMillis() / 1000;
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] hash = mac.doFinal((timestamp + "." + payload).getBytes(StandardCharsets.UTF_8));
        return "t=" + timestamp + ",v1=" + HexFormat.of().formatHex(hash);
    }

    private OrderStatus orderStatus() {
        return orderRepository.findById(order.orderId()).orElseThrow().getStatus();
    }

    @Test
    void signedSucceededEventMarksOrderPaid() throws Exception {
        String payload = event("payment_intent.succeeded");

        mvc.perform(post("/api/webhooks/stripe")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Stripe-Signature", sign(payload, SECRET))
                        .content(payload))
                .andExpect(status().isOk());

        assertThat(orderStatus()).isEqualTo(OrderStatus.PAID);
    }

    @Test
    void forgedEventIsRejectedAndOrderStaysUnpaid() throws Exception {
        String payload = event("payment_intent.succeeded");

        mvc.perform(post("/api/webhooks/stripe")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Stripe-Signature", sign(payload, "whsec_wrong"))
                        .content(payload))
                .andExpect(status().isBadRequest());

        assertThat(orderStatus()).isEqualTo(OrderStatus.NEW);
    }

    @Test
    void failedPaymentLeavesOrderUnpaid() throws Exception {
        String payload = event("payment_intent.payment_failed");

        mvc.perform(post("/api/webhooks/stripe")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Stripe-Signature", sign(payload, SECRET))
                        .content(payload))
                .andExpect(status().isOk());

        assertThat(orderStatus()).isEqualTo(OrderStatus.NEW);
    }
}
