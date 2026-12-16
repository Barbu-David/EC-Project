package ECom.ec_proj.payment;

import com.stripe.Stripe;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class StripeConfig {

    @Value("${stripe.secret-key}")
    private String secretKey;

    @PostConstruct
    public void init() {
        // this project only ever uses Stripe test mode
        if (secretKey.startsWith("sk_live") || secretKey.startsWith("rk_live")) {
            throw new IllegalStateException("A live Stripe key was configured. Use a test key (sk_test_...).");
        }
        Stripe.apiKey = secretKey;
    }
}
