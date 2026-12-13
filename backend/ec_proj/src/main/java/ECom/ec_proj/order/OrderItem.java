package ECom.ec_proj.order;

import ECom.ec_proj.product.Product;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(
        name = "order_items",
        uniqueConstraints = @UniqueConstraint(columnNames = {"order_id", "product_id"})
)
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private int quantity;

    // Snapshot of price at the moment the order was placed
    @Column(name = "price_per_unit", nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePerUnit;

    protected OrderItem() {
        // Required by Hibernate
    }

    public OrderItem(Product product, int quantity, BigDecimal pricePerUnit) {
        this.product = product;
        this.quantity = quantity;
        this.pricePerUnit = pricePerUnit;
    }

    public Long getId() { return id; }

    public Order getOrder() { return order; }
    void setOrder(Order order) { this.order = order; } // package-private; managed by Order.addItem()

    public Product getProduct() { return product; }

    public int getQuantity() { return quantity; }

    public BigDecimal getPricePerUnit() { return pricePerUnit; }
}