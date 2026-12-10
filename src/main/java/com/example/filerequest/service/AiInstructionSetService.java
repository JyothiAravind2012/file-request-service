package com.example.filerequest.service;
import com.example.filerequest.config.AiInstructionsProperties;
import com.example.filerequest.dto.AiInstructionSetDto;
import com.example.filerequest.entity.AiInstructionSet;
import com.example.filerequest.exception.NotFoundException;
import com.example.filerequest.repository.AiInstructionSetRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Arrays;
import java.util.List;
/** CRUD for AI instruction sets. The table is seeded once from ai-instructions.yml. */
@Service
public class AiInstructionSetService {
    public static final String COMMON = "common";
    private static final Logger log = LoggerFactory.getLogger(AiInstructionSetService.class);
    private static final int DEFAULT_MAX = 12_000;

    private final AiInstructionSetRepository repo;
    private final AiInstructionsProperties defaults;

    public AiInstructionSetService(AiInstructionSetRepository repo, AiInstructionsProperties defaults) {
        this.repo = repo;
        this.defaults = defaults;
    }

    /** First start only: copy the built-in rules into the table so they can be edited in the UI. */
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void seed() {
        if (repo.count() > 0) return;
        AiInstructionSet common = new AiInstructionSet();
        common.setTaskKey(COMMON);
        common.setTitle("Common rules");
        common.setDescription("Applied to every task, before the task's own rules.");
        common.setRules(String.join("\n", defaults.common()));
        common.setMaxInputChars(DEFAULT_MAX);
        common.setUpdatedBy("system");
        repo.save(common);
        defaults.tasks().forEach((key, t) -> {
            AiInstructionSet s = new AiInstructionSet();
            s.setTaskKey(key);
            s.setTitle(titleOf(key));
            s.setDescription(t.description());
            s.setRole(t.role());
            s.setRules(String.join("\n", t.rules()));
            s.setMaxInputChars(t.maxInputChars());
            s.setUpdatedBy("system");
            repo.save(s);
        });
        log.info("Seeded {} AI instruction sets from ai-instructions.yml", defaults.tasks().size() + 1);
    }

    @Transactional(readOnly = true)
    public List<AiInstructionSetDto> list() {
        return repo.findAllByOrderByTaskKeyAsc().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public AiInstructionSet byKey(String key) {
        return repo.findByTaskKey(key).orElse(null);
    }

    @Transactional
    public AiInstructionSetDto create(AiInstructionSetDto dto, String user) {
        if (repo.existsByTaskKey(dto.taskKey())) {
            throw new IllegalArgumentException("A set with task key '" + dto.taskKey() + "' already exists");
        }
        AiInstructionSet s = new AiInstructionSet();
        s.setTaskKey(dto.taskKey());
        apply(s, dto, user);
        return toDto(repo.save(s));
    }

    /** The task key cannot change: clients refer to the set by it. */
    @Transactional
    public AiInstructionSetDto update(Long id, AiInstructionSetDto dto, String user) {
        AiInstructionSet s = find(id);
        if (dto.taskKey() != null && !dto.taskKey().equals(s.getTaskKey())) {
            throw new IllegalArgumentException("The task key cannot be changed. Create a new set instead.");
        }
        apply(s, dto, user);
        return toDto(s);
    }

    @Transactional
    public void delete(Long id) {
        AiInstructionSet s = find(id);
        if (COMMON.equals(s.getTaskKey())) {
            throw new IllegalArgumentException("The common rules cannot be deleted. Remove their lines instead.");
        }
        repo.delete(s);
    }

    private AiInstructionSet find(Long id) {
        return repo.findById(id).orElseThrow(() -> new NotFoundException("AI instruction set not found: " + id));
    }

    private static void apply(AiInstructionSet s, AiInstructionSetDto d, String user) {
        s.setTitle(d.title().strip());
        s.setDescription(blankToNull(d.description()));
        s.setRole(blankToNull(d.role()));
        s.setRules(String.join("\n", d.rules().stream().map(String::strip).filter(r -> !r.isEmpty()).toList()));
        s.setMaxInputChars(d.maxInputChars() == null ? DEFAULT_MAX : d.maxInputChars());
        s.setUpdatedBy(user);
    }

    public static List<String> rulesOf(AiInstructionSet s) {
        if (s.getRules() == null || s.getRules().isBlank()) return List.of();
        return Arrays.stream(s.getRules().split("\n")).map(String::strip).filter(r -> !r.isEmpty()).toList();
    }

    private AiInstructionSetDto toDto(AiInstructionSet s) {
        return new AiInstructionSetDto(s.getId(), s.getTaskKey(), s.getTitle(), s.getDescription(), s.getRole(),
                rulesOf(s), s.getMaxInputChars(), s.getUpdatedBy(), s.getCreatedAt(), s.getUpdatedAt());
    }

    private static String blankToNull(String v) {
        return v == null || v.isBlank() ? null : v.strip();
    }

    private static String titleOf(String key) {
        String t = key.replace('-', ' ');
        return Character.toUpperCase(t.charAt(0)) + t.substring(1);
    }
}
