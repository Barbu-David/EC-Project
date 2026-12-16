package ECom.ec_proj.review;

import ECom.ec_proj.order.OrderItemRepository;
import ECom.ec_proj.order.OrderStatus;
import ECom.ec_proj.product.Product;
import ECom.ec_proj.product.ProductRepository;
import ECom.ec_proj.review.dto.ProductReviewsResponse;
import ECom.ec_proj.review.dto.ReviewRequest;
import ECom.ec_proj.review.dto.ReviewResponse;
import ECom.ec_proj.user.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final OrderItemRepository orderItemRepository;
    private final UserService userService;

    public ReviewService(ReviewRepository reviewRepository, ProductRepository productRepository,
                         OrderItemRepository orderItemRepository, UserService userService) {
        this.reviewRepository = reviewRepository;
        this.productRepository = productRepository;
        this.orderItemRepository = orderItemRepository;
        this.userService = userService;
    }

    /** Visible reviews of a product. userId may be null (not logged in). */
    public ProductReviewsResponse reviewsOf(Long productId, Long userId) {
        List<ReviewResponse> reviews = reviewRepository.findByProductIdAndHiddenFalseOrderByCreatedAtDesc(productId)
                .stream().map(ReviewResponse::from).toList();
        Double average = reviews.isEmpty() ? null
                : reviews.stream().mapToInt(ReviewResponse::rating).average().orElse(0);
        boolean canReview = userId != null && hasBought(userId, productId)
                && !reviewRepository.existsByProductIdAndUserId(productId, userId);
        return new ProductReviewsResponse(average, reviews.size(), reviews, canReview);
    }

    @Transactional
    public Review create(Long userId, ReviewRequest request) {
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        if (!hasBought(userId, product.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only customers who bought this product can review it.");
        }
        if (reviewRepository.existsByProductIdAndUserId(product.getId(), userId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already reviewed this product.");
        }
        String comment = request.comment() == null || request.comment().isBlank() ? null : request.comment().trim();
        return reviewRepository.save(new Review(product, userService.getUserById(userId), request.rating(), comment));
    }

    public List<Review> findAll() {
        return reviewRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public Review setHidden(Long reviewId, boolean hidden) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Review not found"));
        review.setHidden(hidden);
        return review;
    }

    private boolean hasBought(Long userId, Long productId) {
        return orderItemRepository.existsByOrderUserIdAndProductIdAndOrderStatusIn(
                userId, productId, OrderStatus.PAID_STATUSES);
    }
}
