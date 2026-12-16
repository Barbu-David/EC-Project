import { formatPrice } from "./api";

// Products, discount, delivery and total of a quote or an order (amounts in cents).
export default function Totals({ totals }) {
    return (
        <dl className="totals">
            <dt>Products</dt>
            <dd>{formatPrice(totals.subtotalCents)}</dd>
            {totals.discountCents > 0 && (
                <>
                    <dt>Discount{totals.discountCode && ` (${totals.discountCode})`}</dt>
                    <dd>-{formatPrice(totals.discountCents)}</dd>
                </>
            )}
            <dt>Delivery</dt>
            <dd>{formatPrice(totals.deliveryCents)}</dd>
            <dt className="total">Total</dt>
            <dd className="total">{formatPrice(totals.totalCents)}</dd>
        </dl>
    );
}
