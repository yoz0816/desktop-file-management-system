package com.filemanagement.server.repository;

import com.filemanagement.server.entity.FileVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FileVersionRepository extends JpaRepository<FileVersion, Integer> {

    List<FileVersion> findByFileIdOrderByVersionNumberDesc(Integer fileId);

    Optional<FileVersion> findByFileIdAndVersionNumber(Integer fileId, Integer versionNumber);

    @Query("SELECT COALESCE(MAX(fv.versionNumber), 0) FROM FileVersion fv WHERE fv.fileId = :fileId")
    Integer findMaxVersionNumber(@Param("fileId") Integer fileId);
}
