package ECom.ec_proj.cart;

import ECom.ec_proj.user.User;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "carts")
public class Cart {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "creation_time", nullable = false, updatable = false)
    private LocalDateTime creationTime;

    // Foreign key to users.id
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", referencedColumnName = "id", unique = true, nullable = true)
    private User user;

    // Connects to join entity
    @OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CartItem> items = new ArrayList<>();

    protected Cart() {
        // Required by Hibernate
    }

    public Cart(User user) {
        this.user = user;
    }

    @PrePersist
    protected void onCreate() {
        this.creationTime = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public LocalDateTime getCreationTime() { return creationTime; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public List<CartItem> getItems() { return items; }
}