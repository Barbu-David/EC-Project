package ECom.ec_proj.review;

/** Average rating and number of visible reviews of one product. */
public record RatingSummary(Long productId, Double average, Long count) {}
