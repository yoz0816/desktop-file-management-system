package com.filemanagement.server.repository;

import com.filemanagement.server.entity.FileRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface FileRepository extends JpaRepository<FileRecord, Integer> {

    List<FileRecord> findByOwnerIdAndIsDeletedFalse(Integer ownerId);

    List<FileRecord> findByFolderIdAndOwnerIdAndIsDeletedFalse(Integer folderId, Integer ownerId);

    @Query("SELECT f FROM FileRecord f WHERE f.folderId IS NULL AND f.ownerId = :ownerId AND f.isDeleted = false")
    List<FileRecord> findRootFilesByOwnerId(@Param("ownerId") Integer ownerId);

    List<FileRecord> findByOwnerIdAndIsDeletedTrue(Integer ownerId);

    @Query("SELECT f FROM FileRecord f WHERE f.ownerId = :ownerId AND f.isDeleted = false " +
           "AND (LOWER(f.filename) LIKE LOWER(CONCAT('%', :query, '%')))")
    List<FileRecord> searchByFilename(@Param("ownerId") Integer ownerId, @Param("query") String query);

    @Query("SELECT f FROM FileRecord f WHERE f.ownerId = :ownerId AND f.isDeleted = false " +
           "AND f.fileCategory = :category")
    List<FileRecord> findByCategory(@Param("ownerId") Integer ownerId,
                                    @Param("category") FileRecord.FileCategory category);

    @Query("SELECT COALESCE(SUM(f.fileSize), 0) FROM FileRecord f WHERE f.ownerId = :ownerId AND f.isDeleted = false")
    Long calculateUsedStorage(@Param("ownerId") Integer ownerId);

    @Query("SELECT COUNT(f) FROM FileRecord f WHERE f.ownerId = :ownerId AND f.isDeleted = false")
    Long countByOwner(@Param("ownerId") Integer ownerId);

    @Query("SELECT f FROM FileRecord f WHERE f.isDeleted = false AND f.expiresAt IS NOT NULL AND f.expiresAt <= :now")
    List<FileRecord> findExpiredActiveFiles(@Param("now") LocalDateTime now);
}
