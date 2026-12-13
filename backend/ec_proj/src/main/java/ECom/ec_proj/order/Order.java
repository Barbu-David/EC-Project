package ECom.ec_proj.order;

import ECom.ec_proj.address.AddressDetails;
import ECom.ec_proj.code.DiscountCode;
import ECom.ec_proj.user.User;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    @Column(name = "total_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalPrice;

    @Column(name = "placed_at", nullable = false, updatable = false)
    private LocalDateTime placedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Optional: many orders can reference the same discount code
    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "code_id", nullable = true)
    private DiscountCode discountCode;

    // Immutable shipping address snapshot at the time of checkout
    @Embedded
    private AddressDetails shippingAddress;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    protected Order() {
        // Required by Hibernate
    }

    public Order(
            User user,
            AddressDetails shippingAddress,
            BigDecimal totalPrice,
            DiscountCode discountCode
    ) {
        this.user = user;
        this.shippingAddress = shippingAddress;
        this.totalPrice = totalPrice;
        this.discountCode = discountCode;
        this.status = OrderStatus.PENDING;
    }

    @PrePersist
    protected void onCreate() {
        this.placedAt = LocalDateTime.now();
        if (this.status == null) {
            this.status = OrderStatus.PENDING;
        }
    }

    // Helper to keep both sides of the relationship in sync
    public void addItem(OrderItem item) {
        items.add(item);
        item.setOrder(this);
    }

    public Long getId() { return id; }

    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }

    public BigDecimal getTotalPrice() { return totalPrice; }
    public void setTotalPrice(BigDecimal totalPrice) { this.totalPrice = totalPrice; }

    public LocalDateTime getPlacedAt() { return placedAt; }

    public User getUser() { return user; }

    public DiscountCode getDiscountCode() { return discountCode; }
    public void setDiscountCode(DiscountCode discountCode) { this.discountCode = discountCode; }

    public AddressDetails getShippingAddress() { return shippingAddress; }

    public List<OrderItem> getItems() { return items; }
}