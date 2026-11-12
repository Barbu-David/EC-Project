package ECom.ec_proj.product;

import ECom.ec_proj.product.dto.ProductRequest;
import ECom.ec_proj.product.dto.ProductResponse;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    // READ ALL
    public List<ProductResponse> findAll() {
        return repository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // READ ONE
    public ProductResponse findById(Long id) {
        Product product = getProduct(id);
        return toResponse(product);
    }

    // CREATE
    @Transactional
    public ProductResponse create(ProductRequest request) {

        Product product = new Product(
                request.name(),
                request.description(),
                request.priceCents(),
                request.stock()
        );
        setImages(product, request.images());
        Product saved = repository.save(product);

        return toResponse(saved);
    }

    // UPDATE
    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {

        Product product = getProduct(id);

        product.update(
                request.name(),
                request.description(),
                request.priceCents(),
                request.stock()
        );
        setImages(product, request.images());
        Product updated = repository.save(product);

        return toResponse(updated);
    }

    // DELETE
    @Transactional
    public void delete(Long id) {

        Product product = getProduct(id);

        repository.delete(product);
    }

    // HELPERS

    private Product getProduct(Long id) {
        return repository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Product not found: " + id
                        )
                );
    }

    private void setImages(Product p, List<String> images) {
    if (images == null) return;

    if (images.stream().anyMatch(
        url -> !url.matches("(?i).*\\.jpe?g(?:\\?.*)?$")))
        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST, "Only JPEG images allowed");

    p.setImages(images);
}

    private ProductResponse toResponse(Product product) {
       return new ProductResponse(
        product.getId(),
        product.getName(),
        product.getDescription(),
        product.getPriceCents(),
        product.getStock(),
        product.getImages());
    }
}