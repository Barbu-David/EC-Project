package ECom.ec_proj.payment;

import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.model.Refund;
import com.stripe.param.PaymentIntentCreateParams;
import com.stripe.param.RefundCreateParams;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class StripePaymentGateway implements PaymentGateway {

    @Override
    public CreatedPayment createPayment(long amountCents, Long orderId) {
        PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                .setAmount(amountCents)
                .setCurrency("usd")
                .putMetadata("orderId", orderId.toString())
                .setAutomaticPaymentMethods(
                        PaymentIntentCreateParams.AutomaticPaymentMethods.builder()
                                .setEnabled(true)
                                .build()
                )
                .build();
        try {
            PaymentIntent intent = PaymentIntent.create(params);
            return new CreatedPayment(intent.getId(), intent.getClientSecret());
        } catch (StripeException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Payment initialization failed: " + e.getMessage());
        }
    }

    @Override
    public void refund(String paymentIntentId) {
        try {
            Refund.create(RefundCreateParams.builder().setPaymentIntent(paymentIntentId).build());
        } catch (StripeException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Refund failed: " + e.getMessage());
        }
    }
}
