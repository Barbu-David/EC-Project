package ECom.ec_proj.product;

/**
 * What the catalogue filters and sorts by (A2 + B1). Every filter is optional (null / false = not used);
 * the filters that are given are combined with AND.
 */
public record ProductSearchCriteria(
        String query,
        Long categoryId,
        Long minPriceCents,
        Long maxPriceCents,
        boolean inStockOnly,
        ProductSort sort
) {
    public static ProductSearchCriteria nameOnly(String query) {
        return new ProductSearchCriteria(query, null, null, null, false, ProductSort.NAME);
    }
}
