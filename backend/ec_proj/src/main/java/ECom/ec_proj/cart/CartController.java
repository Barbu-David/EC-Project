package ECom.ec_proj.cart;

import ECom.ec_proj.cart.dto.CartItemRequest;
import ECom.ec_proj.cart.dto.CartResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/carts")
public class CartController {

    private final CartService service;

    public CartController(CartService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<CartResponse> createCart(@RequestParam(required = false) Long userId) {
        return ResponseEntity.ok(service.createCart(userId));
    }

    @GetMapping("/{cartId}")
    public ResponseEntity<CartResponse> getCart(@PathVariable Long cartId) {
        return ResponseEntity.ok(service.getCart(cartId));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<CartResponse> getOrCreateUserCart(@PathVariable Long userId) {
        return ResponseEntity.ok(service.getOrCreateUserCart(userId));
    }

    @PostMapping("/{cartId}/items")
    public ResponseEntity<CartResponse> addItem(
            @PathVariable Long cartId,
            @Valid @RequestBody CartItemRequest request
    ) {
        return ResponseEntity.ok(service.addItem(cartId, request.productId(), request.quantity()));
    }

    @PutMapping("/{cartId}/items/{productId}")
    public ResponseEntity<CartResponse> updateItemQuantity(
            @PathVariable Long cartId,
            @PathVariable Long productId,
            @RequestParam int quantity
    ) {
        return ResponseEntity.ok(service.updateItemQuantity(cartId, productId, quantity));
    }

    @DeleteMapping("/{cartId}/items/{productId}")
    public ResponseEntity<CartResponse> removeItem(
            @PathVariable Long cartId,
            @PathVariable Long productId
    ) {
        return ResponseEntity.ok(service.removeItem(cartId, productId));
    }

    @PostMapping("/{cartId}/attach/{userId}")
    public ResponseEntity<CartResponse> attachOrMergeCart(
            @PathVariable Long cartId,
            @PathVariable Long userId
    ) {
        return ResponseEntity.ok(service.attachOrMergeCart(cartId, userId));
    }
}