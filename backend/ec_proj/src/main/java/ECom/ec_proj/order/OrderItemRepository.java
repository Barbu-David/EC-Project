package ECom.ec_proj.order;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    boolean existsByProductId(Long productId);

    /** B3: did this user buy (and pay for) this product? */
    boolean existsByOrderUserIdAndProductIdAndOrderStatusIn(Long userId, Long productId, Collection<OrderStatus> statuses);
}
