package com.example.filerequest.service;
import com.example.filerequest.config.AiInstructionsProperties;
import com.example.filerequest.config.AiInstructionsProperties.Task;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
/** Looks up a task in ai-instructions.yml and builds its system prompt. */
@Service
public class AiInstructions {
    private final AiInstructionsProperties props;

    public AiInstructions(AiInstructionsProperties props) {
        this.props = props;
        if (props.tasks().isEmpty()) {
            throw new IllegalStateException("No AI tasks configured (ai.instructions.tasks in ai-instructions.yml)");
        }
    }

    /** The task to use when a summarise call names none. */
    public String defaultSummaryTask() {
        String t = props.defaultSummaryTask();
        return t == null || t.isBlank() ? "advertisement-summary" : t.strip();
    }

    /** The task, or 400 (IllegalArgumentException) listing the valid names. */
    public Task task(String name) {
        Task t = name == null ? null : props.tasks().get(name.strip());
        if (t == null) {
            throw new IllegalArgumentException("Unknown task '" + name + "'. Use one of: " + String.join(", ", new TreeMap<>(props.tasks()).keySet()));
        }
        return t;
    }

    /** role, then "Rules:" with the common rules followed by the task's own rules. */
    public String systemPrompt(String name) {
        Task t = task(name);
        StringBuilder sb = new StringBuilder();
        if (t.role() != null && !t.role().isBlank()) sb.append(t.role().strip()).append("\n\n");
        List<String> rules = new java.util.ArrayList<>(props.common());
        rules.addAll(t.rules());
        if (!rules.isEmpty()) {
            sb.append("Rules:\n");
            rules.forEach(r -> sb.append("- ").append(r.strip()).append('\n'));
        }
        return sb.toString().strip();
    }

    /** Task name -> description, for clients that want to show the options. */
    public Map<String, String> descriptions() {
        Map<String, String> out = new TreeMap<>();
        props.tasks().forEach((k, v) -> out.put(k, v.description() == null ? "" : v.description()));
        return out;
    }
}
