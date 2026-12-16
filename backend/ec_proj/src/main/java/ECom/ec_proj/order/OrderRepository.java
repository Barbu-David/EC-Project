package ECom.ec_proj.order;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByUserIdOrderByPlacedAtDesc(Long userId);

    Optional<Order> findByIdAndUserId(Long id, Long userId);

    List<Order> findByUserIdAndStatus(Long userId, OrderStatus status);

    List<Order> findAllByOrderByPlacedAtDesc();

    List<Order> findByStatusOrderByPlacedAtDesc(OrderStatus status);

    /** Orders with one of the statuses placed in [from, to): from inclusive, to exclusive. */
    @Query("""
            select o from Order o
            where o.status in :statuses and o.placedAt >= :from and o.placedAt < :to
            """)
    List<Order> findPlacedBetween(@Param("statuses") Collection<OrderStatus> statuses,
                                  @Param("from") LocalDateTime from,
                                  @Param("to") LocalDateTime to);

    boolean existsByUserId(Long userId);

    boolean existsByDiscountCodeId(Long discountCodeId);

    /**
     * Units of a product held by other customers' unpaid (NEW) orders placed after `since`.
     * Checkout subtracts them from the stock, so two customers cannot both start paying for the last unit.
     */
    @Query("""
            select coalesce(sum(i.quantity), 0) from OrderItem i
            where i.product.id = :productId
              and i.order.status = ECom.ec_proj.order.OrderStatus.NEW
              and i.order.placedAt > :since
              and i.order.user.id <> :excludeUserId
            """)
    long reservedQuantity(@Param("productId") Long productId,
                          @Param("since") LocalDateTime since,
                          @Param("excludeUserId") Long excludeUserId);
}
