package com.zfjbkc.structured;

import com.zfjbkc.hello.client.JdkHttpTransport;
import com.zfjbkc.hello.client.OpenAiCompatibleChatClient;
import com.zfjbkc.hello.config.LlmSettingsLoader;
import com.zfjbkc.hello.model.LlmSettings;
import com.zfjbkc.structured.classify.OpenAiLlmTextClient;
import com.zfjbkc.structured.classify.StructuredTicketClassifier;
import com.zfjbkc.structured.eval.TicketSamples;
import com.zfjbkc.structured.model.TicketClassification;
import com.zfjbkc.structured.util.ProjectRoots;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/**
 * Week 2 温度对比评测入口。
 *
 * <p>同一批样本分别在 {@code temperature=0.0} 与 {@code 0.7} 下运行，输出：
 * <ul>
 *   <li>schemaSuccess：通过抽取+校验的比例</li>
 *   <li>labelSuccess：category 与期望标签一致的比例</li>
 * </ul>
 *
 * <pre>
 * mvn -s .mvn/local-settings.xml -pl modules/02-structured-output -am install -DskipTests
 * mvn -s .mvn/local-settings.xml -pl modules/02-structured-output exec:java
 * </pre>
 */
public final class TemperatureEvalApp {

    /** 对比用的两组温度：低随机性 vs 较高随机性。 */
    private static final double[] TEMPERATURES = {0.0, 0.7};

    public static void main(String[] args) {
        Path root = ProjectRoots.resolve();
        LlmSettings settings = LlmSettingsLoader.load(root);
        OpenAiCompatibleChatClient chatClient = new OpenAiCompatibleChatClient(
                settings,
                new JdkHttpTransport(settings.apiKey())
        );
        // 最多 3 次尝试：首轮 + 2 次带着校验错误重试
        StructuredTicketClassifier classifier = new StructuredTicketClassifier(
                new OpenAiLlmTextClient(chatClient),
                3
        );

        List<TicketSamples.Sample> samples = TicketSamples.loadClasspath();
        System.out.println("=== Week2 Temperature Eval ===");
        System.out.println("model=" + settings.model() + " samples=" + samples.size());
        System.out.println();

        for (double temperature : TEMPERATURES) {
            runOneTemperature(classifier, samples, temperature);
            System.out.println();
        }
    }

    /**
     * 在固定温度下跑完整样本集，并打印逐条结果与汇总。
     *
     * @param classifier  结构化分类器
     * @param samples     评测样本
     * @param temperature 当前采样温度
     */
    private static void runOneTemperature(
            StructuredTicketClassifier classifier,
            List<TicketSamples.Sample> samples,
            double temperature
    ) {
        int schemaOk = 0;
        int labelOk = 0;
        int failed = 0;

        System.out.printf(Locale.ROOT, "--- temperature=%.1f ---%n", temperature);
        for (TicketSamples.Sample sample : samples) {
            try {
                TicketClassification result = classifier.classify(sample.text(), temperature);
                schemaOk++;
                boolean matched = TicketSamples.categoryMatch(result, sample.expectedCategory());
                if (matched) {
                    labelOk++;
                }
                System.out.printf(
                        Locale.ROOT,
                        "%s schema=OK label=%s expected=%s actual=%s conf=%.2f summary=%s%n",
                        sample.id(),
                        matched ? "OK" : "MISS",
                        sample.expectedCategory(),
                        result.category(),
                        result.confidence(),
                        result.summary()
                );
            } catch (RuntimeException e) {
                // 重试耗尽仍失败：计入 failed，不影响其他样本继续评测
                failed++;
                System.out.printf(
                        Locale.ROOT,
                        "%s schema=FAIL error=%s%n",
                        sample.id(),
                        e.getMessage()
                );
            }
        }

        double schemaRate = samples.isEmpty() ? 0 : (schemaOk * 100.0 / samples.size());
        double labelRate = samples.isEmpty() ? 0 : (labelOk * 100.0 / samples.size());
        System.out.printf(
                Locale.ROOT,
                "SUMMARY temperature=%.1f schemaSuccess=%d/%d (%.1f%%) labelSuccess=%d/%d (%.1f%%) failed=%d%n",
                temperature,
                schemaOk,
                samples.size(),
                schemaRate,
                labelOk,
                samples.size(),
                labelRate,
                failed
        );
    }
}
