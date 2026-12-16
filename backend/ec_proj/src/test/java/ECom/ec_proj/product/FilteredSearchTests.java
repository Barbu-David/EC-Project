package ECom.ec_proj.product;

import ECom.ec_proj.category.Category;
import ECom.ec_proj.category.CategoryRepository;
import ECom.ec_proj.product.dto.ProductPageResponse;
import ECom.ec_proj.product.dto.ProductResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** B1: combinable filters (category, price range, availability) and sorting by price and date added. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class FilteredSearchTests {

    @Autowired private ProductRepository productRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductService service;
    @Autowired private WebApplicationContext context;

    private Category coffee;
    private Category tea;

    private LocalDateTime addedAt = LocalDateTime.of(2026, 1, 1, 12, 0);

    // each product is added one day after the previous one
    private void add(String name, long priceCents, int stock, Category category) {
        Product p = new Product(name, "test", priceCents, stock);
        p.setCategory(category);
        p.setCreatedAt(addedAt);
        addedAt = addedAt.plusDays(1);
        productRepository.save(p);
    }

    @BeforeEach
    void seed() {
        coffee = categoryRepository.save(new Category("Coffee"));
        tea = categoryRepository.save(new Category("Tea"));
        // inserted in this order, so "newest" is the last one
        add("Espresso Beans", 1_500, 10, coffee);
        add("Decaf Beans", 1_200, 0, coffee);
        add("Coffee Grinder", 6_000, 3, coffee);
        add("Green Tea", 800, 25, tea);
        add("Tea Infuser", 1_000, 0, tea);
    }

    private static ProductSearchCriteria criteria(String q, Long category, Long min, Long max,
                                                  boolean inStock, ProductSort sort) {
        return new ProductSearchCriteria(q, category, min, max, inStock, sort);
    }

    private List<String> names(ProductSearchCriteria c) {
        ProductPageResponse page = service.search(c, 0, 24);
        return page.items().stream().map(ProductResponse::name).toList();
    }

    @Test
    void filtersByCategory() {
        assertThat(names(criteria(null, tea.getId(), null, null, false, ProductSort.NAME)))
                .containsExactly("Green Tea", "Tea Infuser");
    }

    @Test
    void filtersByPriceRangeInclusive() {
        assertThat(names(criteria(null, null, 1_000L, 1_500L, false, ProductSort.PRICE_ASC)))
                .containsExactly("Tea Infuser", "Decaf Beans", "Espresso Beans");
    }

    @Test
    void filtersByAvailability() {
        assertThat(names(criteria(null, null, null, null, true, ProductSort.NAME)))
                .containsExactly("Coffee Grinder", "Espresso Beans", "Green Tea");
    }

    @Test
    void filtersCombineWithSearchText() {
        assertThat(names(criteria("beans", coffee.getId(), null, 2_000L, true, ProductSort.NAME)))
                .containsExactly("Espresso Beans");
    }

    @Test
    void sortsByPriceAndDateAdded() {
        assertThat(names(criteria(null, null, null, null, false, ProductSort.PRICE_DESC)).get(0))
                .isEqualTo("Coffee Grinder");
        assertThat(names(criteria(null, null, null, null, false, ProductSort.PRICE_ASC)).get(0))
                .isEqualTo("Green Tea");
        assertThat(names(criteria(null, null, null, null, false, ProductSort.NEWEST)).get(0))
                .isEqualTo("Tea Infuser");
        assertThat(names(criteria(null, null, null, null, false, ProductSort.OLDEST)).get(0))
                .isEqualTo("Espresso Beans");
    }

    @Test
    void rejectsImpossiblePriceRange() {
        assertThatThrownBy(() -> service.search(criteria(null, null, 5_000L, 1_000L, false, null), 0, 24))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void endpointReadsFiltersFromTheUrl() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();

        mvc.perform(get("/api/products/search")
                        .param("category", coffee.getId().toString())
                        .param("maxPriceCents", "2000")
                        .param("inStock", "true")
                        .param("sort", "price_desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].name").value("Espresso Beans"))
                .andExpect(jsonPath("$.items[0].categoryName").value("Coffee"));

        mvc.perform(get("/api/products/search").param("sort", "cheapest"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());

        mvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Coffee"));
    }
}
