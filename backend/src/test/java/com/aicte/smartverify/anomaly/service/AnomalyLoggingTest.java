package com.aicte.smartverify.anomaly.service;

import java.nio.file.*;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;

class AnomalyLoggingTest {
    @Test
    void noDirectConsoleWritesInAnalysisCode() throws Exception {
        var debug = Pattern.compile("System\\.(out|err)\\s*\\.|\\.printStackTrace\\s*\\(");
        try (var paths = Files.walk(Path.of("src/main/java/com/aicte/smartverify/anomaly"))) {
            for (var path : paths.filter(p -> p.toString().endsWith(".java")).toList()) {
                assertFalse(debug.matcher(Files.readString(path)).find(), path.toString());
            }
        }
    }
}
