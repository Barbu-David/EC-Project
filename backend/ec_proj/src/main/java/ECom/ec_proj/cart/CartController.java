package ECom.ec_proj.cart;

import ECom.ec_proj.auth.AppUserPrincipal;
import ECom.ec_proj.cart.dto.CartItemRequest;
import ECom.ec_proj.cart.dto.CartResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * Carts work for guests too (the cart id is kept in localStorage).
 * A cart that belongs to a user can only be used by that user while logged in.
 */
@RestController
@RequestMapping("/api/carts")
public class CartController {

    private final CartService service;

    public CartController(CartService service) {
        this.service = service;
    }

    private static Long userId(AppUserPrincipal principal) {
        return principal == null ? null : principal.getId();
    }

    // creates a guest cart; a logged-in user gets their own (persistent) cart
    @PostMapping
    public CartResponse createCart(@AuthenticationPrincipal AppUserPrincipal principal) {
        return service.createCart(userId(principal));
    }

    @GetMapping("/me")
    public CartResponse getMyCart(@AuthenticationPrincipal AppUserPrincipal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in");
        }
        return service.getOrCreateUserCart(principal.getId());
    }

    @GetMapping("/{cartId}")
    public CartResponse getCart(@AuthenticationPrincipal AppUserPrincipal principal, @PathVariable Long cartId) {
        return service.getCart(cartId, userId(principal));
    }

    @PostMapping("/{cartId}/items")
    public CartResponse addItem(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @PathVariable Long cartId,
            @Valid @RequestBody CartItemRequest request
    ) {
        return service.addItem(cartId, userId(principal), request.productId(), request.quantity());
    }

    @PutMapping("/{cartId}/items/{productId}")
    public CartResponse updateItemQuantity(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @PathVariable Long cartId,
            @PathVariable Long productId,
            @RequestParam int quantity
    ) {
        return service.updateItemQuantity(cartId, userId(principal), productId, quantity);
    }

    @DeleteMapping("/{cartId}/items/{productId}")
    public CartResponse removeItem(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @PathVariable Long cartId,
            @PathVariable Long productId
    ) {
        return service.removeItem(cartId, userId(principal), productId);
    }

    // after login: move the guest cart's items into the user's cart
    @PostMapping("/{cartId}/attach")
    public CartResponse attachOrMergeCart(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @PathVariable Long cartId
    ) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in");
        }
        return service.attachOrMergeCart(cartId, principal.getId());
    }
}
