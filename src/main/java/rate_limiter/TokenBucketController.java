package rate_limiter;

import java.time.Instant;
import java.util.Collections;
import java.util.List;

import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class TokenBucketController {

    private static final int BUCKET_CAPACITY = 100;
    private static final double REFILL_RATE_PER_SECOND = 100.0 / 60.0; // 100 tokens/min
    private static final String BUCKET_KEY_PREFIX = "bucket:";

    private final StringRedisTemplate redisTemplate;
    private final DefaultRedisScript<List> tokenBucketScript;

    public TokenBucketController(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.tokenBucketScript = new DefaultRedisScript<>();
        this.tokenBucketScript.setLocation(new ClassPathResource("scripts/token_bucket.lua"));
        this.tokenBucketScript.setResultType(List.class);
    }

    @PostMapping("/api/rate-limit/token-bucket/check")
    public RateLimitResponse checkTokenBucket(@RequestBody RateLimitRequest request) {
        validateClientId(request);

        String key = BUCKET_KEY_PREFIX + request.clientId();
        long now = Instant.now().toEpochMilli();

        @SuppressWarnings("unchecked")
        List<Object> result = redisTemplate.execute(
                tokenBucketScript,
                Collections.singletonList(key),
                String.valueOf(BUCKET_CAPACITY),
                String.valueOf(REFILL_RATE_PER_SECOND),
                String.valueOf(now)
        );

        long allowedFlag = Long.parseLong(result.get(0).toString());
        double tokensRemaining = Double.parseDouble(result.get(1).toString());

        boolean allowed = allowedFlag == 1L;
        long remaining = (long) Math.floor(tokensRemaining);

        return new RateLimitResponse(allowed, remaining);
    }

    private void validateClientId(RateLimitRequest request) {
        if (request == null || request.clientId() == null || request.clientId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "clientId is required");
        }
    }

}