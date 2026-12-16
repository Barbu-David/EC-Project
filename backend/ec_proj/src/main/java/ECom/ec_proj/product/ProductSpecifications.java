package ECom.ec_proj.product;

import org.springframework.data.jpa.domain.Specification;

/**
 * Reusable query building blocks for product search. Each method returns one filter;
 * a null argument means "no filter" (matches everything). ProductService combines them with AND.
 */
public final class ProductSpecifications {

    private ProductSpecifications() {
    }

    private static Specification<Product> any() {
        return (root, cq, cb) -> cb.conjunction();
    }

    /**
     * Case-insensitive "name contains" match. A blank query matches every product.
     * LIKE wildcards typed by the user (% and _) are escaped so they match literally.
     */
    public static Specification<Product> nameContains(String query) {
        if (query == null || query.isBlank()) {
            return any();
        }
        String escaped = query.trim().toLowerCase()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        String pattern = "%" + escaped + "%";

        return (root, cq, cb) -> cb.like(cb.lower(root.get("name")), pattern, '\\');
    }

    public static Specification<Product> inCategory(Long categoryId) {
        if (categoryId == null) {
            return any();
        }
        return (root, cq, cb) -> cb.equal(root.get("category").get("id"), categoryId);
    }

    public static Specification<Product> priceAtLeast(Long minCents) {
        if (minCents == null) {
            return any();
        }
        return (root, cq, cb) -> cb.greaterThanOrEqualTo(root.get("priceCents"), minCents);
    }

    public static Specification<Product> priceAtMost(Long maxCents) {
        if (maxCents == null) {
            return any();
        }
        return (root, cq, cb) -> cb.lessThanOrEqualTo(root.get("priceCents"), maxCents);
    }

    public static Specification<Product> inStock(boolean onlyInStock) {
        if (!onlyInStock) {
            return any();
        }
        return (root, cq, cb) -> cb.greaterThan(root.get("stock"), 0);
    }

    public static Specification<Product> matching(ProductSearchCriteria c) {
        return nameContains(c.query())
                .and(inCategory(c.categoryId()))
                .and(priceAtLeast(c.minPriceCents()))
                .and(priceAtMost(c.maxPriceCents()))
                .and(inStock(c.inStockOnly()));
    }
}
