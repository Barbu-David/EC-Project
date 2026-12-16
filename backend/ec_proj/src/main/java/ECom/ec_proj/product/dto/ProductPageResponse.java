package ECom.ec_proj.product.dto;

import java.util.List;

/**
 * One page of products. page is 0-based.
 */
public record ProductPageResponse(
        List<ProductResponse> items,
        int page,
        int size,
        long totalItems,
        int totalPages,
        String query
) {}
