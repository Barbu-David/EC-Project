package ECom.ec_proj.stats;

import ECom.ec_proj.TestOrders;
import ECom.ec_proj.order.OrderRepository;
import ECom.ec_proj.order.OrderStatus;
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

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** B4: daily sales, top products and average order value over a chosen interval. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SalesStatsTests {

    private static final LocalDate DAY1 = LocalDate.of(2026, 3, 1);

    @Autowired private SalesStatsService statsService;
    @Autowired private UserService userService;
    @Autowired private ProductRepository productRepository;
    @Autowired private OrderRepository orderRepository;

    @Test
    void countsOnlyPaidOrdersInsideTheInterval() {
        User user = userService.registerUser("sam", "sam@example.com", "password-123");
        Product board = productRepository.save(new Product("Board", "test", 1_000, 10));
        Product clock = productRepository.save(new Product("Clock", "test", 5_000, 10));

        // each order also pays 1_500 for standard delivery
        orderRepository.save(TestOrders.order(user, board, 3, OrderStatus.PAID, DAY1.atTime(10, 0)));       // 4_500
        orderRepository.save(TestOrders.order(user, clock, 1, OrderStatus.DELIVERED, DAY1.atTime(23, 59))); // 6_500
        orderRepository.save(TestOrders.order(user, board, 1, OrderStatus.SHIPPED, DAY1.plusDays(2).atTime(8, 0))); // 2_500
        // not counted: unpaid, cancelled, outside the interval
        orderRepository.save(TestOrders.order(user, clock, 9, OrderStatus.NEW, DAY1.atTime(12, 0)));
        orderRepository.save(TestOrders.order(user, clock, 9, OrderStatus.CANCELLED, DAY1.atTime(12, 0)));
        orderRepository.save(TestOrders.order(user, clock, 9, OrderStatus.PAID, DAY1.plusDays(3).atTime(0, 0)));

        SalesStatsResponse stats = statsService.stats(DAY1, DAY1.plusDays(2));

        assertThat(stats.orderCount()).isEqualTo(3);
        assertThat(stats.revenueCents()).isEqualTo(13_500);
        assertThat(stats.averageOrderValueCents()).isEqualTo(4_500);

        // one entry per day, including the day without sales
        assertThat(stats.days()).extracting(SalesStatsResponse.Day::revenueCents).containsExactly(11_000L, 0L, 2_500L);
        assertThat(stats.days()).extracting(SalesStatsResponse.Day::orderCount).containsExactly(2, 0, 1);

        // board: 4 units sold, clock: 1 unit
        assertThat(stats.topProducts()).extracting(SalesStatsResponse.TopProduct::name).containsExactly("Board", "Clock");
        assertThat(stats.topProducts().get(0).unitsSold()).isEqualTo(4);
    }

    @Test
    void emptyIntervalAndInvalidDates() {
        SalesStatsResponse empty = statsService.stats(DAY1, DAY1);
        assertThat(empty.orderCount()).isZero();
        assertThat(empty.averageOrderValueCents()).isZero();
        assertThat(empty.days()).hasSize(1);

        assertThatThrownBy(() -> statsService.stats(DAY1, DAY1.minusDays(1))).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> statsService.stats(DAY1, DAY1.plusYears(2))).isInstanceOf(ResponseStatusException.class);
    }
}
