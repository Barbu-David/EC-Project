package ECom.ec_proj.review.dto;

import java.util.List;

/** Reviews on a product page; canReview tells the page whether to show the review form. */
public record ProductReviewsResponse(
        Double averageRating,
        int reviewCount,
        List<ReviewResponse> reviews,
        boolean canReview
) {}
