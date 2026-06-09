package ua.tqs.tocanet.sportequipmentrenting.service;

import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StripePaymentIntentClientTest {

    // -------------------------------------------------
    // isEnabled()
    // -------------------------------------------------

    @Test
    void isEnabled_falseByDefault() {
        StripePaymentIntentClient client = new StripePaymentIntentClient();

        boolean enabled = client.isEnabled();

        assertFalse(enabled);
    }

    @Test
    void isEnabled_trueWhenFlagSet() {
        StripePaymentIntentClient client = new StripePaymentIntentClient();

        ReflectionTestUtils.setField(client, "enabled", true);

        assertTrue(client.isEnabled());
    }

    // -------------------------------------------------
    // retrieve() — guard clauses
    // -------------------------------------------------

    @Test
    void retrieve_returnsNull_whenDisabled() throws StripeException {
        StripePaymentIntentClient client = new StripePaymentIntentClient();
        ReflectionTestUtils.setField(client, "enabled", false);

        StripePaymentIntentClient.StripeIntentInfo info =
                client.retrieve("pi_test");

        assertNull(info);
    }

    @Test
    void retrieve_returnsNull_whenPaymentIntentIdNull() throws StripeException {
        StripePaymentIntentClient client = new StripePaymentIntentClient();
        ReflectionTestUtils.setField(client, "enabled", true);

        StripePaymentIntentClient.StripeIntentInfo info =
                client.retrieve(null);

        assertNull(info);
    }

    @Test
    void retrieve_returnsNull_whenPaymentIntentIdBlank() throws StripeException {
        StripePaymentIntentClient client = new StripePaymentIntentClient();
        ReflectionTestUtils.setField(client, "enabled", true);

        StripePaymentIntentClient.StripeIntentInfo info =
                client.retrieve("   ");

        assertNull(info);
    }

    // -------------------------------------------------
    // retrieve() — amountReceived branch
    // -------------------------------------------------

    @Test
    void retrieve_usesAmountReceived_whenPresent() throws StripeException {
        StripePaymentIntentClient client = new StripePaymentIntentClient();
        ReflectionTestUtils.setField(client, "enabled", true);

        PaymentIntent intent = mock(PaymentIntent.class);
        when(intent.getId()).thenReturn("pi_1");
        when(intent.getStatus()).thenReturn("succeeded");
        when(intent.getAmountReceived()).thenReturn(500L);
        when(intent.getAmount()).thenReturn(1000L); // ignored
        when(intent.getCurrency()).thenReturn("eur");
        when(intent.getCreated()).thenReturn(Instant.now().getEpochSecond());

        try (MockedStatic<PaymentIntent> mocked =
                     mockStatic(PaymentIntent.class)) {

            mocked.when(() -> PaymentIntent.retrieve("pi_1"))
                    .thenReturn(intent);

            StripePaymentIntentClient.StripeIntentInfo info =
                    client.retrieve("pi_1");

            assertNotNull(info);
            assertEquals(500L, info.amountCents());
            assertEquals("succeeded", info.status());
            assertEquals("eur", info.currency());
            assertNotNull(info.createdAt());
        }
    }

    // -------------------------------------------------
    // retrieve() — fallback to amount
    // -------------------------------------------------

    @Test
    void retrieve_usesAmount_whenAmountReceivedNull() throws StripeException {
        StripePaymentIntentClient client = new StripePaymentIntentClient();
        ReflectionTestUtils.setField(client, "enabled", true);

        PaymentIntent intent = mock(PaymentIntent.class);
        when(intent.getId()).thenReturn("pi_2");
        when(intent.getStatus()).thenReturn("succeeded");
        when(intent.getAmountReceived()).thenReturn(null);
        when(intent.getAmount()).thenReturn(800L);
        when(intent.getCurrency()).thenReturn("eur");
        when(intent.getCreated()).thenReturn(null);

        try (MockedStatic<PaymentIntent> mocked =
                     mockStatic(PaymentIntent.class)) {

            mocked.when(() -> PaymentIntent.retrieve("pi_2"))
                    .thenReturn(intent);

            StripePaymentIntentClient.StripeIntentInfo info =
                    client.retrieve("pi_2");

            assertNotNull(info);
            assertEquals(800L, info.amountCents());
            assertNull(info.createdAt());
        }
    }

    // -------------------------------------------------
    // retrieve() — StripeException propagation
    // -------------------------------------------------

    @Test
    void retrieve_propagatesStripeException() throws StripeException {
        StripePaymentIntentClient client = new StripePaymentIntentClient();
        ReflectionTestUtils.setField(client, "enabled", true);

        try (MockedStatic<PaymentIntent> mocked =
                     mockStatic(PaymentIntent.class)) {

            mocked.when(() -> PaymentIntent.retrieve("pi_fail"))
                    .thenThrow(new StripeException("fail", null, null, 0, null) {});

            assertThrows(
                    StripeException.class,
                    () -> client.retrieve("pi_fail")
            );
        }
    }
}
