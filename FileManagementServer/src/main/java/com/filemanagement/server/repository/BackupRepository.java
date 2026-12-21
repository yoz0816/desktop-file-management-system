package com.filemanagement.server.repository;

import com.filemanagement.server.entity.Backup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BackupRepository extends JpaRepository<Backup, Integer> {

    List<Backup> findAllByOrderByCreatedAtDesc();

    List<Backup> findByCreatedByOrderByCreatedAtDesc(Integer createdBy);

    List<Backup> findByStatus(Backup.BackupStatus status);
}
