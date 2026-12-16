package ECom.ec_proj.product;

import org.springframework.data.jpa.domain.Specification;

/**
 * Reusable query building blocks for product search.
 * Each method returns a filter that can be combined with the others
 * (e.g. category, price range, availability for B1 later on).
 */
public final class ProductSpecifications {

    private ProductSpecifications() {
    }

    /**
     * Case-insensitive "name contains" match. A blank query matches every product.
     * LIKE wildcards typed by the user (% and _) are escaped so they match literally.
     */
    public static Specification<Product> nameContains(String query) {
        if (query == null || query.isBlank()) {
            return (root, cq, cb) -> cb.conjunction();
        }
        String escaped = query.trim().toLowerCase()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        String pattern = "%" + escaped + "%";

        return (root, cq, cb) -> cb.like(cb.lower(root.get("name")), pattern, '\\');
    }
}
