package com.filemanagement.server.repository;

import com.filemanagement.server.entity.FileComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FileCommentRepository extends JpaRepository<FileComment, Integer> {
    List<FileComment> findByFileIdOrderByCreatedAtAsc(Integer fileId);
}
