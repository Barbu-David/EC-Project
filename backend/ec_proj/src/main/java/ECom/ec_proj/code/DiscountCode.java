package ECom.ec_proj.code;

import jakarta.persistence.*;

import java.time.LocalDate;

/** B5: a discount code with an expiry date and a maximum number of uses. */
@Entity
@Table(name = "discount_codes")
public class DiscountCode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DiscountType type;

    // percent (PERCENTAGE) or cents (FIXED_AMOUNT)
    @Column(name = "discount_value", nullable = false)
    private long value;

    // last day the code can be used
    @Column(name = "expires_on", nullable = false)
    private LocalDate expiresOn;

    // null = unlimited
    @Column(name = "max_uses")
    private Integer maxUses;

    @Column(name = "times_used", nullable = false)
    private int timesUsed = 0;

    @Column(nullable = false)
    private boolean active = true;

    // two payments using the last allowed use at the same time cannot both increase timesUsed
    @Version
    private Long version;

    protected DiscountCode() {
        // Required by Hibernate
    }

    public DiscountCode(String code, DiscountType type, long value, LocalDate expiresOn, Integer maxUses) {
        this.code = normalize(code);
        this.type = type;
        this.value = value;
        this.expiresOn = expiresOn;
        this.maxUses = maxUses;
    }

    public static String normalize(String code) {
        return code.trim().toUpperCase();
    }

    /** Why the code cannot be used today, or null if it can. */
    public String problemOn(LocalDate today) {
        if (!active) return "This discount code is no longer active.";
        if (today.isAfter(expiresOn)) return "This discount code has expired.";
        if (maxUses != null && timesUsed >= maxUses) return "This discount code has reached its usage limit.";
        return null;
    }

    /** Cents taken off a subtotal; never more than the subtotal itself. */
    public long discountFor(long subtotalCents) {
        long discount = switch (type) {
            case PERCENTAGE -> Math.round(subtotalCents * value / 100.0);
            case FIXED_AMOUNT -> value;
        };
        return Math.min(discount, subtotalCents);
    }

    public void recordUse() {
        timesUsed++;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public DiscountType getType() { return type; }
    public long getValue() { return value; }
    public LocalDate getExpiresOn() { return expiresOn; }
    public Integer getMaxUses() { return maxUses; }
    public int getTimesUsed() { return timesUsed; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
