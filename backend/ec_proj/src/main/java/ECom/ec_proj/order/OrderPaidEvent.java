package ECom.ec_proj.order;

import ECom.ec_proj.email.ConfirmationEmail;

/**
 * Published when Stripe confirms an order's payment. It carries the finished email,
 * so the listener does not need to read the database after the transaction ends.
 */
public record OrderPaidEvent(Long orderId, ConfirmationEmail email) {}
