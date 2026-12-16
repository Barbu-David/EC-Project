package ECom.ec_proj.product;

import ECom.ec_proj.cart.CartItemRepository;
import ECom.ec_proj.category.Category;
import ECom.ec_proj.category.CategoryRepository;
import ECom.ec_proj.order.OrderItemRepository;
import ECom.ec_proj.product.dto.ProductPageResponse;
import ECom.ec_proj.product.dto.ProductRequest;
import ECom.ec_proj.product.dto.ProductResponse;
import ECom.ec_proj.review.RatingSummary;
import ECom.ec_proj.review.ReviewRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ProductService {

    public static final int MAX_PAGE_SIZE = 24;     // A1: at most 24 products per page
    public static final int MAX_QUERY_LENGTH = 100;

    // uploaded images (/images/...) or links to jpg/png/webp files
    private static final String IMAGE_URL_PATTERN = "(?i)^(/images/|https?://)\\S+\\.(jpe?g|png|webp)(\\?\\S*)?$";

    private final ProductRepository repository;
    private final CategoryRepository categoryRepository;
    private final ReviewRepository reviewRepository;
    private final OrderItemRepository orderItemRepository;
    private final CartItemRepository cartItemRepository;

    public ProductService(ProductRepository repository, CategoryRepository categoryRepository,
                          ReviewRepository reviewRepository, OrderItemRepository orderItemRepository,
                          CartItemRepository cartItemRepository) {
        this.repository = repository;
        this.categoryRepository = categoryRepository;
        this.reviewRepository = reviewRepository;
        this.orderItemRepository = orderItemRepository;
        this.cartItemRepository = cartItemRepository;
    }

    /** Every product, for the admin table. */
    public List<ProductResponse> findAll() {
        return toResponses(repository.findAll(Sort.by("name")));
    }

    public ProductPageResponse search(String query, int page, int size) {
        return search(ProductSearchCriteria.nameOnly(query), page, size);
    }

    /** One page of the catalogue (A1), filtered by name (A2) and the B1 filters. page is 0-based. */
    public ProductPageResponse search(ProductSearchCriteria criteria, int page, int size) {
        if (page < 0) {
            throw badRequest("Page must be 0 or greater");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw badRequest("Page size must be between 1 and " + MAX_PAGE_SIZE);
        }
        String query = criteria.query() == null ? "" : criteria.query().trim();
        if (query.length() > MAX_QUERY_LENGTH) {
            throw badRequest("Search text must be at most " + MAX_QUERY_LENGTH + " characters");
        }
        Long min = criteria.minPriceCents();
        Long max = criteria.maxPriceCents();
        if ((min != null && min < 0) || (max != null && max < 0)) {
            throw badRequest("Prices cannot be negative");
        }
        if (min != null && max != null && min > max) {
            throw badRequest("Minimum price is higher than maximum price");
        }
        ProductSort sort = criteria.sort() == null ? ProductSort.NAME : criteria.sort();

        ProductSearchCriteria clean = new ProductSearchCriteria(
                query, criteria.categoryId(), min, max, criteria.inStockOnly(), sort);
        Page<Product> result = repository.findAll(
                ProductSpecifications.matching(clean), PageRequest.of(page, size, sort.toSort()));

        return new ProductPageResponse(toResponses(result.getContent()), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages(), query);
    }

    public ProductResponse findById(Long id) {
        return toResponses(List.of(getProduct(id))).get(0);
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product product = new Product(request.name().trim(), request.description().trim(),
                request.priceCents(), request.stock());
        applyImagesAndCategory(product, request);
        return findById(repository.save(product).getId());
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = getProduct(id);
        product.update(request.name().trim(), request.description().trim(), request.priceCents(), request.stock());
        applyImagesAndCategory(product, request);
        return findById(id);
    }

    /** Products that were ordered stay, so order history keeps working: set their stock to 0 instead. */
    @Transactional
    public void delete(Long id) {
        Product product = getProduct(id);
        if (orderItemRepository.existsByProductId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This product appears in orders and cannot be deleted. Set its stock to 0 instead.");
        }
        cartItemRepository.deleteByProductId(id);
        repository.delete(product);
    }

    // ---------------------------------------------------------------- helpers

    private Product getProduct(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found: " + id));
    }

    private void applyImagesAndCategory(Product product, ProductRequest request) {
        List<String> images = request.images() == null ? List.of() : request.images().stream().map(String::trim).toList();
        if (images.stream().anyMatch(url -> !url.matches(IMAGE_URL_PATTERN))) {
            throw badRequest("Images must be uploaded files or links to .jpg, .png or .webp files");
        }
        product.setImages(images);

        Category category = request.categoryId() == null ? null
                : categoryRepository.findById(request.categoryId())
                        .orElseThrow(() -> badRequest("Category not found: " + request.categoryId()));
        product.setCategory(category);
    }

    /** Maps products to responses, adding their average ratings with one extra query. */
    private List<ProductResponse> toResponses(List<Product> products) {
        if (products.isEmpty()) {
            return List.of();
        }
        Map<Long, RatingSummary> ratings = reviewRepository
                .summariesFor(products.stream().map(Product::getId).toList()).stream()
                .collect(Collectors.toMap(RatingSummary::productId, Function.identity()));
        return products.stream().map(p -> ProductResponse.from(p, ratings.get(p.getId()))).toList();
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
