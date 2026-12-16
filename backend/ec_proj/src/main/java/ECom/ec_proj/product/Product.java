package ECom.ec_proj.product;

import ECom.ec_proj.category.Category;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(name = "price_cents", nullable = false)
    private long priceCents;

    @Column(nullable = false)
    private int stock;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    // image URLs, first one is the main image
    @ElementCollection
    @CollectionTable(name = "product_images", joinColumns = @JoinColumn(name = "product_id"))
    @OrderColumn(name = "position")
    @Column(name = "image_url")
    private List<String> images = new ArrayList<>();

    // "date added", used for sorting (B1)
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Product() {
        // Required by Hibernate
    }

    public Product(String name, String description, long priceCents, int stock) {
        update(name, description, priceCents, stock);
    }

    public void update(String name, String description, long priceCents, int stock) {
        this.name = name;
        this.description = description;
        this.priceCents = priceCents;
        this.stock = stock;
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public long getPriceCents() { return priceCents; }
    public int getStock() { return stock; }

    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }

    public List<String> getImages() { return images; }
    public void setImages(List<String> images) {
        this.images.clear();
        this.images.addAll(images);
    }

    public LocalDateTime getCreatedAt() { return createdAt; }
    // only used by the seed script, so "newest first" sorting has varied dates to show
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
