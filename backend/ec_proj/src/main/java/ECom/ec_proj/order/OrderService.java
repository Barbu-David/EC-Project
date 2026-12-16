package ECom.ec_proj.order;

import ECom.ec_proj.address.Address;
import ECom.ec_proj.address.AddressDetails;
import ECom.ec_proj.address.AddressRepository;
import ECom.ec_proj.cart.Cart;
import ECom.ec_proj.cart.CartItem;
import ECom.ec_proj.cart.CartRepository;
import ECom.ec_proj.code.DiscountCode;
import ECom.ec_proj.code.DiscountCodeService;
import ECom.ec_proj.email.ConfirmationEmail;
import ECom.ec_proj.order.dto.CheckoutRequest;
import ECom.ec_proj.order.dto.CheckoutResponse;
import ECom.ec_proj.order.dto.QuoteRequest;
import ECom.ec_proj.order.dto.QuoteResponse;
import ECom.ec_proj.payment.PaymentGateway;
import ECom.ec_proj.product.Product;
import ECom.ec_proj.product.ProductRepository;
import ECom.ec_proj.user.User;
import ECom.ec_proj.user.UserService;
import jakarta.persistence.EntityManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    /** How long an unpaid order holds its products for the customer who started checkout. */
    public static final int RESERVATION_MINUTES = 15;

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final AddressRepository addressRepository;
    private final ProductRepository productRepository;
    private final UserService userService;
    private final DiscountCodeService discountCodeService;
    private final PaymentGateway paymentGateway;
    private final ApplicationEventPublisher events;
    private final EntityManager entityManager;

    public OrderService(OrderRepository orderRepository, CartRepository cartRepository,
                        AddressRepository addressRepository, ProductRepository productRepository,
                        UserService userService, DiscountCodeService discountCodeService,
                        PaymentGateway paymentGateway, ApplicationEventPublisher events,
                        EntityManager entityManager) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.addressRepository = addressRepository;
        this.productRepository = productRepository;
        this.userService = userService;
        this.discountCodeService = discountCodeService;
        this.paymentGateway = paymentGateway;
        this.events = events;
        this.entityManager = entityManager;
    }

    // ---------------------------------------------------------------- checkout (A5)

    /** The order summary for the current cart, delivery method and discount code. */
    public QuoteResponse quote(Long userId, QuoteRequest request) {
        List<CartItem> items = nonEmptyCart(userId).getItems();
        DiscountCode code = findCode(request.discountCode());
        OrderTotals totals = OrderTotals.calculate(items, code, request.deliveryMethod());
        return QuoteResponse.of(totals, code == null ? null : code.getCode());
    }

    /** Creates a NEW (unpaid) order from the cart and a Stripe payment for its total. */
    @Transactional
    public CheckoutResponse checkout(Long userId, CheckoutRequest request) {
        User user = userService.getUserById(userId);
        List<CartItem> items = nonEmptyCart(userId).getItems();

        // Starting checkout again replaces this customer's earlier unpaid orders, so they stop
        // holding stock. (If one of them gets paid anyway, the webhook refunds it.)
        orderRepository.findByUserIdAndStatus(userId, OrderStatus.NEW)
                .forEach(old -> old.setStatus(OrderStatus.CANCELLED));

        checkAvailability(items, userId);

        DiscountCode code = findCode(request.discountCode());
        OrderTotals totals = OrderTotals.calculate(items, code, request.deliveryMethod());
        AddressDetails address = shippingAddress(user, request);

        Order order = new Order(user, address, request.deliveryMethod(), code, totals);
        for (CartItem item : items) {
            Product product = item.getProduct();
            order.addItem(new OrderItem(product, item.getQuantity(), product.getPriceCents()));
        }
        orderRepository.save(order);

        PaymentGateway.CreatedPayment payment = paymentGateway.createPayment(totals.totalCents(), order.getId());
        order.setStripePaymentIntentId(payment.paymentIntentId());

        return new CheckoutResponse(order.getId(), totals.totalCents(), payment.clientSecret());
    }

    // ---------------------------------------------------------------- payment confirmation (A6, A7)

    /**
     * Called only from the Stripe webhook (payment_intent.succeeded), never from the browser.
     * Takes the ordered units out of stock with a conditional UPDATE: if another order already
     * took the last unit, this order is cancelled and the payment is refunded.
     */
    @Transactional
    public void markOrderPaid(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + orderId));

        if (order.getStatus().isPaid()) {
            return; // Stripe may send the same event more than once
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            log.warn("Payment received for cancelled order {}; refunding", orderId);
            refund(order);
            return;
        }

        List<OrderItem> taken = new ArrayList<>();
        for (OrderItem item : order.getItems()) {
            boolean inStock = productRepository.decreaseStockIfAvailable(item.getProduct().getId(), item.getQuantity()) == 1;
            if (!inStock) {
                taken.forEach(t -> productRepository.increaseStock(t.getProduct().getId(), t.getQuantity()));
                order.setStatus(OrderStatus.CANCELLED);
                refreshProducts(order);
                log.warn("Order {} was paid but {} is sold out; cancelled and refunded", orderId, item.getProduct().getName());
                refund(order);
                return;
            }
            taken.add(item);
        }
        refreshProducts(order);

        order.setStatus(OrderStatus.PAID);
        if (order.getDiscountCode() != null) {
            order.getDiscountCode().recordUse();
        }
        cartRepository.findByUserId(order.getUser().getId()).ifPresent(cart -> cart.getItems().clear());

        events.publishEvent(new OrderPaidEvent(order.getId(), ConfirmationEmail.forOrder(order))); // B6
    }

    // ---------------------------------------------------------------- order history (A8)

    public List<Order> ordersOf(Long userId) {
        return orderRepository.findByUserIdOrderByPlacedAtDesc(userId);
    }

    public Order orderOf(Long userId, Long orderId) {
        return orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
    }

    // ---------------------------------------------------------------- administration (A9)

    public List<Order> allOrders(OrderStatus status) {
        return status == null
                ? orderRepository.findAllByOrderByPlacedAtDesc()
                : orderRepository.findByStatusOrderByPlacedAtDesc(status);
    }

    /**
     * Only the transitions in OrderStatus.adminTransitions() are allowed.
     * Cancelling a paid order puts its stock back and refunds the payment.
     */
    @Transactional
    public Order updateStatus(Long orderId, OrderStatus newStatus) {
        Order order = find(orderId);
        OrderStatus current = order.getStatus();
        if (current == newStatus) {
            return order;
        }
        if (!current.adminTransitions().contains(newStatus)) {
            String reason = newStatus == OrderStatus.PAID
                    ? "Orders become PAID only when the payment processor confirms the payment."
                    : "Cannot change an order from " + current + " to " + newStatus + ".";
            throw new ResponseStatusException(HttpStatus.CONFLICT, reason);
        }

        if (newStatus == OrderStatus.CANCELLED && current.isPaid()) {
            order.getItems().forEach(i -> productRepository.increaseStock(i.getProduct().getId(), i.getQuantity()));
            refreshProducts(order);
            refund(order);
        }
        order.setStatus(newStatus);
        return order;
    }

    // ---------------------------------------------------------------- helpers

    private Order find(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + orderId));
    }

    private Cart nonEmptyCart(Long userId) {
        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Your cart is empty."));
        if (cart.getItems().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Your cart is empty.");
        }
        return cart;
    }

    private DiscountCode findCode(String rawCode) {
        return rawCode == null || rawCode.isBlank() ? null : discountCodeService.findUsableCode(rawCode);
    }

    /** Stock minus what other customers' recent unpaid orders are holding must cover every cart line. */
    private void checkAvailability(List<CartItem> items, Long userId) {
        LocalDateTime since = LocalDateTime.now().minusMinutes(RESERVATION_MINUTES);
        for (CartItem item : items) {
            Product product = item.getProduct();
            long available = product.getStock() - orderRepository.reservedQuantity(product.getId(), since, userId);
            if (item.getQuantity() > available) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, available <= 0
                        ? product.getName() + " is no longer available."
                        : "Only " + available + " available for " + product.getName() + ".");
            }
        }
    }

    private AddressDetails shippingAddress(User user, CheckoutRequest request) {
        if (request.savedAddressId() != null) {
            Address saved = addressRepository.findById(request.savedAddressId())
                    .filter(a -> a.getUser().getId().equals(user.getId()))
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Saved address not found"));
            return saved.getDetails().copy();
        }
        if (request.newAddress() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please choose a delivery address.");
        }
        AddressDetails details = AddressDetails.from(request.newAddress());
        if (request.saveAddress()) {
            addressRepository.save(new Address(user, details.copy()));
        }
        return details;
    }

    private void refund(Order order) {
        if (order.getStripePaymentIntentId() != null) {
            paymentGateway.refund(order.getStripePaymentIntentId());
        }
    }

    // the stock UPDATE queries bypass loaded entities; reload them so they show the new stock
    private void refreshProducts(Order order) {
        order.getItems().forEach(i -> entityManager.refresh(i.getProduct()));
    }
}
