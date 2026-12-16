package ECom.ec_proj.stats;

import java.time.LocalDate;
import java.util.List;

/** B4: sales between two dates (inclusive). Amounts in cents. */
public record SalesStatsResponse(
        LocalDate from,
        LocalDate to,
        int orderCount,
        long revenueCents,
        long averageOrderValueCents,
        List<Day> days,
        List<TopProduct> topProducts
) {
    public record Day(LocalDate date, int orderCount, long revenueCents) {}

    public record TopProduct(Long productId, String name, long unitsSold, long revenueCents) {}
}
