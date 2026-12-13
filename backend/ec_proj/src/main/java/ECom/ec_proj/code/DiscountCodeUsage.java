package ECom.ec_proj.code;

import ECom.ec_proj.user.User;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "discount_code_usages",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "code_id"})
)
public class DiscountCodeUsage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "code_id", nullable = false)
    private DiscountCode discountCode;

    @Column(name = "used_at", nullable = false, updatable = false)
    private LocalDateTime usedAt;

    protected DiscountCodeUsage() {
        // Required by Hibernate
    }

    public DiscountCodeUsage(User user, DiscountCode discountCode) {
        this.user = user;
        this.discountCode = discountCode;
    }

    @PrePersist
    protected void onCreate() {
        this.usedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public DiscountCode getDiscountCode() { return discountCode; }
    public LocalDateTime getUsedAt() { return usedAt; }
}