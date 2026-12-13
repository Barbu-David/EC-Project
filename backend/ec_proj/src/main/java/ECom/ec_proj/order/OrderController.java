package ECom.ec_proj.order;

import ECom.ec_proj.order.dto.CheckoutRequest;
import ECom.ec_proj.order.dto.DiscountPreviewResponse;
import ECom.ec_proj.order.dto.OrderResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/validate-code")
    public ResponseEntity<DiscountPreviewResponse> validateCode(
            @RequestParam Long userId,
            @RequestParam String code
    ) {
        return ResponseEntity.ok(orderService.validateDiscountCode(userId, code));
    }

    @PostMapping("/checkout")
    public ResponseEntity<OrderResponse> checkout(@Valid @RequestBody CheckoutRequest request) {
        return ResponseEntity.ok(orderService.checkout(request));
    }
}