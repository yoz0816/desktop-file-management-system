package com.filemanagement.server.repository;

import com.filemanagement.server.entity.FilePermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FilePermissionRepository extends JpaRepository<FilePermission, Integer> {

    List<FilePermission> findByFileId(Integer fileId);

    List<FilePermission> findByUserId(Integer userId);

    Optional<FilePermission> findByFileIdAndUserId(Integer fileId, Integer userId);

    boolean existsByFileIdAndUserId(Integer fileId, Integer userId);

    void deleteByFileIdAndUserId(Integer fileId, Integer userId);
}
