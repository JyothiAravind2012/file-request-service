package com.example.filerequest.repository;
import com.example.filerequest.entity.AiInstructionSet;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface AiInstructionSetRepository extends JpaRepository<AiInstructionSet, Long> {
    Optional<AiInstructionSet> findByTaskKey(String taskKey);
    boolean existsByTaskKey(String taskKey);
    List<AiInstructionSet> findAllByOrderByTaskKeyAsc();
}
