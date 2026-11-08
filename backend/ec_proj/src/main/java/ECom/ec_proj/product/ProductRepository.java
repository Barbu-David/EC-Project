package ECom.ec_proj.product;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository 
        extends JpaRepository<Product, Long> { // good stuff
}