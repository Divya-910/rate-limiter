package rate_limiter;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class RedisTestController {

    private static final int MAX_REQUESTS_PER_MINUTE = 100;
    private static final String RATE_KEY_PREFIX = "rate:";

    private final StringRedisTemplate redisTemplate;

    public RedisTestController(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @GetMapping("/redis-test")
    public String testRedis() {
        redisTemplate.opsForValue().set("message", "Hello Redis!");
        return redisTemplate.opsForValue().get("message");
    }

    @PostMapping("/api/rate-limit/check")
    public RateLimitResponse checkRateLimit(@RequestBody RateLimitRequest request) {
        if (request == null || request.clientId() == null || request.clientId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "clientId is required");
        }

        String minuteBucket = Instant.now().truncatedTo(ChronoUnit.MINUTES).toEpochMilli() / 60000L + "";
        String key = RATE_KEY_PREFIX + request.clientId() + ":" + minuteBucket;

        long count = redisTemplate.execute(new RedisCallback<Long>() {
            @Override
            public Long doInRedis(RedisConnection connection) throws DataAccessException {
                byte[] rawKey = key.getBytes(StandardCharsets.UTF_8);
                long currentCount = connection.incr(rawKey);
                if (currentCount == 1L) {
                    connection.expire(rawKey, 60L);
                }
                return currentCount;
            }
        });

        boolean allowed = count <= MAX_REQUESTS_PER_MINUTE;
        long remaining = Math.max(MAX_REQUESTS_PER_MINUTE - count, 0L);

        return new RateLimitResponse(allowed, remaining);
    }

    public record RateLimitRequest(String clientId) {
    }

    public record RateLimitResponse(boolean allowed, long remaining) {
    }
}
