import java.util.*;

public class PlagiarismDetector {

    private final int N;
    private final Map<String, Set<String>> ngramIndex;
    private final Map<String, List<String>> documentNgrams;

    public PlagiarismDetector(int n) {
        this.N = n;
        this.ngramIndex = new HashMap<>();
        this.documentNgrams = new HashMap<>();
    }

    public void addDocument(String docId, String content) {
        List<String> ngrams = generateNgrams(content);
        documentNgrams.put(docId, ngrams);

        for (String ngram : ngrams) {
            ngramIndex.computeIfAbsent(ngram, k -> new HashSet<>()).add(docId);
        }
    }

    public void analyzeDocument(String content) {
        List<String> ngrams = generateNgrams(content);
        Map<String, Integer> matchCount = new HashMap<>();

        for (String ngram : ngrams) {
            Set<String> docs = ngramIndex.get(ngram);
            if (docs != null) {
                for (String doc : docs) {
                    matchCount.merge(doc, 1, Integer::sum);
                }
            }
        }

        for (Map.Entry<String, Integer> entry : matchCount.entrySet()) {
            String doc = entry.getKey();
            int matches = entry.getValue();
            int total = documentNgrams.get(doc).size();
            double similarity = (matches * 100.0) / total;

            System.out.println(doc + " → " + similarity + "%");
        }
    }

    private List<String> generateNgrams(String content) {
        String[] words = content.toLowerCase()
                .replaceAll("[^a-z0-9 ]", "")
                .split("\\s+");

        List<String> ngrams = new ArrayList<>();

        for (int i = 0; i <= words.length - N; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < N; j++) {
                sb.append(words[i + j]).append(" ");
            }
            ngrams.add(sb.toString().trim());
        }

        return ngrams;
    }

    public static void main(String[] args) {

        PlagiarismDetector detector = new PlagiarismDetector(5);

        String essay1 = "Artificial intelligence is transforming the world of technology and science";
        String essay2 = "Artificial intelligence is transforming the world of healthcare and science";
        String essay3 = "Cooking recipes and kitchen techniques are fun to explore";

        detector.addDocument("essay_001", essay1);
        detector.addDocument("essay_002", essay2);
        detector.addDocument("essay_003", essay3);

        detector.analyzeDocument("Artificial intelligence is transforming the world of technology and science");
    }
}
