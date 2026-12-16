package ECom.ec_proj.product.dto;

import ECom.ec_proj.product.Product;
import ECom.ec_proj.review.RatingSummary;

import java.time.LocalDateTime;
import java.util.List;

public record ProductResponse(
        Long id,
        String name,
        String description,
        long priceCents,
        int stock,
        List<String> images,
        Long categoryId,
        String categoryName,
        LocalDateTime createdAt,
        Double averageRating,   // null when there are no reviews (B3)
        long reviewCount
) {
    public static ProductResponse from(Product p, RatingSummary rating) {
        return new ProductResponse(
                p.getId(),
                p.getName(),
                p.getDescription(),
                p.getPriceCents(),
                p.getStock(),
                List.copyOf(p.getImages()),
                p.getCategory() == null ? null : p.getCategory().getId(),
                p.getCategory() == null ? null : p.getCategory().getName(),
                p.getCreatedAt(),
                rating == null ? null : rating.average(),
                rating == null ? 0 : rating.count()
        );
    }
}
