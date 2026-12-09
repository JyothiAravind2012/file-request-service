package com.example.filerequest.repository;

import com.example.filerequest.entity.MovementFlow;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MovementFlowRepository extends JpaRepository<MovementFlow, Long> {
    List<MovementFlow> findByReferenceNumberOrderByDateAscIdAsc(String referenceNumber);
}
