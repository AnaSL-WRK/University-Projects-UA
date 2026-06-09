package ua.tqs.tocanet.sportequipmentrenting.controller;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ua.tqs.tocanet.sportequipmentrenting.auth.JwtUtil;
import ua.tqs.tocanet.sportequipmentrenting.model.Payment;
import ua.tqs.tocanet.sportequipmentrenting.service.PaymentService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Controller tests for refund deposit.
 * Goal: SonarQube coverage + HTTP contract.
 */
@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PaymentService paymentService;

    @MockBean
    private JwtUtil jwtUtil;

    @Test
    void refundDeposit_ok() throws Exception {

        when(jwtUtil.getUserIdFromToken(anyString()))
                .thenReturn(10L);

        when(paymentService.refundDeposit(eq(1L), eq(10L)))
                .thenReturn(new Payment());

        mockMvc.perform(
                post("/payments/refund/1")
                        .header("Authorization", "Bearer test-token")
        ).andExpect(status().isOk());
    }

    @Test
    void refundDeposit_missingAuthHeader_returns400() throws Exception {

        mockMvc.perform(
                post("/payments/refund/1")
        ).andExpect(status().isBadRequest());
    }
}
