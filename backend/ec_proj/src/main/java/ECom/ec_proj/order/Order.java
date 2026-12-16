package ECom.ec_proj.order;

import ECom.ec_proj.address.AddressDetails;
import ECom.ec_proj.code.DiscountCode;
import ECom.ec_proj.user.User;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** All amounts are in cents. */
@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.NEW;

    @Column(name = "placed_at", nullable = false, updatable = false)
    private LocalDateTime placedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // shipping address copied at checkout, so later address changes do not alter the order
    @Embedded
    private AddressDetails shippingAddress;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_method", nullable = false, length = 20)
    private DeliveryMethod deliveryMethod;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "discount_code_id")
    private DiscountCode discountCode;

    @Column(name = "subtotal_cents", nullable = false)
    private long subtotalCents;

    @Column(name = "discount_cents", nullable = false)
    private long discountCents;

    @Column(name = "delivery_cents", nullable = false)
    private long deliveryCents;

    @Column(name = "total_cents", nullable = false)
    private long totalCents;

    @Column(name = "stripe_payment_intent_id")
    private String stripePaymentIntentId;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    protected Order() {
        // Required by Hibernate
    }

    public Order(User user, AddressDetails shippingAddress, DeliveryMethod deliveryMethod,
                 DiscountCode discountCode, OrderTotals totals) {
        this.user = user;
        this.shippingAddress = shippingAddress;
        this.deliveryMethod = deliveryMethod;
        this.discountCode = discountCode;
        this.subtotalCents = totals.subtotalCents();
        this.discountCents = totals.discountCents();
        this.deliveryCents = totals.deliveryCents();
        this.totalCents = totals.totalCents();
    }

    @PrePersist
    protected void onCreate() {
        if (placedAt == null) {
            placedAt = LocalDateTime.now();
        }
    }

    public void addItem(OrderItem item) {
        items.add(item);
        item.setOrder(this);
    }

    public Long getId() { return id; }

    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }

    public LocalDateTime getPlacedAt() { return placedAt; }
    // only used by the seed script and tests to create orders on past days
    public void setPlacedAt(LocalDateTime placedAt) { this.placedAt = placedAt; }

    public User getUser() { return user; }
    public AddressDetails getShippingAddress() { return shippingAddress; }
    public DeliveryMethod getDeliveryMethod() { return deliveryMethod; }
    public DiscountCode getDiscountCode() { return discountCode; }

    public long getSubtotalCents() { return subtotalCents; }
    public long getDiscountCents() { return discountCents; }
    public long getDeliveryCents() { return deliveryCents; }
    public long getTotalCents() { return totalCents; }

    public String getStripePaymentIntentId() { return stripePaymentIntentId; }
    public void setStripePaymentIntentId(String id) { this.stripePaymentIntentId = id; }

    public List<OrderItem> getItems() { return items; }
}
