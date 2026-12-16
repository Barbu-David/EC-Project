package ECom.ec_proj.review;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByProductIdAndHiddenFalseOrderByCreatedAtDesc(Long productId);

    List<Review> findAllByOrderByCreatedAtDesc();

    boolean existsByProductIdAndUserId(Long productId, Long userId);

    /** Ratings of several products in one query (hidden reviews do not count). */
    @Query("""
            select new ECom.ec_proj.review.RatingSummary(r.product.id, avg(r.rating), count(r))
            from Review r
            where r.hidden = false and r.product.id in :productIds
            group by r.product.id
            """)
    List<RatingSummary> summariesFor(@Param("productIds") Collection<Long> productIds);
}
