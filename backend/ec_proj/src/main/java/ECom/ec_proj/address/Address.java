package ECom.ec_proj.address;

import ECom.ec_proj.user.User;
import jakarta.persistence.*;

@Entity
@Table(name = "addresses")
public class Address {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Embedded
    private AddressDetails details;

    protected Address() {
        // Required by Hibernate
    }

    public Address(User user, AddressDetails details) {
        this.user = user;
        this.details = details;
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public AddressDetails getDetails() { return details; }
    public void setDetails(AddressDetails details) { this.details = details; }
}