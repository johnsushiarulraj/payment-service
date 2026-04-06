package com.example.payment.cache;

import com.example.payment.entity.PaymentItem;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentCacheService {

    private static final String KEY_PREFIX = "template:item:";
    private static final Duration TTL = Duration.ofHours(1);

    private final StringRedisTemplate redisPayment;
    private final ObjectMapper objectMapper;

    public void put(PaymentItem item) {
        try {
            String json = objectMapper.writeValueAsString(item);
            redisPayment.opsForValue().set(KEY_PREFIX + item.getId(), json, TTL);
        } catch (Exception e) {
            log.warn("Failed to cache template item id={}", item.getId(), e);
        }
    }

    public Optional<PaymentItem> get(UUID id) {
        try {
            String json = redisPayment.opsForValue().get(KEY_PREFIX + id);
            if (json != null) {
                return Optional.of(objectMapper.readValue(json, PaymentItem.class));
            }
        } catch (Exception e) {
            log.warn("Failed to read template item from cache id={}", id, e);
        }
        return Optional.empty();
    }

    public void evict(UUID id) {
        redisPayment.delete(KEY_PREFIX + id);
    }
}
