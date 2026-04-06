package com.example.payment.exception;

import java.util.UUID;

public class PaymentItemNotFoundException extends RuntimeException {
    public PaymentItemNotFoundException(UUID id) {
        super("Payment item not found: " + id);
    }
}
