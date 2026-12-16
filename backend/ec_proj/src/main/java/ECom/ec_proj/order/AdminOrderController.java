package ECom.ec_proj.order;

import ECom.ec_proj.order.dto.OrderResponse;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** A9 order management. /api/admin/** is restricted to ROLE_ADMIN in SecurityConfig. */
@RestController
@RequestMapping("/api/admin/orders")
public class AdminOrderController {

    private final OrderService orderService;

    public AdminOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    // optional ?status=PAID filter
    @GetMapping
    public List<OrderResponse> allOrders(@RequestParam(required = false) OrderStatus status) {
        return orderService.allOrders(status).stream().map(OrderResponse::from).toList();
    }

    @PutMapping("/{id}/status")
    public OrderResponse updateStatus(@PathVariable Long id, @RequestParam OrderStatus status) {
        return OrderResponse.from(orderService.updateStatus(id, status));
    }
}
