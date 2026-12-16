package ECom.ec_proj.auth;

import ECom.ec_proj.cart.CartService;
import ECom.ec_proj.cart.dto.CartResponse;
import ECom.ec_proj.user.User;
import ECom.ec_proj.user.UserRepository;
import ECom.ec_proj.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import jakarta.servlet.http.Cookie;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** A4 (accounts) and the server-side access rules for them. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AuthTests {

    private static final String PASSWORD = "secret-pass-1";

    @Autowired private WebApplicationContext context;
    @Autowired private UserService userService;
    @Autowired private UserRepository userRepository;
    @Autowired private CartService cartService;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private static String registerJson(String username, String email, String password) {
        return """
                {"username":"%s","email":"%s","password":"%s"}""".formatted(username, email, password);
    }

    private MockHttpSession login(String username, String password) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"%s"}""".formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);
    }

    private User createUser(String username, boolean admin) {
        User user = userService.registerUser(username, username + "@example.com", PASSWORD);
        return admin ? userService.setAdminStatus(user.getId(), true) : user;
    }

    @Test
    void registerStoresBcryptHashNotThePassword() throws Exception {
        mvc.perform(post("/api/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("alice", "alice@example.com", PASSWORD)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.isAdmin").value(false))
                .andExpect(jsonPath("$.password").doesNotExist());

        String stored = userRepository.findByUsername("alice").orElseThrow().getPassword();
        assertThat(stored).isNotEqualTo(PASSWORD).startsWith("$2");
    }

    @Test
    void registerRejectsDuplicatesAndInvalidInput() throws Exception {
        createUser("bob", false);

        mvc.perform(post("/api/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("BOB", "other@example.com", PASSWORD)))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("carol", "not-an-email", "short")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void loginCreatesSessionAndLogoutEndsIt() throws Exception {
        createUser("dave", false);

        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());

        MockHttpSession session = login("dave", PASSWORD);
        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("dave"));

        mvc.perform(post("/api/auth/logout").with(csrf()).session(session))
                .andExpect(status().isNoContent());
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        createUser("erin", false);

        mvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"erin\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminEndpointsAreBlockedOnTheServerForCustomers() throws Exception {
        createUser("frank", false);
        createUser("boss", true);
        MockHttpSession customer = login("frank", PASSWORD);
        MockHttpSession admin = login("boss", PASSWORD);

        mvc.perform(get("/api/admin/orders")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/orders").session(customer)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/users").session(customer)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/products/1").with(csrf()).session(customer)).andExpect(status().isForbidden());
        mvc.perform(post("/api/categories").with(csrf()).session(customer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Hacked\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/admin/orders").session(admin)).andExpect(status().isOk());
        mvc.perform(get("/api/admin/users").session(admin)).andExpect(status().isOk());

        // the catalogue stays public
        mvc.perform(get("/api/products/search")).andExpect(status().isOk());
    }

    @Test
    void usersCannotOpenSomeoneElsesCart() throws Exception {
        User owner = createUser("grace", false);
        createUser("heidi", false);
        CartResponse ownersCart = cartService.getOrCreateUserCart(owner.getId());

        MockHttpSession other = login("heidi", PASSWORD);
        mvc.perform(get("/api/carts/" + ownersCart.id()).session(other)).andExpect(status().isNotFound());
        mvc.perform(get("/api/carts/" + ownersCart.id())).andExpect(status().isNotFound());

        MockHttpSession ownerSession = login("grace", PASSWORD);
        mvc.perform(get("/api/carts/" + ownersCart.id()).session(ownerSession)).andExpect(status().isOk());
    }

    @Test
    void loggedInUserCanSaveADeliveryAddress() throws Exception {
        createUser("ivan", false);
        MockHttpSession session = login("ivan", PASSWORD);

        mvc.perform(post("/api/addresses").with(csrf()).session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"country":"Romania","city":"Cluj-Napoca","postalCode":"400000",
                                 "street":"Strada Memorandumului","houseNumber":"28","apartment":""}"""))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/addresses").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].city").value("Cluj-Napoca"));

        mvc.perform(get("/api/addresses")).andExpect(status().isUnauthorized());
    }

    @Test
    void requestsThatChangeDataNeedTheCsrfToken() throws Exception {
        createUser("judy", false);
        String body = "{\"username\":\"judy\",\"password\":\"%s\"}".formatted(PASSWORD);

        // A10: without the token (e.g. a form on another site) the request is refused
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());

        // what the frontend does: read the XSRF-TOKEN cookie and send it back in a header
        Cookie token = mvc.perform(get("/api/auth/csrf"))
                .andExpect(cookie().exists("XSRF-TOKEN"))
                .andReturn().getResponse().getCookie("XSRF-TOKEN");
        mvc.perform(post("/api/auth/login").cookie(token).header("X-XSRF-TOKEN", token.getValue())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
    }
}
