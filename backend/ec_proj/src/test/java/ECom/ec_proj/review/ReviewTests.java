package ECom.ec_proj.review;

import ECom.ec_proj.TestOrders;
import ECom.ec_proj.order.OrderRepository;
import ECom.ec_proj.order.OrderStatus;
import ECom.ec_proj.product.Product;
import ECom.ec_proj.product.ProductRepository;
import ECom.ec_proj.product.ProductService;
import ECom.ec_proj.review.dto.ProductReviewsResponse;
import ECom.ec_proj.review.dto.ReviewRequest;
import ECom.ec_proj.user.User;
import ECom.ec_proj.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** B3: only buyers can review; hidden reviews do not count in the average. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ReviewTests {

    @Autowired private ReviewService reviewService;
    @Autowired private ProductService productService;
    @Autowired private UserService userService;
    @Autowired private ProductRepository productRepository;
    @Autowired private OrderRepository orderRepository;

    private Product clock;

    @BeforeEach
    void setUp() {
        clock = productRepository.save(new Product("Chess clock", "test", 3_000, 10));
    }

    private User buyer(String name, OrderStatus status) {
        User user = userService.registerUser(name, name + "@example.com", "password-123");
        orderRepository.save(TestOrders.order(user, clock, 1, status, LocalDateTime.now()));
        return user;
    }

    private Review review(User user, int rating) {
        return reviewService.create(user.getId(), new ReviewRequest(clock.getId(), rating, "My review"));
    }

    private static HttpStatus statusOf(Throwable e) {
        return HttpStatus.valueOf(((ResponseStatusException) e).getStatusCode().value());
    }

    @Test
    void onlyCustomersWhoPaidForTheProductCanReviewItOnce() {
        User stranger = userService.registerUser("nina", "nina@example.com", "password-123");
        User unpaid = buyer("oscar", OrderStatus.NEW);
        User paid = buyer("paula", OrderStatus.DELIVERED);

        assertThatThrownBy(() -> review(stranger, 5)).satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.FORBIDDEN));
        assertThatThrownBy(() -> review(unpaid, 5)).satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.FORBIDDEN));

        assertThat(reviewService.reviewsOf(clock.getId(), paid.getId()).canReview()).isTrue();
        review(paid, 4);
        assertThat(reviewService.reviewsOf(clock.getId(), paid.getId()).canReview()).isFalse();
        assertThatThrownBy(() -> review(paid, 5)).satisfies(e -> assertThat(statusOf(e)).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void averageRatingIgnoresHiddenReviews() {
        review(buyer("quinn", OrderStatus.PAID), 5);
        Review bad = review(buyer("rita", OrderStatus.SHIPPED), 1);

        assertThat(productService.findById(clock.getId()).averageRating()).isEqualTo(3.0);
        assertThat(productService.findById(clock.getId()).reviewCount()).isEqualTo(2);

        reviewService.setHidden(bad.getId(), true);

        ProductReviewsResponse visible = reviewService.reviewsOf(clock.getId(), null);
        assertThat(visible.reviewCount()).isEqualTo(1);
        assertThat(visible.averageRating()).isEqualTo(5.0);
        assertThat(visible.canReview()).isFalse(); // not logged in
        assertThat(productService.findById(clock.getId()).averageRating()).isEqualTo(5.0);
    }
}
