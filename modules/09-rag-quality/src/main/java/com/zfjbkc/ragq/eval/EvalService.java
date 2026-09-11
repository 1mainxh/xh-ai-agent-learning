package com.zfjbkc.ragq.eval;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zfjbkc.ragq.retrieval.HybridRetrievalService;
import com.zfjbkc.ragq.retrieval.ScoredHit;
import com.zfjbkc.ragq.retrieval.SearchMode;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * 评测：对比 naive vs hybrid_rerank 的命中率（TopK 内 source 是否包含期望子串）。
 */
@Service
public class EvalService {

    private final HybridRetrievalService retrievalService;
    private final ObjectMapper objectMapper;

    public EvalService(HybridRetrievalService retrievalService, ObjectMapper objectMapper) {
        this.retrievalService = retrievalService;
        this.objectMapper = objectMapper;
    }

    /**
     * @param topK TopK
     * @return 对比报表
     */
    public EvalReport evaluate(int topK) {
        List<EvalQuestion> questions = loadQuestions();
        ModeStats naive = runMode(questions, SearchMode.naive, topK);
        ModeStats hybridRerank = runMode(questions, SearchMode.hybrid_rerank, topK);
        return new EvalReport(questions.size(), topK, naive, hybridRerank);
    }

    private ModeStats runMode(List<EvalQuestion> questions, SearchMode mode, int topK) {
        int hits = 0;
        int withCitation = 0;
        int refusedLike = 0;
        List<EvalQuestionResult> details = new ArrayList<>();
        for (EvalQuestion q : questions) {
            List<ScoredHit> scored = retrievalService.search(q.query(), topK, mode);
            boolean hit = scored.stream().anyMatch(h ->
                    h.source() != null && h.source().contains(q.expectSourceContains()));
            if (hit) {
                hits++;
            }
            if (!scored.isEmpty()) {
                withCitation++;
            } else {
                refusedLike++;
            }
            String topSource = scored.isEmpty() ? null : scored.get(0).source();
            Double topScore = scored.isEmpty() ? null : scored.get(0).finalScore();
            details.add(new EvalQuestionResult(q.id(), q.query(), hit, topSource, topScore));
        }
        int n = questions.size();
        return new ModeStats(
                mode.name(),
                n == 0 ? 0 : hits / (double) n,
                n == 0 ? 0 : withCitation / (double) n,
                n == 0 ? 0 : refusedLike / (double) n,
                details
        );
    }

    private List<EvalQuestion> loadQuestions() {
        try (InputStream in = new ClassPathResource("eval/questions.json").getInputStream()) {
            EvalFile file = objectMapper.readValue(in, EvalFile.class);
            return file.questions() == null ? List.of() : file.questions();
        } catch (Exception e) {
            throw new IllegalStateException("failed to load eval/questions.json", e);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EvalFile(List<EvalQuestion> questions) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EvalQuestion(String id, String query, String expectSourceContains) {
    }

    public record EvalQuestionResult(
            String id,
            String query,
            boolean hit,
            String topSource,
            Double topScore
    ) {
    }

    public record ModeStats(
            String mode,
            double hitRate,
            double citationRate,
            double emptyRate,
            List<EvalQuestionResult> details
    ) {
    }

    public record EvalReport(
            int questionCount,
            int topK,
            ModeStats naive,
            ModeStats hybridRerank
    ) {
    }
}
