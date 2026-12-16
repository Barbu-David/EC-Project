package ECom.ec_proj.review;

import ECom.ec_proj.auth.AppUserPrincipal;
import ECom.ec_proj.review.dto.ProductReviewsResponse;
import ECom.ec_proj.review.dto.ReviewRequest;
import ECom.ec_proj.review.dto.ReviewResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** B3 reviews. Reading is public; writing needs a login; hiding is for admins. */
@RestController
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/api/products/{productId}/reviews")
    public ProductReviewsResponse productReviews(@AuthenticationPrincipal AppUserPrincipal me,
                                                 @PathVariable Long productId) {
        return reviewService.reviewsOf(productId, me == null ? null : me.getId());
    }

    @PostMapping("/api/reviews")
    public ResponseEntity<ReviewResponse> create(@AuthenticationPrincipal AppUserPrincipal me,
                                                 @Valid @RequestBody ReviewRequest request) {
        Review review = reviewService.create(me.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ReviewResponse.from(review));
    }

    @GetMapping("/api/admin/reviews")
    public List<ReviewResponse> allReviews() {
        return reviewService.findAll().stream().map(ReviewResponse::from).toList();
    }

    @PutMapping("/api/admin/reviews/{id}/hidden")
    public ReviewResponse setHidden(@PathVariable Long id, @RequestParam boolean hidden) {
        return ReviewResponse.from(reviewService.setHidden(id, hidden));
    }
}
