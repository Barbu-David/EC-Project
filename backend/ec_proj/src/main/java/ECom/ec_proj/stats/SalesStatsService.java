package ECom.ec_proj.stats;

import ECom.ec_proj.order.Order;
import ECom.ec_proj.order.OrderItem;
import ECom.ec_proj.order.OrderRepository;
import ECom.ec_proj.order.OrderStatus;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

/** B4 sales dashboard. Counts paid orders (PAID, SHIPPED, DELIVERED) by the day they were placed. */
@Service
@Transactional(readOnly = true)
public class SalesStatsService {

    static final int MAX_DAYS = 366;

    private final OrderRepository orderRepository;

    public SalesStatsService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public SalesStatsResponse stats(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The start date is after the end date.");
        }
        if (ChronoUnit.DAYS.between(from, to) >= MAX_DAYS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose an interval of at most one year.");
        }

        List<Order> orders = orderRepository.findPlacedBetween(
                OrderStatus.PAID_STATUSES, from.atStartOfDay(), to.plusDays(1).atStartOfDay());

        // one entry per day, including days without sales, so the chart has no gaps
        Map<LocalDate, List<Order>> byDay = new TreeMap<>();
        for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) {
            byDay.put(day, new ArrayList<>());
        }
        orders.forEach(o -> byDay.get(o.getPlacedAt().toLocalDate()).add(o));

        List<SalesStatsResponse.Day> days = byDay.entrySet().stream()
                .map(e -> new SalesStatsResponse.Day(e.getKey(), e.getValue().size(), revenue(e.getValue())))
                .toList();

        long revenue = revenue(orders);
        long average = orders.isEmpty() ? 0 : Math.round((double) revenue / orders.size());
        return new SalesStatsResponse(from, to, orders.size(), revenue, average, days, topProducts(orders));
    }

    private static long revenue(List<Order> orders) {
        return orders.stream().mapToLong(Order::getTotalCents).sum();
    }

    /** The 5 products with the most units sold (ties: higher revenue first). */
    private static List<SalesStatsResponse.TopProduct> topProducts(List<Order> orders) {
        Map<Long, SalesStatsResponse.TopProduct> totals = new HashMap<>();
        for (Order order : orders) {
            for (OrderItem item : order.getItems()) {
                Long id = item.getProduct().getId();
                SalesStatsResponse.TopProduct old = totals.getOrDefault(id,
                        new SalesStatsResponse.TopProduct(id, item.getProduct().getName(), 0, 0));
                totals.put(id, new SalesStatsResponse.TopProduct(id, old.name(),
                        old.unitsSold() + item.getQuantity(), old.revenueCents() + item.getLineTotalCents()));
            }
        }
        return totals.values().stream()
                .sorted(Comparator.comparingLong(SalesStatsResponse.TopProduct::unitsSold)
                        .thenComparingLong(SalesStatsResponse.TopProduct::revenueCents)
                        .reversed())
                .limit(5)
                .toList();
    }
}
