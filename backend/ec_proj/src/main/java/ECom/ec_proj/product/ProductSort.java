package ECom.ec_proj.product;

import org.springframework.data.domain.Sort;

/** B1: catalogue sort orders, selected with ?sort=. */
public enum ProductSort {
    // each order ends with the id, so products with equal values always come in the same order
    // and pages never overlap
    NAME("name", Sort.by("name", "id")),
    PRICE_ASC("price_asc", Sort.by("priceCents", "id")),
    PRICE_DESC("price_desc", Sort.by(Sort.Direction.DESC, "priceCents").and(Sort.by("id"))),
    NEWEST("newest", Sort.by(Sort.Direction.DESC, "createdAt", "id")),
    OLDEST("oldest", Sort.by("createdAt", "id"));

    private final String param;
    private final Sort sort;

    ProductSort(String param, Sort sort) {
        this.param = param;
        this.sort = sort;
    }

    public Sort toSort() {
        return sort;
    }

    /** Parses ?sort=; blank means NAME, an unknown value gives null. */
    public static ProductSort fromParam(String value) {
        if (value == null || value.isBlank()) {
            return NAME;
        }
        for (ProductSort s : values()) {
            if (s.param.equalsIgnoreCase(value.trim())) {
                return s;
            }
        }
        return null;
    }
}
