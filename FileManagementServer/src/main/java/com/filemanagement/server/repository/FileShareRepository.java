package com.filemanagement.server.repository;

import com.filemanagement.server.entity.FileShare;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FileShareRepository extends JpaRepository<FileShare, Integer> {

    List<FileShare> findBySharedWithUserIdAndStatus(Integer sharedWithUserId, FileShare.ShareStatus status);

    List<FileShare> findBySharedByUserIdAndStatus(Integer sharedByUserId, FileShare.ShareStatus status);

    List<FileShare> findByFileIdAndStatus(Integer fileId, FileShare.ShareStatus status);

    Optional<FileShare> findByFileIdAndSharedByUserIdAndSharedWithUserId(
            Integer fileId, Integer sharedByUserId, Integer sharedWithUserId);

    boolean existsByFileIdAndSharedWithUserIdAndStatus(
            Integer fileId, Integer sharedWithUserId, FileShare.ShareStatus status);
}
