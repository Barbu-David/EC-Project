package ECom.ec_proj.cart;

import ECom.ec_proj.cart.dto.CartResponse;
import ECom.ec_proj.product.Product;
import ECom.ec_proj.product.ProductRepository;
import ECom.ec_proj.user.User;
import ECom.ec_proj.user.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** A3: the cart, its server-side totals and the stock limit. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CartTests {

    @Autowired private CartService cartService;
    @Autowired private UserService userService;
    @Autowired private ProductRepository productRepository;

    private Product product(String name, long priceCents, int stock) {
        return productRepository.save(new Product(name, "test product", priceCents, stock));
    }

    @Test
    void totalsAreCalculatedOnTheServer() {
        Product board = product("Board", 1_000, 10);
        Product clock = product("Clock", 2_500, 10);
        Long cartId = cartService.createCart(null).id();

        cartService.addItem(cartId, null, board.getId(), 2);
        cartService.addItem(cartId, null, board.getId(), 1); // same product again: quantities add up
        CartResponse cart = cartService.addItem(cartId, null, clock.getId(), 1);

        assertThat(cart.items()).hasSize(2);
        assertThat(cart.totalItems()).isEqualTo(4);
        assertThat(cart.totalPriceCents()).isEqualTo(3 * 1_000 + 2_500);
    }

    @Test
    void cannotPutMoreThanTheStockInTheCart() {
        Product board = product("Board", 1_000, 2);
        Long cartId = cartService.createCart(null).id();
        cartService.addItem(cartId, null, board.getId(), 2);

        assertThatThrownBy(() -> cartService.addItem(cartId, null, board.getId(), 1))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Only 2 in stock");
        assertThatThrownBy(() -> cartService.updateItemQuantity(cartId, null, board.getId(), 3))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> cartService.addItem(cartId, null, board.getId(), 0))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void quantitiesCanBeChangedAndItemsRemoved() {
        Product board = product("Board", 1_000, 10);
        Product clock = product("Clock", 2_500, 10);
        Long cartId = cartService.createCart(null).id();
        cartService.addItem(cartId, null, board.getId(), 1);
        cartService.addItem(cartId, null, clock.getId(), 1);

        CartResponse cart = cartService.updateItemQuantity(cartId, null, board.getId(), 5);
        assertThat(cart.totalPriceCents()).isEqualTo(5 * 1_000 + 2_500);

        cart = cartService.removeItem(cartId, null, clock.getId());
        assertThat(cart.items()).extracting("productName").containsExactly("Board");
        assertThat(cart.totalPriceCents()).isEqualTo(5_000);
    }

    @Test
    void guestCartIsKeptAfterLoginAndMergedIntoTheUsersCart() {
        User user = userService.registerUser("kim", "kim@example.com", "password-123");
        Product board = product("Board", 1_000, 3);
        Product clock = product("Clock", 2_500, 10);

        // the user's saved cart, from an earlier visit
        Long userCartId = cartService.getOrCreateUserCart(user.getId()).id();
        cartService.addItem(userCartId, user.getId(), board.getId(), 2);

        // items added as a guest, before logging in
        Long guestCartId = cartService.createCart(null).id();
        cartService.addItem(guestCartId, null, board.getId(), 2);
        cartService.addItem(guestCartId, null, clock.getId(), 1);

        CartResponse merged = cartService.attachOrMergeCart(guestCartId, user.getId());

        assertThat(merged.id()).isEqualTo(userCartId);
        assertThat(merged.totalItems()).isEqualTo(3 + 1); // board capped at its stock of 3
        assertThat(cartService.getOrCreateUserCart(user.getId()).totalItems()).isEqualTo(4);
    }
}
