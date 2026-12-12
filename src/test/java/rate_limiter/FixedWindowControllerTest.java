package rate_limiter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

class FixedWindowControllerTest {

    @Test
    void shouldAllowRequestWhenCountIsBelowLimit() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        when(redisTemplate.execute(any(RedisScript.class), anyList(), any()))
                .thenReturn(58L);

        FixedWindowController controller = new FixedWindowController(redisTemplate);

        RateLimitResponse response = controller.checkRateLimit(new RateLimitRequest("abc123"));

        assertThat(response.allowed()).isTrue();
        assertThat(response.remaining()).isEqualTo(42L);
    }

    @Test
    void shouldRejectRequestWhenCountExceedsLimit() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        when(redisTemplate.execute(any(RedisScript.class), anyList(), any()))
                .thenReturn(101L);

        FixedWindowController controller = new FixedWindowController(redisTemplate);

        RateLimitResponse response = controller.checkRateLimit(new RateLimitRequest("abc123"));

        assertThat(response.allowed()).isFalse();
        assertThat(response.remaining()).isZero();
    }
}