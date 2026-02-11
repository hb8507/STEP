import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class FlashSaleInventoryManager {

    private final ConcurrentHashMap<String, AtomicInteger> productStock;

    private final ConcurrentHashMap<String, ConcurrentLinkedQueue<Long>> waitingList;

    public FlashSaleInventoryManager() {
        productStock = new ConcurrentHashMap<>();
        waitingList = new ConcurrentHashMap<>();
    }
    public void addProduct(String productId, int stock) {
        productStock.put(productId, new AtomicInteger(stock));
        waitingList.put(productId, new ConcurrentLinkedQueue<>());
    }

    public int checkStock(String productId) {
        return productStock.get(productId).get();
    }
    public String purchaseItem(String productId, Long userId) {

        AtomicInteger stock = productStock.get(productId);
        ConcurrentLinkedQueue<Long> queue = waitingList.get(productId);

        while (true) {
            int currentStock = stock.get();

            if (currentStock <= 0) {
                queue.add(userId);
                return "Out of stock. Added to waiting list. Position: " + queue.size();
            }

            if (stock.compareAndSet(currentStock, currentStock - 1)) {
                return "Purchase successful. Remaining stock: " + (currentStock - 1);
            }
        }
    }

    // Restock and process waiting list
    public void restock(String productId, int quantity) {
        AtomicInteger stock = productStock.get(productId);
        ConcurrentLinkedQueue<Long> queue = waitingList.get(productId);

        stock.addAndGet(quantity);

        while (quantity > 0 && !queue.isEmpty()) {
            Long user = queue.poll();
            purchaseItem(productId, user);
            quantity--;
        }
    }

    // Test simulation
    public static void main(String[] args) throws InterruptedException {

        FlashSaleInventoryManager manager = new FlashSaleInventoryManager();
        manager.addProduct("IPHONE15_256GB", 100);

        System.out.println("Initial stock: " +
                manager.checkStock("IPHONE15_256GB"));

        ExecutorService executor = Executors.newFixedThreadPool(20);

        for (long i = 1; i <= 110; i++) {
            long userId = i;
            executor.submit(() -> {
                String result = manager.purchaseItem("IPHONE15_256GB", userId);
                System.out.println("User " + userId + ": " + result);
            });
        }

        executor.shutdown();
        executor.awaitTermination(10, TimeUnit.SECONDS);

        System.out.println("Final stock: " +
                manager.checkStock("IPHONE15_256GB"));
    }
}
