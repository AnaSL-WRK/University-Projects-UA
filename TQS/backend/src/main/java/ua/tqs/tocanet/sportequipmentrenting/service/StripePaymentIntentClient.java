package ua.tqs.tocanet.sportequipmentrenting.service;

import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Thin wrapper around Stripe's PaymentIntent retrieve API so the admin dashboard
 * can use Stripe as the source of truth for money stats whenever possible.
 */
@Service
public class StripePaymentIntentClient {

    @Value("${stripe.secret-key:}")
    private String stripeSecretKey;

    private volatile boolean enabled = false;

    @PostConstruct
    public void init() {
        if (stripeSecretKey != null && !stripeSecretKey.isBlank()) {
            com.stripe.Stripe.apiKey = stripeSecretKey;
            enabled = true;
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public StripeIntentInfo retrieve(String paymentIntentId) throws StripeException {
        if (!enabled || paymentIntentId == null || paymentIntentId.isBlank()) {
            return null;
        }

        PaymentIntent intent = PaymentIntent.retrieve(paymentIntentId);

        String status = intent.getStatus();
        long amount = 0L;
        Long ar = intent.getAmountReceived();
        if (ar != null && ar > 0) {
            amount = ar;
        } else if (intent.getAmount() != null) {
            amount = intent.getAmount();
        }

        LocalDateTime createdAt = null;
        Long created = intent.getCreated();
        if (created != null) {
            createdAt = Instant.ofEpochSecond(created)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDateTime();
        }

        return new StripeIntentInfo(
                intent.getId(),
                status,
                amount,
                intent.getCurrency(),
                createdAt
        );
    }

    public record StripeIntentInfo(
            String id,
            String status,
            long amountCents,
            String currency,
            LocalDateTime createdAt
    ) {}
}
