package com.example.filerequest.config;
import org.springframework.boot.context.properties.ConfigurationProperties;
import java.util.List;
import java.util.Map;
/** Bound from ai-instructions.yml. See that file for how the rules are used. */
@ConfigurationProperties(prefix = "ai.instructions")
public record AiInstructionsProperties(String defaultSummaryTask, List<String> common, Map<String, Task> tasks) {
    public AiInstructionsProperties {
        common = common == null ? List.of() : List.copyOf(common);
        tasks = tasks == null ? Map.of() : Map.copyOf(tasks);
    }

    public record Task(String description, String role, List<String> rules, Integer maxInputChars) {
        public Task {
            rules = rules == null ? List.of() : List.copyOf(rules);
            maxInputChars = maxInputChars == null ? 12_000 : maxInputChars;
        }
    }
}
