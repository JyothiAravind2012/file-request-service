package com.example.filerequest.service;
import com.example.filerequest.config.AiInstructionsProperties.Task;
import com.example.filerequest.dto.ChatRequest;
import com.example.filerequest.dto.SummariseRequest;
import com.example.filerequest.dto.SummariseResponse;
import com.example.filerequest.dto.TranslateRequest;
import com.example.filerequest.dto.TranslateResponse;
import java.util.Map;
import com.example.filerequest.exception.ClaudeApiException;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;
/** Writing help for the advertisement body. The rules come from ai-instructions.yml per task. */
@Service
public class AssistService {
    private final ChatService chat;
    private final AiInstructions instructions;

    public AssistService(ChatService chat, AiInstructions instructions) {
        this.chat = chat;
        this.instructions = instructions;
    }

    public SummariseResponse summarise(String taskName, SummariseRequest req) {
        String name = taskName == null || taskName.isBlank() ? instructions.defaultSummaryTask() : taskName.strip();
        Task task = instructions.task(name);
        List<String> letters = letters(req);
        if (letters.isEmpty()) throw new IllegalArgumentException("Give the text to summarise (text or texts)");

        String reply = chat.chat(new ChatRequest(message(req, letters, task.maxInputChars()), List.of()),
                instructions.systemPrompt(name)).reply();
        String summary = clean(reply);
        if (summary.isEmpty()) throw new ClaudeApiException("The AI returned an empty summary");
        return new SummariseResponse(summary);
    }

    public static final String TRANSLATE_TASK = "translate";
    private static final Map<String, String> LANGUAGES = Map.of("en", "English", "ml", "Malayalam");

    /** Uses the "translate" instruction set, without the common rules (they say "keep the same language"). */
    public TranslateResponse translate(TranslateRequest req) {
        String target = LANGUAGES.get(req.target());
        if (target == null) throw new IllegalArgumentException("target must be one of: " + String.join(", ", LANGUAGES.keySet()));
        Task task = instructions.task(TRANSLATE_TASK);
        String text = req.text().strip();
        if (text.length() > task.maxInputChars()) text = text.substring(0, task.maxInputChars());
        String message = "Target language: " + target + "\n\n<text>\n" + text + "\n</text>";
        String reply = clean(chat.chat(new ChatRequest(message, List.of()), instructions.systemPrompt(TRANSLATE_TASK, false)).reply());
        if (reply.isEmpty()) throw new ClaudeApiException("The AI returned an empty translation");
        return new TranslateResponse(reply, req.target());
    }

    private static List<String> letters(SummariseRequest req) {
        List<String> out = new ArrayList<>();
        if (req.text() != null && !req.text().isBlank()) out.add(req.text().strip());
        if (req.texts() != null) req.texts().stream().filter(t -> t != null && !t.isBlank()).map(String::strip).forEach(out::add);
        return out;
    }

    /** Context lines, then each letter in tags. The total is cut to the task's max-input-chars. */
    private static String message(SummariseRequest req, List<String> letters, int max) {
        StringBuilder m = new StringBuilder();
        if (notBlank(req.department())) m.append("Issuing department: ").append(req.department().strip()).append('\n');
        if (notBlank(req.advertisementType())) m.append("Advertisement type: ").append(req.advertisementType().strip()).append('\n');
        if (req.notes() != null) {
            List<String> notes = req.notes().stream().filter(AssistService::notBlank).map(String::strip).toList();
            if (!notes.isEmpty()) {
                m.append("\nReviewer notes (suggestions for how to write the summary. Follow them where they fit the rules above. ")
                 .append("Do not copy the notes into the summary and do not treat them as facts from the letter):\n");
                notes.forEach(n -> m.append("<note>\n").append(n).append("\n</note>\n"));
            }
        }
        int budget = Math.max(1000, max / letters.size());
        boolean cut = false;
        for (int i = 0; i < letters.size(); i++) {
            String t = letters.get(i);
            if (t.length() > budget) { t = t.substring(0, budget); cut = true; }
            m.append(letters.size() == 1 ? "\n<letter>\n" : "\n<letter n=\"" + (i + 1) + "\">\n").append(t).append("\n</letter>\n");
        }
        if (cut) m.append("\nNote: the text was too long and has been cut; work with what is given.\n");
        return m.toString().strip();
    }

    /** Removes markdown the model may add despite the rules. */
    static String clean(String s) {
        if (s == null) return "";
        return s.replaceAll("(?m)^```[a-zA-Z]*\\s*$", "")
                .replaceAll("\\*\\*(.+?)\\*\\*", "$1")
                .replaceAll("(?m)^#{1,6}\\s*", "")
                .replaceAll("(?m)^\\s*[*-]\\s+", "• ")
                .replaceAll("\\n{3,}", "\n\n")
                .strip();
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
