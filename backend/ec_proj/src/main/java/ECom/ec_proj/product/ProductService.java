package ECom.ec_proj.product;

import ECom.ec_proj.product.dto.ProductPageResponse;
import ECom.ec_proj.product.dto.ProductRequest;
import ECom.ec_proj.product.dto.ProductResponse;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ProductService {

    public static final int MAX_PAGE_SIZE = 24;
    public static final int MAX_QUERY_LENGTH = 100;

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

    // SEARCH (paginated). page is 0-based; size is capped at MAX_PAGE_SIZE (A1: at most 24 per page).
    public ProductPageResponse search(String query, int page, int size) {
        if (page < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must be 0 or greater");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Page size must be between 1 and " + MAX_PAGE_SIZE);
        }

        String trimmed = (query == null) ? "" : query.trim();
        if (trimmed.length() > MAX_QUERY_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Search text must be at most " + MAX_QUERY_LENGTH + " characters");
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by("name").ascending().and(Sort.by("id")));
        Page<Product> result = repository.findAll(ProductSpecifications.nameContains(trimmed), pageable);

        return new ProductPageResponse(
                result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                trimmed
        );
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