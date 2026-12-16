package ECom.ec_proj.cart;

import ECom.ec_proj.cart.dto.CartItemResponse;
import ECom.ec_proj.cart.dto.CartResponse;
import ECom.ec_proj.product.Product;
import ECom.ec_proj.product.ProductRepository;
import ECom.ec_proj.user.User;
import ECom.ec_proj.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public CartService(
            CartRepository cartRepository,
            ProductRepository productRepository,
            UserRepository userRepository
    ) {
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public CartResponse createCart(Long userId) {
        if (userId != null) {
            return getOrCreateUserCart(userId);
        }
        Cart saved = cartRepository.save(new Cart(null));
        return toResponse(saved);
    }

    public CartResponse getCart(Long cartId, Long requesterId) {
        return toResponse(findAccessibleCart(cartId, requesterId));
    }

    @Transactional
    public CartResponse getOrCreateUserCart(Long userId) {
        Cart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> {
                    User user = findUser(userId);
                    return cartRepository.save(new Cart(user));
                });
        return toResponse(cart);
    }

    @Transactional
    public CartResponse addItem(Long cartId, Long requesterId, Long productId, int quantity) {
        if (quantity < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be at least 1");
        }

        Cart cart = findAccessibleCart(cartId, requesterId);
        Product product = findProduct(productId);

        Optional<CartItem> existing = cart.getItems().stream()
                .filter(i -> i.getProduct().getId().equals(productId))
                .findFirst();

        int newQuantity = existing.map(i -> i.getQuantity() + quantity).orElse(quantity);
        if (newQuantity > product.getStock()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only " + product.getStock() + " in stock for " + product.getName()
            );
        }

        if (existing.isPresent()) {
            existing.get().setQuantity(newQuantity);
        } else {
            cart.getItems().add(new CartItem(cart, product, quantity));
        }

        return toResponse(cartRepository.save(cart));
    }

    @Transactional
    public CartResponse updateItemQuantity(Long cartId, Long requesterId, Long productId, int quantity) {
        Cart cart = findAccessibleCart(cartId, requesterId);

        if (quantity <= 0) {
            cart.getItems().removeIf(i -> i.getProduct().getId().equals(productId));
            return toResponse(cartRepository.save(cart));
        }

        CartItem item = cart.getItems().stream()
                .filter(i -> i.getProduct().getId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not in cart"));

        if (quantity > item.getProduct().getStock()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only " + item.getProduct().getStock() + " in stock"
            );
        }

        item.setQuantity(quantity);
        return toResponse(cartRepository.save(cart));
    }

    @Transactional
    public CartResponse removeItem(Long cartId, Long requesterId, Long productId) {
        Cart cart = findAccessibleCart(cartId, requesterId);
        cart.getItems().removeIf(i -> i.getProduct().getId().equals(productId));
        return toResponse(cartRepository.save(cart));
    }

    @Transactional
    public CartResponse attachOrMergeCart(Long guestCartId, Long userId) {
        Cart guestCart = findAccessibleCart(guestCartId, userId);
        User user = findUser(userId);

        if (guestCart.getUser() != null && guestCart.getUser().getId().equals(userId)) {
            return toResponse(guestCart);
        }

        Optional<Cart> existingUserCart = cartRepository.findByUserId(userId);
        if (existingUserCart.isPresent()) {
            Cart userCart = existingUserCart.get();
            for (CartItem guestItem : guestCart.getItems()) {
                Long prodId = guestItem.getProduct().getId();
                int stock = guestItem.getProduct().getStock();

                Optional<CartItem> match = userCart.getItems().stream()
                        .filter(i -> i.getProduct().getId().equals(prodId))
                        .findFirst();

                if (match.isPresent()) {
                    int mergedQty = Math.min(match.get().getQuantity() + guestItem.getQuantity(), stock);
                    match.get().setQuantity(mergedQty);
                } else if (stock > 0) {
                    int cappedQty = Math.min(guestItem.getQuantity(), stock);
                    userCart.getItems().add(new CartItem(userCart, guestItem.getProduct(), cappedQty));
                }
            }
            cartRepository.delete(guestCart);
            return toResponse(cartRepository.save(userCart));
        }

        guestCart.setUser(user);
        return toResponse(cartRepository.save(guestCart));
    }

    private Cart findCart(Long cartId) {
        return cartRepository.findById(cartId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cart not found: " + cartId));
    }

    /**
     * Guest carts (no owner) can be used by whoever has the id.
     * A user's cart can only be used by that user; anyone else gets 404 so ids are not leaked.
     */
    private Cart findAccessibleCart(Long cartId, Long requesterId) {
        Cart cart = findCart(cartId);
        if (cart.getUser() != null && !cart.getUser().getId().equals(requesterId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cart not found: " + cartId);
        }
        return cart;
    }

    private Product findProduct(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found: " + productId));
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found: " + userId));
    }

    private CartResponse toResponse(Cart cart) {
        List<CartItemResponse> itemResponses = cart.getItems().stream()
                .map(item -> {
                    Product p = item.getProduct();
                    String thumb = (p.getImages() != null && !p.getImages().isEmpty())
                            ? p.getImages().get(0)
                            : null;
                    return new CartItemResponse(
                            p.getId(),
                            p.getName(),
                            p.getPriceCents(),
                            item.getQuantity(),
                            p.getPriceCents() * item.getQuantity(),
                            thumb
                    );
                })
                .toList();

        int totalItems = itemResponses.stream().mapToInt(CartItemResponse::quantity).sum();
        long totalPriceCents = itemResponses.stream().mapToLong(CartItemResponse::lineTotalCents).sum();

        return new CartResponse(
                cart.getId(),
                cart.getUser() != null ? cart.getUser().getId() : null,
                itemResponses,
                totalItems,
                totalPriceCents
        );
    }
}