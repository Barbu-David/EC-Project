package ECom.ec_proj.product;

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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ProductSearchTests {

    @Autowired
    private ProductRepository repository;

    @Autowired
    private ProductService service;

    @Autowired
    private WebApplicationContext context;

    @BeforeEach
    void seed() {
        repository.deleteAll();
        repository.save(new Product("Espresso Machine", "Makes espresso", 49_900, 5));
        repository.save(new Product("Espresso Cups (set of 4)", "Ceramic cups", 2_500, 0));
        repository.save(new Product("French Press", "Glass press", 3_000, 12));
        repository.save(new Product("100% Arabica Beans", "1kg bag", 1_800, 40));
        repository.save(new Product("Milk_Frother", "Electric frother", 2_200, 7));
    }

    private static java.util.List<String> names(ProductPageResponse page) {
        return page.items().stream().map(ProductResponse::name).toList();
    }

    @Test
    void searchIsCaseInsensitiveAndMatchesPartOfTheName() {
        ProductPageResponse result = service.search("eSPRESso", 0, 24);

        assertThat(names(result)).containsExactly("Espresso Cups (set of 4)", "Espresso Machine");
        assertThat(result.totalItems()).isEqualTo(2);
    }

    @Test
    void searchWithNoMatchReturnsEmptyPage() {
        ProductPageResponse result = service.search("teapot", 0, 24);

        assertThat(result.items()).isEmpty();
        assertThat(result.totalItems()).isZero();
        assertThat(result.totalPages()).isZero();
    }

    @Test
    void blankQueryListsAllProductsSortedByName() {
        ProductPageResponse result = service.search("   ", 0, 24);

        assertThat(result.totalItems()).isEqualTo(5);
        assertThat(names(result).get(0)).isEqualTo("100% Arabica Beans");
        assertThat(result.query()).isEmpty();
    }

    @Test
    void likeWildcardsInQueryAreMatchedLiterally() {
        assertThat(names(service.search("%", 0, 24))).containsExactly("100% Arabica Beans");
        assertThat(names(service.search("_", 0, 24))).containsExactly("Milk_Frother");
    }

    @Test
    void resultsArePaginated() {
        ProductPageResponse first = service.search("", 0, 2);
        ProductPageResponse last = service.search("", 2, 2);

        assertThat(first.items()).hasSize(2);
        assertThat(first.totalPages()).isEqualTo(3);
        assertThat(last.items()).hasSize(1);
    }

    @Test
    void pageSizeAboveLimitIsRejected() {
        assertThatThrownBy(() -> service.search("", 0, ProductService.MAX_PAGE_SIZE + 1))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> service.search("", -1, 10))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void searchEndpointReturnsPageJson() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();

        mvc.perform(get("/api/products/search").param("q", "press"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(3))
                .andExpect(jsonPath("$.items[0].name").value("Espresso Cups (set of 4)"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(24));

        mvc.perform(get("/api/products/search").param("size", "100"))
                .andExpect(status().isBadRequest());
    }
}
