package rate_limiter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;

class RedisTestControllerTest {

    @Test
    void shouldAllowRequestWhenCountIsBelowLimit() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        when(redisTemplate.execute(any(RedisCallback.class))).thenReturn(58L);

        RedisTestController controller = new RedisTestController(redisTemplate);

        RedisTestController.RateLimitResponse response = controller.checkRateLimit(new RedisTestController.RateLimitRequest("abc123"));

        assertThat(response.allowed()).isTrue();
        assertThat(response.remaining()).isEqualTo(42L);
    }

    @Test
    void shouldRejectRequestWhenCountExceedsLimit() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        when(redisTemplate.execute(any(RedisCallback.class))).thenReturn(101L);

        RedisTestController controller = new RedisTestController(redisTemplate);

        RedisTestController.RateLimitResponse response = controller.checkRateLimit(new RedisTestController.RateLimitRequest("abc123"));

        assertThat(response.allowed()).isFalse();
        assertThat(response.remaining()).isZero();
    }
}
