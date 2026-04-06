package com.example.payment.service;

import com.example.payment.entity.SagaState;
import com.example.payment.entity.SagaStateTransition;
import com.example.payment.entity.PaymentSaga;
import com.example.payment.repository.SagaStateTransitionRepository;
import com.example.payment.repository.PaymentSagaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class SagaService {

    private final PaymentSagaRepository sagaRepository;
    private final SagaStateTransitionRepository transitionRepository;

    @Transactional
    public PaymentSaga startSaga(String correlationId, String payload) {
        PaymentSaga saga = PaymentSaga.builder()
                .correlationId(correlationId)
                .state(SagaState.INITIATED)
                .payload(payload)
                .build();
        saga = sagaRepository.save(saga);
        log.info("Saga started id={} correlationId={}", saga.getId(), correlationId);
        return saga;
    }

    @Transactional
    public PaymentSaga transition(UUID sagaId, SagaState newState, String reason) {
        PaymentSaga saga = sagaRepository.findById(sagaId)
                .orElseThrow(() -> new RuntimeException("Saga not found: " + sagaId));
        SagaStateTransition transition = saga.transitionTo(newState, reason);
        transition.setSagaId(sagaId.toString());
        transitionRepository.save(transition);
        saga = sagaRepository.save(saga);
        log.info("Saga transitioned id={} -> {}", sagaId, newState);
        return saga;
    }

    @Transactional(readOnly = true)
    public PaymentSaga findById(UUID sagaId) {
        return sagaRepository.findById(sagaId)
                .orElseThrow(() -> new RuntimeException("Saga not found: " + sagaId));
    }
}
