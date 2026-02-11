import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public class DNSCache {

    private static class DNSEntry {
        String domain;
        String ipAddress;
        long expiryTime;

        DNSEntry(String domain, String ipAddress, long ttlSeconds) {
            this.domain = domain;
            this.ipAddress = ipAddress;
            this.expiryTime = System.currentTimeMillis() + (ttlSeconds * 1000);
        }

        boolean isExpired() {
            return System.currentTimeMillis() > expiryTime;
        }
    }

    private final Map<String, DNSEntry> cache;
    private final int maxSize;

    private final AtomicLong hits = new AtomicLong();
    private final AtomicLong misses = new AtomicLong();
    private final AtomicLong totalLookupTime = new AtomicLong();

    public DNSCache(int maxSize) {
        this.maxSize = maxSize;

        this.cache = Collections.synchronizedMap(
                new LinkedHashMap<String, DNSEntry>(16, 0.75f, true) {
                    protected boolean removeEldestEntry(Map.Entry<String, DNSEntry> eldest) {
                        return size() > DNSCache.this.maxSize;
                    }
                });

        startCleanupThread();
    }

    public String resolve(String domain) {
        long startTime = System.nanoTime();

        DNSEntry entry = cache.get(domain);

        if (entry != null && !entry.isExpired()) {
            hits.incrementAndGet();
            totalLookupTime.addAndGet(System.nanoTime() - startTime);
            return entry.ipAddress;
        }

        if (entry != null && entry.isExpired()) {
            cache.remove(domain);
        }

        misses.incrementAndGet();

        String ip = queryUpstreamDNS(domain);
        cache.put(domain, new DNSEntry(domain, ip, 5));

        totalLookupTime.addAndGet(System.nanoTime() - startTime);
        return ip;
    }

    private String queryUpstreamDNS(String domain) {
        try { Thread.sleep(100); } catch (InterruptedException ignored) {}
        return "192.168.1." + new Random().nextInt(255);
    }

    private void startCleanupThread() {
        Thread cleaner = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(2000);
                    synchronized (cache) {
                        Iterator<Map.Entry<String, DNSEntry>> it = cache.entrySet().iterator();
                        while (it.hasNext()) {
                            if (it.next().getValue().isExpired()) {
                                it.remove();
                            }
                        }
                    }
                } catch (InterruptedException ignored) {}
            }
        });
        cleaner.setDaemon(true);
        cleaner.start();
    }

    public void getCacheStats() {
        long total = hits.get() + misses.get();
        double hitRate = total == 0 ? 0 : (hits.get() * 100.0 / total);
        double avgLookupMs = total == 0 ? 0 :
                (totalLookupTime.get() / 1_000_000.0) / total;

        System.out.println("Hit Rate: " + hitRate + "%");
        System.out.println("Average Lookup Time: " + avgLookupMs + " ms");
    }

    public static void main(String[] args) throws Exception {
        DNSCache cache = new DNSCache(3);

        System.out.println(cache.resolve("google.com"));
        System.out.println(cache.resolve("google.com"));

        Thread.sleep(6000);

        System.out.println(cache.resolve("google.com"));

        cache.getCacheStats();
    }
}
