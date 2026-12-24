package com.cartavia.app.domain.nlp

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Locale

class VietnameseNlpHoldoutEvaluationTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun resolveRepoFile(relPath: String): File =
        listOf(File(relPath), File("../$relPath")).first { it.exists() }

    private fun loadLexiconFromAssets(): VietnameseNlpLexicon {
        val intentDto = json.decodeFromString<IntentKeywordsDatasetDto>(
            resolveRepoFile("app/src/main/assets/tarot/intent_keywords_vi.json").readText(Charsets.UTF_8)
        )
        val emotionDto = json.decodeFromString<EmotionKeywordsDatasetDto>(
            resolveRepoFile("app/src/main/assets/tarot/emotion_keywords_vi.json").readText(Charsets.UTF_8)
        )
        val questionDto = json.decodeFromString<QuestionPatternsDatasetDto>(
            resolveRepoFile("app/src/main/assets/tarot/question_patterns_vi.json").readText(Charsets.UTF_8)
        )
        return VietnameseNlpLexicon(
            intentDataset = intentDto,
            emotionDataset = emotionDto,
            questionDataset = questionDto
        )
    }

    private data class EvalMetrics(
        val name: String,
        val total: Int,
        val domainAccuracy: Double,
        val domainMacroF1: Double,
        val intentAccuracy: Double,
        val intentMacroF1: Double,
        val domainConfusion: Map<String, Map<String, Int>>,
        val intentConfusion: Map<String, Map<String, Int>>,
        val domainErrors: List<String>,
        val intentErrors: List<String>
    )

    private fun computeMacroF1(confusion: Map<String, Map<String, Int>>): Double {
        val labels = (confusion.keys + confusion.values.flatMap { it.keys }).distinct().sorted()
        if (labels.isEmpty()) return 0.0
        val f1s = labels.mapNotNull { label ->
            val tp = confusion[label]?.get(label) ?: 0
            val fp = confusion.entries.filter { it.key != label }.sumOf { it.value[label] ?: 0 }
            val fn = confusion[label]?.entries?.filter { it.key != label }?.sumOf { it.value } ?: 0
            if (tp + fp + fn == 0) null
            else if (tp == 0) 0.0
            else {
                val p = tp.toDouble() / (tp + fp)
                val r = tp.toDouble() / (tp + fn)
                2.0 * p * r / (p + r)
            }
        }
        return if (f1s.isEmpty()) 0.0 else f1s.average()
    }

    private fun evaluateFile(
        name: String,
        path: String,
        analyzer: VietnameseNlpAnalyzer,
        lexicon: VietnameseNlpLexicon
    ): EvalMetrics {
        val lines = resolveRepoFile(path).readLines(Charsets.UTF_8).filter { it.isNotBlank() }
        val domConf = linkedMapOf<String, MutableMap<String, Int>>()
        val intConf = linkedMapOf<String, MutableMap<String, Int>>()
        val domErrors = mutableListOf<String>()
        val intErrors = mutableListOf<String>()
        var domCorrect = 0
        var intCorrect = 0

        lines.forEach { line ->
            val obj = json.parseToJsonElement(line).jsonObject
            val id = obj["id"]!!.jsonPrimitive.content
            val q = obj["question_vi"]!!.jsonPrimitive.content
            val expDom = obj["expected_focus"]!!.jsonPrimitive.content
            val expInt = obj["expected_intent"]!!.jsonPrimitive.content

            val res = analyzer.analyze(q, lexicon)
            val predDom = res.detectedDomain?.name ?: "GENERAL"
            val predInt = res.primaryIntent.name

            domConf.getOrPut(expDom) { linkedMapOf() }[predDom] =
                (domConf[expDom]?.get(predDom) ?: 0) + 1
            intConf.getOrPut(expInt) { linkedMapOf() }[predInt] =
                (intConf[expInt]?.get(predInt) ?: 0) + 1

            if (predDom == expDom) domCorrect++ else domErrors += "$id: expected=$expDom, pred=$predDom | $q"
            if (predInt == expInt) intCorrect++ else intErrors += "$id: expected=$expInt, pred=$predInt | $q"
        }

        return EvalMetrics(
            name = name,
            total = lines.size,
            domainAccuracy = domCorrect.toDouble() / lines.size,
            domainMacroF1 = computeMacroF1(domConf),
            intentAccuracy = intCorrect.toDouble() / lines.size,
            intentMacroF1 = computeMacroF1(intConf),
            domainConfusion = domConf,
            intentConfusion = intConf,
            domainErrors = domErrors,
            intentErrors = intErrors
        )
    }

    private fun formatConfusionMarkdown(title: String, confusion: Map<String, Map<String, Int>>): String {
        val labels = (confusion.keys + confusion.values.flatMap { it.keys }).distinct().sorted()
        val sb = StringBuilder()
        sb.appendLine("### $title")
        sb.appendLine()
        sb.append("| Actual \\ Pred | ").append(labels.joinToString(" | ")).appendLine(" |")
        sb.append("|---|").append(labels.joinToString("|") { "---:" }).appendLine("|")
        labels.forEach { actual ->
            val row = labels.joinToString(" | ") { pred ->
                (confusion[actual]?.get(pred) ?: 0).toString()
            }
            sb.appendLine("| `$actual` | $row |")
        }
        sb.appendLine()
        return sb.toString()
    }

    @Test
    fun `evaluate baseline 120 and independent 100 holdout cases and write G48 NLP report`() {
        val analyzer = VietnameseNlpAnalyzer()
        val lexicon = loadLexiconFromAssets()

        val base = evaluateFile("Baseline 120 (`intent_cases_vi.jsonl`)", "evaluation/datasets/intent_cases_vi.jsonl", analyzer, lexicon)
        val holdout = evaluateFile("Independent Holdout 100 (`nlp_holdout_vi.jsonl`)", "evaluation/datasets/nlp_holdout_vi.jsonl", analyzer, lexicon)

        val reportFile = resolveRepoFile("evaluation/reports/evaluation_comparison_report.md")
            .parentFile.resolve("nlp_evaluation_g48.md")

        val md = buildString {
            appendLine("# CARTAVIA — Vietnamese NLP Evaluation Report (G4.8.4)")
            appendLine()
            appendLine("## 1. Tổng hợp Kết quả Thực nghiệm")
            appendLine()
            appendLine("| Dataset | Cases | Domain Accuracy | Domain Macro F1 | Intent Accuracy | Intent Macro F1 |")
            appendLine("|---|---:|---:|---:|---:|---:|")
            listOf(base, holdout).forEach { m ->
                appendLine(
                    String.format(
                        Locale.US,
                        "| %s | %d | %.1f%% | %.3f | %.1f%% | %.3f |",
                        m.name,
                        m.total,
                        m.domainAccuracy * 100.0,
                        m.domainMacroF1,
                        m.intentAccuracy * 100.0,
                        m.intentMacroF1
                    )
                )
            }
            appendLine()
            appendLine("## 2. Confusion Matrix — Baseline 120")
            appendLine()
            append(formatConfusionMarkdown("Domain Confusion Matrix (Baseline 120)", base.domainConfusion))
            append(formatConfusionMarkdown("Intent Confusion Matrix (Baseline 120)", base.intentConfusion))

            appendLine("## 3. Confusion Matrix — Independent Holdout 100")
            appendLine()
            append(formatConfusionMarkdown("Domain Confusion Matrix (Holdout 100)", holdout.domainConfusion))
            append(formatConfusionMarkdown("Intent Confusion Matrix (Holdout 100)", holdout.intentConfusion))

            if (holdout.domainErrors.isNotEmpty() || holdout.intentErrors.isNotEmpty()) {
                appendLine("## 4. Các ca sai trên tập Holdout 100")
                appendLine()
                holdout.domainErrors.forEach { appendLine("- **[Domain]** $it") }
                holdout.intentErrors.forEach { appendLine("- **[Intent]** $it") }
                appendLine()
            }

            appendLine("## 5. Đánh giá Khả thi TF-IDF + Logistic Regression / Linear SVM")
            appendLine()
            appendLine("- **Tình trạng hiện tại:** Bộ phân loại rule-based có trọng số cụm từ + vị trí từ khóa sớm đạt độ chính xác cao trên các ca hỏi rõ ngữ cảnh, dung lượng bộ nhớ gần như `0 MB` và không cần tệp trọng số.")
            appendLine("- **Khi nào cân nhắc TF-IDF + Linear SVM / Logistic Regression:** Nếu mở rộng lên >500 câu đa ý định/tiếng lóng không có từ khóa trực tiếp, một bộ phân loại TF-IDF char/word n-gram (khoảng `200–500 KB` JSON weights, suy luận `< 2 ms` trên JVM/Android) có thể bổ sung điểm xác suất mà vẫn không cần SLM.")
            appendLine("- **Quyết định G4.8:** Giữ rule-based nhẹ làm chuẩn production hiện tại vì chi phí bảo trì thấp, dễ giải thích và ưu tiên lựa chọn chủ đề người dùng tự chọn trên UI khi độ tin cậy NLP thấp.")
        }
        reportFile.writeText(md, Charsets.UTF_8)

        assertTrue("Baseline domain accuracy expected >= 0.90, got ${base.domainAccuracy}", base.domainAccuracy >= 0.90)
        assertTrue("Baseline intent accuracy expected >= 0.95, got ${base.intentAccuracy}", base.intentAccuracy >= 0.95)
        assertTrue("Holdout domain accuracy expected >= 0.85, got ${holdout.domainAccuracy}", holdout.domainAccuracy >= 0.85)
        assertTrue("Holdout intent accuracy expected >= 0.75, got ${holdout.intentAccuracy}", holdout.intentAccuracy >= 0.75)
    }
}
