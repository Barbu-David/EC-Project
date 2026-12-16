package ECom.ec_proj.email;

import ECom.ec_proj.order.OrderPaidEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * B6: sends the order confirmation email after the payment is saved. @TransactionalEventListener
 * runs only after the transaction commits, so no email goes out for a payment that was rolled back.
 * The SMTP server (Mailtrap) comes from the SPRING_MAIL_* settings; without them nothing is sent.
 * A failed email is logged and never undoes the order.
 */
@Component
public class OrderEmailSender {

    private static final Logger log = LoggerFactory.getLogger(OrderEmailSender.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String from;

    public OrderEmailSender(ObjectProvider<JavaMailSender> mailSender, @Value("${app.mail.from}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    @TransactionalEventListener
    public void onOrderPaid(OrderPaidEvent event) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.info("No mail server configured; not sending the email for order {}", event.orderId());
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(event.email().to());
        message.setSubject(event.email().subject());
        message.setText(event.email().text());
        try {
            sender.send(message);
            log.info("Sent the confirmation email for order {}", event.orderId());
        } catch (MailException e) {
            log.error("Could not send the confirmation email for order {}", event.orderId(), e);
        }
    }
}
