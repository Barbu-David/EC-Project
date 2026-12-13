package ECom.ec_proj.code;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "discount_codes")
public class DiscountCode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    // redemptions allowed (null = unlimited)
    @Column(name = "max_usages")
    private Integer maxUsages;

    @Column(name = "current_usages", nullable = false)
    private int currentUsages = 0;

    // percentage value
    @Column(name = "discount_percentage", nullable = false, precision = 5, scale = 2)
    private BigDecimal discountPercentage;

    @Column(nullable = false)
    private boolean active = true;

    // prevents two simultaneous checkouts from exceeding maxUsages
    @Version
    private Long version;

    protected DiscountCode() {
        // Required by Hibernate
    }

    public DiscountCode(String code, Integer maxUsages, BigDecimal discountPercentage) {
        this.code = code.trim().toUpperCase();
        this.maxUsages = maxUsages;
        this.discountPercentage = discountPercentage;
    }

    public boolean hasUsagesRemaining() {
        return maxUsages == null || currentUsages < maxUsages;
    }

    public void incrementUsage() {
        if (!hasUsagesRemaining()) {
            throw new IllegalStateException("Discount code usage limit reached.");
        }
        this.currentUsages++;
    }

    public Long getId() { return id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code.trim().toUpperCase(); }

    public Integer getMaxUsages() { return maxUsages; }
    public void setMaxUsages(Integer maxUsages) { this.maxUsages = maxUsages; }

    public int getCurrentUsages() { return currentUsages; }

    public BigDecimal getDiscountPercentage() { return discountPercentage; }
    public void setDiscountPercentage(BigDecimal discountPercentage) {
        this.discountPercentage = discountPercentage;
    }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}