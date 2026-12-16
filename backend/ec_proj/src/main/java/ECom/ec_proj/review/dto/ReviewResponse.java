package ECom.ec_proj.review.dto;

import ECom.ec_proj.review.Review;

import java.time.LocalDateTime;

public record ReviewResponse(
        Long id,
        Long productId,
        String productName,
        String username,
        int rating,
        String comment,
        LocalDateTime createdAt,
        boolean hidden
) {
    public static ReviewResponse from(Review r) {
        return new ReviewResponse(r.getId(), r.getProduct().getId(), r.getProduct().getName(),
                r.getUser().getUsername(), r.getRating(), r.getComment(), r.getCreatedAt(), r.isHidden());
    }
}
