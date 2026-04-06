package com.example.payment.service;

import com.example.payment.cache.PaymentCacheService;
import com.example.payment.controller.dto.CreatePaymentItemRequest;
import com.example.payment.entity.OutboxEvent;
import com.example.payment.entity.PaymentItem;
import com.example.payment.event.PaymentItemCreatedEvent;
import com.example.payment.exception.PaymentItemNotFoundException;
import com.example.payment.metrics.PaymentMetrics;
import com.example.payment.repository.OutboxEventRepository;
import com.example.payment.repository.PaymentItemRepository;
import com.example.payment.search.PaymentDocument;
import com.example.payment.search.PaymentSearchService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentItemService {

    private final PaymentItemRepository repository;
    private final OutboxEventRepository outboxEventRepository;
    private final PaymentCacheService cacheService;
    private final PaymentSearchService searchService;
    private final PaymentMetrics metrics;
    private final ObjectMapper objectMapper;
    private final RestTemplate restPayment;

    @Transactional
    public PaymentItem create(CreatePaymentItemRequest request) throws JsonProcessingException {
        return metrics.getItemCreationTimer().record(() -> {
            try {
                PaymentItem item = PaymentItem.builder()
                        .name(request.getName())
                        .description(request.getDescription())
                        .amount(request.getAmount())
                        .currency(request.getCurrency())
                        .status("ACTIVE")
                        .build();
                item = repository.save(item);

                PaymentItemCreatedEvent event = PaymentItemCreatedEvent.builder()
                        .eventId(UUID.randomUUID())
                        .itemId(item.getId())
                        .correlationId(UUID.randomUUID().toString())
                        .causationId(UUID.randomUUID().toString())
                        .eventType("PAYMENT_ITEM_CREATED")
                        .version(1)
                        .occurredAt(Instant.now())
                        .source("payment-service")
                        .name(item.getName())
                        .amount(item.getAmount())
                        .currency(item.getCurrency())
                        .status(item.getStatus())
                        .build();

                OutboxEvent outbox = OutboxEvent.builder()
                        .aggregateId(item.getId().toString())
                        .aggregateType("PaymentItem")
                        .eventType("PAYMENT_ITEM_CREATED")
                        .payload(objectMapper.writeValueAsString(event))
                        .topic("payment-events")
                        .published(false)
                        .retryCount(0)
                        .createdAt(Instant.now())
                        .build();
                outboxEventRepository.save(outbox);

                cacheService.put(item);
                searchService.index(PaymentDocument.builder()
                        .id(item.getId().toString())
                        .name(item.getName())
                        .description(item.getDescription())
                        .amount(item.getAmount())
                        .currency(item.getCurrency())
                        .status(item.getStatus())
                        .createdAt(item.getCreatedAt())
                        .build());

                metrics.incrementItemCreated();
                return item;
            } catch (JsonProcessingException e) {
                throw new RuntimeException(e);
            }
        });
    }

    @Transactional(readOnly = true)
    public PaymentItem findById(UUID id) {
        return cacheService.get(id).orElseGet(() ->
                repository.findById(id).orElseThrow(() -> new PaymentItemNotFoundException(id))
        );
    }

    @Transactional(readOnly = true)
    public Page<PaymentItem> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional
    public void delete(UUID id) {
        PaymentItem item = repository.findById(id)
                .orElseThrow(() -> new PaymentItemNotFoundException(id));
        repository.delete(item);
        cacheService.evict(id);
        metrics.incrementItemDeleted();
    }

    @CircuitBreaker(name = "externalService", fallbackMethod = "externalCallFallback")
    @Retry(name = "externalService")
    public String callExternalService(String url) {
        return restPayment.getForObject(url, String.class);
    }

    public String externalCallFallback(String url, Exception ex) {
        log.warn("External call failed for url={}, using fallback", url, ex);
        return "fallback-response";
    }
}
