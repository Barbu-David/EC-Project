# Chess Corner

An online shop for chess equipment: chess sets, books, clocks and accessories, for beginners, club players,
collectors and schools.

**Stack:** Spring Boot 4 (Java 17) + SQLite, React 19 (Vite), Stripe in test mode, Docker Compose.

## Run it

You need Docker and a free Stripe account. Use **test keys only**: the backend refuses to start with a live key.

```bash
# 1. create your .env, then put your Stripe test keys in it (https://dashboard.stripe.com/test/apikeys)
cp .env.example .env

# 2. print the webhook signing secret and copy it into STRIPE_WEBHOOK_SECRET in .env
docker compose run --rm --no-deps stripe-cli listen --api-key sk_test_YOUR_KEY --print-secret

# 3. build and start the shop, the API and the Stripe webhook forwarder
docker compose up --build
```

Then open **http://localhost:3000**.

On the first start the database (`data/shop.db`) is created and filled with demo data: 4 categories, 32 products,
the accounts below, 2 discount codes and some past orders, so the sales dashboard has something to show.
To start again from scratch, stop the containers and delete `data/shop.db`.

### Test accounts and test data

| What | Value |
| --- | --- |
| Administrator | `admin` / `Admin123!` |
| Customer (has past orders, can write reviews) | `customer` / `Customer123!` |
| Discount codes | `WELCOME10` (10% off), `SAVE5` ($5 off, max 100 uses) |
| Card that pays | `4242 4242 4242 4242`, any future date, any CVC |
| Card that is declined | `4000 0000 0000 0002` |

### Order confirmation emails (optional, B6)

Create a free [Mailtrap](https://mailtrap.io) sandbox inbox, then uncomment the `SPRING_MAIL_*` lines in `.env`
and fill in its SMTP credentials. Without them, the shop works normally and simply sends no email.

## Tests

```bash
docker compose run --rm tests
```

This runs the 52 backend tests (JUnit, Spring Boot test, in-memory SQLite, Stripe mocked). With Java 17
installed you can also run `./gradlew test` in `backend/ec_proj`.

| Test class | Covers |
| --- | --- |
| `CartTests` | cart contents, server-side totals, stock limit, guest cart kept after login (A3) |
| `CheckoutTests` | delivery costs, discount codes, amount charged, order history (A5, B5, A8) |
| `StripeWebhookTests` | only a correctly signed Stripe event marks an order paid (A6) |
| `StockTests` | stock taken on payment, restored on cancel, last unit never sold twice (A7) |
| `AuthTests` | bcrypt, sessions, CSRF, admin-only endpoints (A4, A10) |
| `ProductSearchTests`, `FilteredSearchTests` | pagination, search, filters, sorting (A1, A2, B1) |
| `ReviewTests`, `SalesStatsTests`, `OrderEmailTests` | bonuses B3, B4, B6 |

## Requirements

| | Where |
| --- | --- |
| A1 Catalogue | 24 products per page, a page per category (`/?category=2`), a product page (`/products/7`) |
| A2 Search | search box in the header; clear message when nothing is found |
| A3 Cart | totals calculated on the server; quantities limited by stock; the cart is saved in the account and kept after logout |
| A4 Accounts | registration and login, bcrypt passwords, session cookie (HttpOnly), saved addresses |
| A5 Checkout | address → delivery (standard $15 / express $30) → summary with discount code → payment → order page with the order number |
| A6 Payment | Stripe test mode; an order becomes Paid only through the signed webhook, a failed payment leaves it unpaid |
| A7 Stock | taken out of stock when the payment is confirmed (atomic `UPDATE ... WHERE stock >= n`), put back when a paid order is cancelled; unpaid orders hold their products for 15 minutes |
| A8 Order history | "My orders": date, products, total and status of each order |
| A9 Administration | admin role; products (with image upload), categories, users; orders filtered by status; New → Paid → Shipped → Delivered, or Cancelled |
| A10 Security | validation on the server, CSRF token, JPA (no SQL strings built from input), access rules enforced on the server |
| A11 Responsive | usable from 360 px wide |
| A12 Tests | 52 automated tests, one command |

### Implemented bonuses

- **B1 Filtered search:** category, price range, in stock, sorting; everything is kept in the URL.
- **B3 Reviews and ratings:** only customers who paid for a product can review it; average rating in the catalogue; admins can hide reviews.
- **B4 Sales dashboard:** daily sales chart, top 5 products and average order value for a chosen interval.
- **B5 Discount codes:** percentage or fixed amount, expiry date, maximum number of uses, checked on the server.
- **B6 Transactional email:** order confirmation email (Mailtrap) after the payment is confirmed.

## Project layout

```
backend/ec_proj/      Spring Boot API (one package per feature: product, cart, order, payment, review, ...)
  src/main/resources/seed/products.txt      the demo catalogue
  src/main/resources/static/images/seed/    product images
frontend/             React app, served by nginx, which also forwards /api and /images to the backend
tools/generate_seed_images.py               draws the product images
compose.yaml          backend, frontend, Stripe CLI and the test runner
```

The product images are simple drawings generated by `tools/generate_seed_images.py`, not photos from other shops.
Product names and descriptions were written for this project.

### Development without Docker

Backend: `./gradlew bootRun` in `backend/ec_proj` (port 8080, needs Java 17 and the variables from `.env` set in your environment).
Frontend: `npm install` then `npm run dev` in `frontend` (port 5173, forwards `/api` and `/images` to port 8080),
with `VITE_STRIPE_PUBLISHABLE_KEY` set to your publishable test key.

## AI tools used

- **Claude Code** (Anthropic): used to assess the project against the specification and to implement and test
  large parts of the code, including search and filters, stock handling, checkout, reviews, the sales
  dashboard, discount codes, emails, security settings, the seed data, the tests and this README.
