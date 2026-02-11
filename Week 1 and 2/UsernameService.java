import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class UsernameService {

    // username -> userId
    private final ConcurrentHashMap<String, Long> usernameToUserId;

    // username -> attempt count
    private final ConcurrentHashMap<String, AtomicInteger> attemptFrequency;

    public UsernameService() {
        usernameToUserId = new ConcurrentHashMap<>();
        attemptFrequency = new ConcurrentHashMap<>();
    }

    // Register user
    public boolean registerUser(String username, long userId) {
        return usernameToUserId.putIfAbsent(username, userId) == null;
    }

    // O(1) Availability Check
    public boolean checkAvailability(String username) {
        attemptFrequency
                .computeIfAbsent(username, k -> new AtomicInteger(0))
                .incrementAndGet();

        return !usernameToUserId.containsKey(username);
    }

    // Suggest alternatives
    public List<String> suggestAlternatives(String username) {
        List<String> suggestions = new ArrayList<>();

        // Append numbers
        for (int i = 1; i <= 5; i++) {
            String candidate = username + i;
            if (!usernameToUserId.containsKey(candidate)) {
                suggestions.add(candidate);
            }
        }

        // Replace underscore with dot
        String dotVersion = username.replace("_", ".");
        if (!usernameToUserId.containsKey(dotVersion)) {
            suggestions.add(dotVersion);
        }

        return suggestions;
    }

    // Get most attempted username
    public String getMostAttempted() {
        String mostAttempted = null;
        int max = 0;

        for (Map.Entry<String, AtomicInteger> entry : attemptFrequency.entrySet()) {
            int count = entry.getValue().get();
            if (count > max) {
                max = count;
                mostAttempted = entry.getKey();
            }
        }

        return mostAttempted + " (" + max + " attempts)";
    }

    // For testing
    public static void main(String[] args) {
        UsernameService service = new UsernameService();

        service.registerUser("john_doe", 101);
        service.registerUser("admin", 1);

        System.out.println("john_doe available? " + service.checkAvailability("john_doe"));
        System.out.println("jane_smith available? " + service.checkAvailability("jane_smith"));

        System.out.println("Suggestions for john_doe: " +
                service.suggestAlternatives("john_doe"));

        // Simulate attempts
        for (int i = 0; i < 10543; i++) {
            service.checkAvailability("admin");
        }

        System.out.println("Most attempted: " + service.getMostAttempted());
    }
}
