package ECom.ec_proj.email;

import ECom.ec_proj.address.AddressInput;
import ECom.ec_proj.cart.CartService;
import ECom.ec_proj.order.DeliveryMethod;
import ECom.ec_proj.order.OrderService;
import ECom.ec_proj.order.dto.CheckoutRequest;
import ECom.ec_proj.payment.PaymentGateway;
import ECom.ec_proj.product.Product;
import ECom.ec_proj.product.ProductRepository;
import ECom.ec_proj.user.User;
import ECom.ec_proj.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/**
 * B6: the confirmation email is sent after the payment is saved. Not @Transactional on purpose:
 * the email is only sent after a real commit.
 */
@SpringBootTest
@ActiveProfiles("test")
class OrderEmailTests {

    @Autowired private OrderService orderService;
    @Autowired private CartService cartService;
    @Autowired private UserService userService;
    @Autowired private ProductRepository productRepository;
    @Autowired private JdbcTemplate jdbc;

    @MockitoBean private PaymentGateway paymentGateway;
    @MockitoBean private JavaMailSender mailSender;

    @BeforeEach
    void mockStripe() {
        when(paymentGateway.createPayment(anyLong(), anyLong())).thenAnswer(inv ->
                new PaymentGateway.CreatedPayment("pi_" + inv.getArgument(1), "secret"));
    }

    private Long placeOrder(String username, Product product) {
        User user = userService.registerUser(username, username + "@example.com", "password-123");
        Long cartId = cartService.getOrCreateUserCart(user.getId()).id();
        cartService.addItem(cartId, user.getId(), product.getId(), 1);
        AddressInput address = new AddressInput("Romania", "Cluj-Napoca", "400000", "Strada Lunga", "1", null);
        return orderService.checkout(user.getId(),
                new CheckoutRequest(null, address, false, DeliveryMethod.STANDARD, null)).orderId();
    }

    @Test
    void paidOrderSendsAConfirmationEmail() {
        Product book = productRepository.save(new Product("Endgame book", "test", 2_490, 5));
        Long orderId = placeOrder("tina", book);
        verify(mailSender, never()).send(any(SimpleMailMessage.class)); // nothing before payment

        orderService.markOrderPaid(orderId);

        ArgumentCaptor<SimpleMailMessage> sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(sent.capture());
        assertThat(sent.getValue().getTo()).containsExactly("tina@example.com");
        assertThat(sent.getValue().getSubject()).contains("#" + orderId);
        assertThat(sent.getValue().getText()).contains("1 x Endgame book", "Total: $39.90");
    }

    @Test
    void noEmailWhenThePaidOrderHadToBeCancelled() {
        Product clock = productRepository.save(new Product("Rare clock", "test", 9_000, 1));
        Long orderId = placeOrder("umar", clock);
        jdbc.update("update products set stock = 0 where id = ?", clock.getId()); // sold out meanwhile

        orderService.markOrderPaid(orderId);

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
        verify(paymentGateway).refund("pi_" + orderId);
    }
}
