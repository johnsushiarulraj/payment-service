package com.example.payment.entity;

public enum SagaState {
    INITIATED,
    PROCESSING,
    COMPLETED,
    COMPENSATING,
    FAILED
}
