package com.aicte.smartverify.anomaly.service;

import com.aicte.smartverify.anomaly.entity.AiAnalysis;
import com.aicte.smartverify.anomaly.repository.AiAnalysisRepository;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class GeminiAnalysisService {
    private final GeminiComparison comparison;
    private final AiAnalysisRepository repository;

    GeminiAnalysisService(GeminiComparison comparison, AiAnalysisRepository repository) {
        this.comparison = comparison;
        this.repository = repository;
    }

    public AiAnalysis analyze(long documentVersionId, Map<String, GeminiInput> fields) {
        var result = comparison.run(fields);
        var analysis = new AiAnalysis();
        analysis.setDocumentVersionId(documentVersionId);
        analysis.setModelName(comparison.modelName());
        analysis.setPromptVersion(GeminiPrompt.VERSION);
        analysis.setRunStatus(result.error() == null ? AiAnalysis.Status.SUCCEEDED : AiAnalysis.Status.FAILED);
        analysis.setResultJson(result.json());
        analysis.setErrorCode(result.error());
        return repository.save(analysis);
    }
}
