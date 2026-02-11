import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public class DistributedRateLimiter {

    static class TokenBucket {
        final long maxTokens;
        final long refillRatePerSecond;
        AtomicLong tokens;
        volatile long lastRefillTime;

        TokenBucket(long maxTokens, long refillRatePerSecond) {
            this.maxTokens = maxTokens;
            this.refillRatePerSecond = refillRatePerSecond;
            this.tokens = new AtomicLong(maxTokens);
            this.lastRefillTime = System.currentTimeMillis();
        }

        synchronized boolean allowRequest() {
            refill();

            if (tokens.get() > 0) {
                tokens.decrementAndGet();
                return true;
            }
            return false;
        }

        private void refill() {
            long now = System.currentTimeMillis();
            long seconds = (now - lastRefillTime) / 1000;

            if (seconds > 0) {
                long refillAmount = seconds * refillRatePerSecond;
                long newTokens = Math.min(maxTokens, tokens.get() + refillAmount);
                tokens.set(newTokens);
                lastRefillTime = now;
            }
        }

        long getRemainingTokens() {
            refill();
            return tokens.get();
        }
    }

    private final ConcurrentHashMap<String, TokenBucket> clientBuckets = new ConcurrentHashMap<>();

    private final long MAX_REQUESTS = 1000;
    private final long REFILL_RATE = 1000 / 3600;

    public boolean checkRateLimit(String clientId) {
        clientBuckets.computeIfAbsent(clientId,
                k -> new TokenBucket(MAX_REQUESTS, REFILL_RATE));

        TokenBucket bucket = clientBuckets.get(clientId);

        if (bucket.allowRequest()) {
            System.out.println("Allowed (" + bucket.getRemainingTokens() + " remaining)");
            return true;
        } else {
            System.out.println("Denied (0 remaining)");
            return false;
        }
    }

    public void getRateLimitStatus(String clientId) {
        TokenBucket bucket = clientBuckets.get(clientId);
        if (bucket == null) return;

        long remaining = bucket.getRemainingTokens();
        long used = MAX_REQUESTS - remaining;

        System.out.println("Used: " + used +
                ", Limit: " + MAX_REQUESTS +
                ", Remaining: " + remaining);
    }

    public static void main(String[] args) {
        DistributedRateLimiter limiter = new DistributedRateLimiter();

        for (int i = 0; i < 5; i++) {
            limiter.checkRateLimit("abc123");
        }

        limiter.getRateLimitStatus("abc123");
    }
}
