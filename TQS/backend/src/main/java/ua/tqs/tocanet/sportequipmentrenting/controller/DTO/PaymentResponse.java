package ua.tqs.tocanet.sportequipmentrenting.controller.DTO;

public class PaymentResponse {
    private String clientSecret;

    public PaymentResponse(String clientSecret) {
        this.clientSecret = clientSecret;
    }
    public String getClientSecret() { return clientSecret; }
}