package ECom.ec_proj.payment;

/**
 * The calls the shop makes to the payment processor.
 * StripePaymentGateway is the real one; tests replace it with a mock.
 */
public interface PaymentGateway {

    /** Creates a payment for an order and returns what the browser needs to pay it. */
    CreatedPayment createPayment(long amountCents, Long orderId);

    /** Gives the full amount of a (succeeded) payment back to the customer. */
    void refund(String paymentIntentId);

    record CreatedPayment(String paymentIntentId, String clientSecret) {}
}
