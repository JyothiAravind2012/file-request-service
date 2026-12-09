package com.example.filerequest.repository;

import com.example.filerequest.entity.FileRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FileRequestRepository extends JpaRepository<FileRequest, Long> {
    List<FileRequest> findByStatusOrderByIdDesc(String status);
}
