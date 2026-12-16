package ECom.ec_proj.seed;

import ECom.ec_proj.address.Address;
import ECom.ec_proj.address.AddressDetails;
import ECom.ec_proj.address.AddressRepository;
import ECom.ec_proj.category.Category;
import ECom.ec_proj.category.CategoryRepository;
import ECom.ec_proj.code.DiscountCode;
import ECom.ec_proj.code.DiscountCodeRepository;
import ECom.ec_proj.code.DiscountType;
import ECom.ec_proj.order.*;
import ECom.ec_proj.product.Product;
import ECom.ec_proj.product.ProductRepository;
import ECom.ec_proj.review.Review;
import ECom.ec_proj.review.ReviewRepository;
import ECom.ec_proj.user.User;
import ECom.ec_proj.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Fills an empty database with demo data: 4 categories, 32 products (from seed/products.txt),
 * the test accounts listed in the README, two discount codes and some past orders and reviews
 * so the sales dashboard has something to show. Does nothing if products already exist.
 */
@Component
@Profile("!test")
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final CategoryRepository categories;
    private final ProductRepository products;
    private final UserRepository users;
    private final AddressRepository addresses;
    private final DiscountCodeRepository discountCodes;
    private final OrderRepository orders;
    private final ReviewRepository reviews;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(CategoryRepository categories, ProductRepository products, UserRepository users,
                      AddressRepository addresses, DiscountCodeRepository discountCodes,
                      OrderRepository orders, ReviewRepository reviews, PasswordEncoder passwordEncoder) {
        this.categories = categories;
        this.products = products;
        this.users = users;
        this.addresses = addresses;
        this.discountCodes = discountCodes;
        this.orders = orders;
        this.reviews = reviews;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        if (products.count() > 0) {
            return;
        }
        List<Product> catalogue = seedProducts();
        User admin = seedUser("admin", "admin@chesscorner.test", "Admin123!", true);
        User customer = seedUser("customer", "customer@chesscorner.test", "Customer123!", false);
        if (admin == null || customer == null) {
            log.info("Seeded products only: the demo accounts already exist");
            return;
        }
        AddressDetails home = new AddressDetails("Romania", "Cluj-Napoca", "400000", "Strada Memorandumului", "28", "4");
        addresses.save(new Address(customer, home));

        discountCodes.save(new DiscountCode("WELCOME10", DiscountType.PERCENTAGE, 10, LocalDate.now().plusYears(1), null));
        discountCodes.save(new DiscountCode("SAVE5", DiscountType.FIXED_AMOUNT, 500, LocalDate.now().plusMonths(6), 100));

        seedPastOrders(customer, home, catalogue);
        log.info("Seeded {} products, demo accounts, discount codes and past orders", catalogue.size());
    }

    /** Reads seed/products.txt: category | name | price in cents | stock | description */
    private List<Product> seedProducts() throws IOException {
        String text = new ClassPathResource("seed/products.txt").getContentAsString(StandardCharsets.UTF_8);
        Map<String, Category> categoryByName = new LinkedHashMap<>();
        List<Product> saved = new ArrayList<>();
        LocalDateTime addedAt = LocalDateTime.now().minusDays(60);

        for (String line : text.lines().toList()) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] f = line.split("\\|");
            Category category = categoryByName.computeIfAbsent(f[0], name -> categories.save(new Category(name)));
            Product product = new Product(f[1], f[4], Long.parseLong(f[2]), Integer.parseInt(f[3]));
            product.setCategory(category);
            product.setImages(List.of("/images/seed/" + slug(f[1]) + ".jpg"));
            product.setCreatedAt(addedAt);
            addedAt = addedAt.plusDays(1).plusHours(3); // varied "date added" for sorting by newest
            saved.add(products.save(product));
        }
        return saved;
    }

    /** "Walnut Collector's Set" -> "walnut-collector-s-set" (same rule as tools/generate_seed_images.py) */
    static String slug(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }

    private User seedUser(String username, String email, String password, boolean admin) {
        if (users.findByUsername(username).isPresent()) {
            return null;
        }
        User user = new User(username, email, passwordEncoder.encode(password));
        user.setAdmin(admin);
        return users.save(user);
    }

    /** Paid orders spread over the last 4 weeks, plus a few reviews by the buyer. */
    private void seedPastOrders(User customer, AddressDetails address, List<Product> catalogue) {
        Random random = new Random(42); // same demo data on every fresh start
        for (int i = 0; i < 18; i++) {
            List<Product> picked = new ArrayList<>();
            int lines = 1 + random.nextInt(3);
            while (picked.size() < lines) {
                Product p = catalogue.get(random.nextInt(catalogue.size()));
                if (!picked.contains(p)) picked.add(p);
            }
            long subtotal = 0;
            List<OrderItem> items = new ArrayList<>();
            for (Product p : picked) {
                int quantity = 1 + random.nextInt(2);
                items.add(new OrderItem(p, quantity, p.getPriceCents()));
                subtotal += p.getPriceCents() * quantity;
            }
            DeliveryMethod delivery = random.nextBoolean() ? DeliveryMethod.STANDARD : DeliveryMethod.EXPRESS;
            Order order = new Order(customer, address.copy(), delivery, null, OrderTotals.of(subtotal, null, delivery));
            items.forEach(order::addItem);
            // older orders were delivered, the most recent ones are still on their way
            order.setStatus(i < 12 ? OrderStatus.DELIVERED : i < 15 ? OrderStatus.SHIPPED : OrderStatus.PAID);
            order.setPlacedAt(LocalDateTime.now().minusDays(27 - i).withHour(9 + random.nextInt(10)));
            orders.save(order);
        }

        // reviews by the customer on the first products they bought
        List<Product> bought = orders.findByUserIdOrderByPlacedAtDesc(customer.getId()).stream()
                .flatMap(o -> o.getItems().stream())
                .map(OrderItem::getProduct)
                .distinct()
                .toList();
        reviews.save(new Review(bought.get(0), customer, 5, "Beautiful quality, exactly as described."));
        reviews.save(new Review(bought.get(1), customer, 4, "Good value for money. Arrived quickly."));
        reviews.save(new Review(bought.get(2), customer, 5, "My students love it."));
    }
}
