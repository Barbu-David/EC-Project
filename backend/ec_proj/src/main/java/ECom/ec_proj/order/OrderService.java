package ECom.ec_proj.order;

import ECom.ec_proj.address.Address;
import ECom.ec_proj.address.AddressDetails;
import ECom.ec_proj.address.AddressRepository;
import ECom.ec_proj.cart.CartItem;
import ECom.ec_proj.cart.Cart;
import ECom.ec_proj.cart.CartRepository;
import ECom.ec_proj.code.DiscountCode;
import ECom.ec_proj.code.DiscountCodeRepository;
import ECom.ec_proj.code.DiscountCodeUsage;
import ECom.ec_proj.code.DiscountCodeUsageRepository;
import ECom.ec_proj.order.dto.AddressInput;
import ECom.ec_proj.order.dto.CheckoutRequest;
import ECom.ec_proj.order.dto.DiscountPreviewResponse;
import ECom.ec_proj.order.dto.OrderResponse;
import ECom.ec_proj.product.Product;
import ECom.ec_proj.user.User;
import ECom.ec_proj.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;

import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.param.PaymentIntentCreateParams;

import ECom.ec_proj.order.dto.AdminOrderResponse;
import ECom.ec_proj.order.dto.AdminOrderResponse.AdminOrderItemResponse;
import org.springframework.data.domain.Sort;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final DiscountCodeRepository discountCodeRepository;
    private final DiscountCodeUsageRepository usageRepository;

    public OrderService(
            OrderRepository orderRepository,
            CartRepository cartRepository,
            UserRepository userRepository,
            AddressRepository addressRepository,
            DiscountCodeRepository discountCodeRepository,
            DiscountCodeUsageRepository usageRepository
    ) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.userRepository = userRepository;
        this.addressRepository = addressRepository;
        this.discountCodeRepository = discountCodeRepository;
        this.usageRepository = usageRepository;
    }

    public DiscountPreviewResponse validateDiscountCode(Long userId, String rawCode) {
        DiscountCode code = resolveValidDiscountCode(userId, rawCode);
        return new DiscountPreviewResponse(code.getCode(), code.getDiscountPercentage());
    }

    @Transactional
    public OrderResponse checkout(CheckoutRequest request) {
        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        Cart cart = cartRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Shopping cart not found"));

        if (cart.getItems().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Your cart is empty.");
        }

        AddressDetails shippingAddress = resolveShippingAddress(user, request);

        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem cartItem : cart.getItems()) {
            Product product = cartItem.getProduct();
            if (cartItem.getQuantity() > product.getStock()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Only " + product.getStock() + " in stock for " + product.getName()
                );
            }
            BigDecimal unitPrice = BigDecimal.valueOf(product.getPriceCents(), 2);
            subtotal = subtotal.add(unitPrice.multiply(BigDecimal.valueOf(cartItem.getQuantity())));
        }

        DiscountCode appliedCode = null;
        BigDecimal totalPrice = subtotal;

        if (request.discountCode() != null && !request.discountCode().isBlank()) {
            appliedCode = resolveValidDiscountCode(user.getId(), request.discountCode());
            BigDecimal multiplier = BigDecimal.ONE.subtract(
                    appliedCode.getDiscountPercentage().divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP)
            );
            totalPrice = subtotal.multiply(multiplier).setScale(2, RoundingMode.HALF_UP);
        }

        // save order as PENDING
        Order order = new Order(user, shippingAddress, totalPrice, appliedCode);
        for (CartItem cartItem : cart.getItems()) {
            Product product = cartItem.getProduct();
            BigDecimal unitPrice = BigDecimal.valueOf(product.getPriceCents(), 2);
            order.addItem(new OrderItem(product, cartItem.getQuantity(), unitPrice));
        }
        Order savedOrder = orderRepository.save(order);

        // create stripe PaymentIntent (expects amt in cents)
        long amountInCents = totalPrice.movePointRight(2).longValueExact();
        PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                .setAmount(amountInCents)
                .setCurrency("usd")
                .putMetadata("orderId", savedOrder.getId().toString())
                .setAutomaticPaymentMethods(
                        PaymentIntentCreateParams.AutomaticPaymentMethods.builder()
                                .setEnabled(true)
                                .build()
                )
                .build();

        PaymentIntent intent;
        try {
            intent = PaymentIntent.create(params);
        } catch (StripeException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Payment initialization failed: " + e.getMessage());
        }

        savedOrder.setStripePaymentIntentId(intent.getId());
        orderRepository.save(savedOrder);

        return new OrderResponse(
                savedOrder.getId(),
                savedOrder.getStatus(),
                savedOrder.getTotalPrice(),
                appliedCode != null ? appliedCode.getCode() : null,
                savedOrder.getPlacedAt(),
                intent.getClientSecret()
        );
    }

    @Transactional
    public void markOrderPaid(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + orderId));

        // check for duplicate webhook from stripe
        if (order.getStatus() == OrderStatus.PAID) {
            return;
        }

        order.setStatus(OrderStatus.PAID);

        // decrement stock
        for (OrderItem item : order.getItems()) {
            Product product = item.getProduct();
            int updatedStock = Math.max(0, product.getStock() - item.getQuantity());
            product.update(
                    product.getName(),
                    product.getDescription(),
                    product.getPriceCents(),
                    updatedStock
            );
        }

        // record discount code usage
        DiscountCode code = order.getDiscountCode();
        if (code != null && !usageRepository.existsByUserIdAndDiscountCodeId(order.getUser().getId(), code.getId())) {
            code.incrementUsage();
            usageRepository.save(new DiscountCodeUsage(order.getUser(), code));
        }

        // clear cart
        cartRepository.findByUserId(order.getUser().getId()).ifPresent(cart -> {
            cart.getItems().clear();
            cartRepository.save(cart);
        });

        orderRepository.save(order);
    }

    private AddressDetails resolveShippingAddress(User user, CheckoutRequest request) {
        if (request.savedAddressId() != null) {
            Address saved = addressRepository.findById(request.savedAddressId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Saved address not found"));
            if (!saved.getUser().getId().equals(user.getId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Address does not belong to this user");
            }
            AddressDetails d = saved.getDetails();
            // copy into embeddable snapshot for Order
            return new AddressDetails(
                    d.getCountry(), d.getCity(), d.getPostalCode(),
                    d.getStreet(), d.getHouseNumber(), d.getApartment()
            );
        }

        AddressInput input = request.newAddress();
        if (input == null
                || isBlank(input.country())
                || isBlank(input.city())
                || isBlank(input.postalCode())
                || isBlank(input.street())
                || isBlank(input.houseNumber())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please complete all required shipping address fields.");
        }

        AddressDetails details = new AddressDetails(
                input.country().trim(),
                input.city().trim(),
                input.postalCode().trim(),
                input.street().trim(),
                input.houseNumber().trim(),
                isBlank(input.apartment()) ? null : input.apartment().trim()
        );

        if (request.saveAddress()) {
            addressRepository.save(new Address(user, new AddressDetails(
                    details.getCountry(), details.getCity(), details.getPostalCode(),
                    details.getStreet(), details.getHouseNumber(), details.getApartment()
            )));
        }

        return details;
    }

    private DiscountCode resolveValidDiscountCode(Long userId, String rawCode) {
        String normalized = rawCode.trim().toUpperCase();
        DiscountCode code = discountCodeRepository.findByCode(normalized)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid discount code."));

        if (!code.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This discount code is no longer active.");
        }
        if (!code.hasUsagesRemaining()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This discount code has reached its usage limit.");
        }
        if (usageRepository.existsByUserIdAndDiscountCodeId(userId, code.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You have already used this discount code.");
        }
        return code;
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    public List<AdminOrderResponse> getAllOrders() {
        return orderRepository.findAll(Sort.by(Sort.Direction.DESC, "placedAt")).stream()
                .map(this::toAdminOrderResponse)
                .toList();
    }

    @Transactional
    public AdminOrderResponse updateOrderStatus(Long orderId, OrderStatus status) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + orderId));

        if (status == OrderStatus.PAID && order.getStatus() == OrderStatus.PENDING) {
            markOrderPaid(orderId);
            order = orderRepository.findById(orderId).orElseThrow();
        } else {
            order.setStatus(status);
            order = orderRepository.save(order);
        }

        return toAdminOrderResponse(order);
    }

    @Transactional
    public void deleteOrder(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + orderId));
        orderRepository.delete(order);
    }

    private AdminOrderResponse toAdminOrderResponse(Order order) {
        AddressDetails a = order.getShippingAddress();
        String addressSummary = (a == null) ? "—" : String.format(
                "%s %s%s, %s %s, %s",
                a.getStreet(),
                a.getHouseNumber(),
                (a.getApartment() != null && !a.getApartment().isBlank()) ? " (Apt " + a.getApartment() + ")" : "",
                a.getPostalCode(),
                a.getCity(),
                a.getCountry()
        );

        List<AdminOrderItemResponse> itemResponses = order.getItems().stream()
                .map(item -> new AdminOrderItemResponse(
                        item.getProduct().getName(),
                        item.getQuantity(),
                        item.getPricePerUnit()
                ))
                .toList();

        return new AdminOrderResponse(
                order.getId(),
                order.getUser().getUsername(),
                order.getUser().getEmail(),
                order.getStatus(),
                order.getTotalPrice(),
                order.getDiscountCode() != null ? order.getDiscountCode().getCode() : null,
                order.getPlacedAt(),
                addressSummary,
                itemResponses
        );
    }
}