package ECom.ec_proj.cart;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    @Modifying
    void deleteByProductId(Long productId);
}
