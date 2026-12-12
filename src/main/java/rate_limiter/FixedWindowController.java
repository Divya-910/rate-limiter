package rate_limiter;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collections;

import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class FixedWindowController {

    private static final int MAX_REQUESTS_PER_MINUTE = 100;
    private static final long WINDOW_SECONDS = 60L;
    private static final String RATE_KEY_PREFIX = "rate:";

    private final StringRedisTemplate redisTemplate;
    private final DefaultRedisScript<Long> fixedWindowScript;

    public FixedWindowController(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.fixedWindowScript = new DefaultRedisScript<>();
        this.fixedWindowScript.setLocation(new ClassPathResource("scripts/fixed_window.lua"));
        this.fixedWindowScript.setResultType(Long.class);
    }

    @PostMapping("/api/rate-limit/check")
    public RateLimitResponse checkRateLimit(@RequestBody RateLimitRequest request) {
        validateClientId(request);

        String key = buildKey(request.clientId());

        Long count = redisTemplate.execute(
                fixedWindowScript,
                Collections.singletonList(key),
                String.valueOf(WINDOW_SECONDS)
        );

        boolean allowed = count <= MAX_REQUESTS_PER_MINUTE;
        long remaining = Math.max(MAX_REQUESTS_PER_MINUTE - count, 0L);

        return new RateLimitResponse(allowed, remaining);
    }

    @GetMapping("/api/rate-limit/status/{clientId}")
    public RateLimitResponse checkStatus(@PathVariable String clientId) {
        if (clientId == null || clientId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "clientId is required");
        }

        String key = buildKey(clientId);
        String value = redisTemplate.opsForValue().get(key);
        long count = (value == null) ? 0L : Long.parseLong(value);

        boolean allowed = count < MAX_REQUESTS_PER_MINUTE;
        long remaining = Math.max(MAX_REQUESTS_PER_MINUTE - count, 0L);

        return new RateLimitResponse(allowed, remaining);
    }

    private void validateClientId(RateLimitRequest request) {
        if (request == null || request.clientId() == null || request.clientId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "clientId is required");
        }
    }

    private String buildKey(String clientId) {
        String minuteBucket = String.valueOf(Instant.now().truncatedTo(ChronoUnit.MINUTES).toEpochMilli() / 60000L);
        return RATE_KEY_PREFIX + clientId + ":" + minuteBucket;
    }

}