import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public class RealTimeAnalytics {

    static class PageStats {
        AtomicLong visitCount = new AtomicLong();
        Set<String> uniqueUsers = ConcurrentHashMap.newKeySet();
    }

    static class Event {
        String url;
        String userId;
        String source;

        Event(String url, String userId, String source) {
            this.url = url;
            this.userId = userId;
            this.source = source;
        }
    }

    private final ConcurrentHashMap<String, PageStats> pageStats = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AtomicLong> sourceCounts = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    public RealTimeAnalytics() {
        scheduler.scheduleAtFixedRate(this::printDashboard, 5, 5, TimeUnit.SECONDS);
    }

    public void processEvent(Event event) {
        pageStats.computeIfAbsent(event.url, k -> new PageStats());
        PageStats stats = pageStats.get(event.url);

        stats.visitCount.incrementAndGet();
        stats.uniqueUsers.add(event.userId);

        sourceCounts.computeIfAbsent(event.source, k -> new AtomicLong())
                .incrementAndGet();
    }

    public void printDashboard() {
        System.out.println("Top Pages:");

        PriorityQueue<Map.Entry<String, PageStats>> pq =
                new PriorityQueue<>(Comparator.comparingLong(e -> e.getValue().visitCount.get()));

        for (Map.Entry<String, PageStats> entry : pageStats.entrySet()) {
            pq.offer(entry);
            if (pq.size() > 10) pq.poll();
        }

        List<Map.Entry<String, PageStats>> top = new ArrayList<>();
        while (!pq.isEmpty()) top.add(pq.poll());
        Collections.reverse(top);

        int rank = 1;
        for (Map.Entry<String, PageStats> entry : top) {
            System.out.println(rank++ + ". " + entry.getKey()
                    + " - " + entry.getValue().visitCount.get()
                    + " views (" + entry.getValue().uniqueUsers.size() + " unique)");
        }

        long totalSource = sourceCounts.values().stream().mapToLong(AtomicLong::get).sum();
        System.out.println("\nTraffic Sources:");
        for (Map.Entry<String, AtomicLong> entry : sourceCounts.entrySet()) {
            double percent = totalSource == 0 ? 0 :
                    (entry.getValue().get() * 100.0 / totalSource);
            System.out.println(entry.getKey() + ": " + percent + "%");
        }

        System.out.println("=================================");
    }

    public static void main(String[] args) throws Exception {
        RealTimeAnalytics analytics = new RealTimeAnalytics();

        for (int i = 0; i < 10000; i++) {
            analytics.processEvent(new Event(
                    "/article/breaking-news",
                    "user_" + (i % 5000),
                    i % 2 == 0 ? "google" : "facebook"
            ));
        }

        Thread.sleep(15000);
        analytics.scheduler.shutdown();
    }
}
