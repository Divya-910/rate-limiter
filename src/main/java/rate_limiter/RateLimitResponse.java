package rate_limiter;

public record RateLimitResponse(boolean allowed, long remaining) {
}