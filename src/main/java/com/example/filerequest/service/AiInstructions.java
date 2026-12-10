package com.example.filerequest.service;
import com.example.filerequest.config.AiInstructionsProperties;
import com.example.filerequest.config.AiInstructionsProperties.Task;
import com.example.filerequest.entity.AiInstructionSet;
import com.example.filerequest.repository.AiInstructionSetRepository;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
/**
 * Builds the system prompt for a task. The rules live in the ai_instruction_sets table
 * (edited on the Setup > AI instruction sets page). ai-instructions.yml only seeds that table,
 * and is used if the table is empty.
 */
@Service
public class AiInstructions {
    private final AiInstructionsProperties props;
    private final AiInstructionSetRepository repo;

    public AiInstructions(AiInstructionsProperties props, AiInstructionSetRepository repo) {
        this.props = props;
        this.repo = repo;
    }

    /** The task to use when a summarise call names none. */
    public String defaultSummaryTask() {
        String t = props.defaultSummaryTask();
        return t == null || t.isBlank() ? "advertisement-summary" : t.strip();
    }

    /** The task, or 400 (IllegalArgumentException) listing the valid names. */
    public Task task(String name) {
        String key = name == null ? "" : name.strip();
        if (!AiInstructionSetService.COMMON.equals(key)) {
            if (repo.count() > 0) {
                AiInstructionSet s = repo.findByTaskKey(key).orElse(null);
                if (s != null) return new Task(s.getDescription(), s.getRole(), AiInstructionSetService.rulesOf(s), s.getMaxInputChars());
            } else if (props.tasks().containsKey(key)) {
                return props.tasks().get(key);
            }
        }
        throw new IllegalArgumentException("Unknown task '" + name + "'. Use one of: " + String.join(", ", descriptions().keySet()));
    }

    /** role, then "Rules:" with the common rules followed by the task's own rules. */
    public String systemPrompt(String name) {
        return systemPrompt(name, true);
    }

    /**
     * includeCommon=false leaves out the common rules, for tasks they contradict
     * (translation must not "write in the same language as the provided text").
     */
    public String systemPrompt(String name, boolean includeCommon) {
        Task t = task(name);
        StringBuilder sb = new StringBuilder();
        if (t.role() != null && !t.role().isBlank()) sb.append(t.role().strip()).append("\n\n");
        List<String> rules = new ArrayList<>(includeCommon ? commonRules() : List.of());
        rules.addAll(t.rules());
        if (!rules.isEmpty()) {
            sb.append("Rules:\n");
            rules.forEach(r -> sb.append("- ").append(r.strip()).append('\n'));
        }
        return sb.toString().strip();
    }

    private List<String> commonRules() {
        if (repo.count() == 0) return props.common();
        return repo.findByTaskKey(AiInstructionSetService.COMMON).map(AiInstructionSetService::rulesOf).orElse(List.of());
    }

    /** Task name -> description, for clients that want to show the options. */
    public Map<String, String> descriptions() {
        Map<String, String> out = new TreeMap<>();
        if (repo.count() == 0) {
            props.tasks().forEach((k, v) -> out.put(k, v.description() == null ? "" : v.description()));
        } else {
            repo.findAll().stream().filter(s -> !AiInstructionSetService.COMMON.equals(s.getTaskKey()))
                    .forEach(s -> out.put(s.getTaskKey(), s.getDescription() == null ? "" : s.getDescription()));
        }
        return out;
    }
}
