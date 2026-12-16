package ECom.ec_proj.product;

import ECom.ec_proj.product.dto.ProductPageResponse;
import ECom.ec_proj.product.dto.ProductRequest;
import ECom.ec_proj.product.dto.ProductResponse;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    // GET /api/products
    @GetMapping
    public ResponseEntity<List<ProductResponse>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    // GET /api/products/search?q=&category=&minPriceCents=&maxPriceCents=&inStock=&sort=&page=&size=
    // Paginated catalogue listing (A1/A2) with combinable filters and sorting (B1). page is 0-based.
    // sort: name (default), price_asc, price_desc, newest, oldest
    @GetMapping("/search")
    public ResponseEntity<ProductPageResponse> search(
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(name = "category", required = false) Long categoryId,
            @RequestParam(required = false) Long minPriceCents,
            @RequestParam(required = false) Long maxPriceCents,
            @RequestParam(defaultValue = "false") boolean inStock,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + ProductService.MAX_PAGE_SIZE) int size
    ) {
        ProductSort productSort = ProductSort.fromParam(sort);
        if (productSort == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Unknown sort '" + sort + "'. Use name, price_asc, price_desc, newest or oldest.");
        }
        ProductSearchCriteria criteria = new ProductSearchCriteria(
                query, categoryId, minPriceCents, maxPriceCents, inStock, productSort);
        return ResponseEntity.ok(service.search(criteria, page, size));
    }

    // GET /api/products/{id}
    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> findById(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(service.findById(id));
    }

    // POST /api/products
    @PostMapping
    public ResponseEntity<ProductResponse> create(
            @Valid @RequestBody ProductRequest request
    ) {
        ProductResponse created = service.create(request);

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();

        return ResponseEntity.created(location).body(created);
    }

    // PUT /api/products/{id}
    @PutMapping("/{id}")
    public ResponseEntity<ProductResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request
    ) {
        return ResponseEntity.ok(service.update(id, request));
    }

    // DELETE /api/products/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id
    ) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}