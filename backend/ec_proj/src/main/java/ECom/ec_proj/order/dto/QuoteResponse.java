package ECom.ec_proj.order.dto;

import ECom.ec_proj.order.OrderTotals;

/** The order summary shown before payment, calculated on the server. Amounts in cents. */
public record QuoteResponse(
        long subtotalCents,
        long discountCents,
        long deliveryCents,
        long totalCents,
        String discountCode
) {
    public static QuoteResponse of(OrderTotals totals, String discountCode) {
        return new QuoteResponse(totals.subtotalCents(), totals.discountCents(),
                totals.deliveryCents(), totals.totalCents(), discountCode);
    }
}
