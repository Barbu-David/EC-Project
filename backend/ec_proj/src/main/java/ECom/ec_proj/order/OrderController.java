package ECom.ec_proj.order;

import ECom.ec_proj.auth.AppUserPrincipal;
import ECom.ec_proj.order.dto.*;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

/** Checkout (A5) and order history (A8). The customer is always the logged-in user. */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/delivery-methods")
    public List<DeliveryMethodResponse> deliveryMethods() {
        return Arrays.stream(DeliveryMethod.values()).map(DeliveryMethodResponse::from).toList();
    }

    @PostMapping("/quote")
    public QuoteResponse quote(@AuthenticationPrincipal AppUserPrincipal me, @Valid @RequestBody QuoteRequest request) {
        return orderService.quote(me.getId(), request);
    }

    @PostMapping("/checkout")
    public CheckoutResponse checkout(@AuthenticationPrincipal AppUserPrincipal me,
                                     @Valid @RequestBody CheckoutRequest request) {
        return orderService.checkout(me.getId(), request);
    }

    @GetMapping
    public List<OrderResponse> myOrders(@AuthenticationPrincipal AppUserPrincipal me) {
        return orderService.ordersOf(me.getId()).stream().map(OrderResponse::from).toList();
    }

    @GetMapping("/{id}")
    public OrderResponse myOrder(@AuthenticationPrincipal AppUserPrincipal me, @PathVariable Long id) {
        return OrderResponse.from(orderService.orderOf(me.getId(), id));
    }
}
