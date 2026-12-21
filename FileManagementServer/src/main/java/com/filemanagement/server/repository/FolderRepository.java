package com.filemanagement.server.repository;

import com.filemanagement.server.entity.Folder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FolderRepository extends JpaRepository<Folder, Integer> {

    List<Folder> findByParentIdAndOwnerIdAndIsDeletedFalse(Integer parentId, Integer ownerId);

    @Query("SELECT f FROM Folder f WHERE f.parentId IS NULL AND f.ownerId = :ownerId AND f.isDeleted = false")
    List<Folder> findRootFoldersByOwnerId(@Param("ownerId") Integer ownerId);

    List<Folder> findByOwnerIdAndIsDeletedFalse(Integer ownerId);

    @Query("SELECT f FROM Folder f WHERE f.ownerId = :ownerId AND f.isDeleted = false " +
           "AND LOWER(f.name) LIKE LOWER(CONCAT('%', :query, '%'))")
    List<Folder> searchByName(@Param("ownerId") Integer ownerId, @Param("query") String query);

    @Query("SELECT COUNT(f) FROM Folder f WHERE f.ownerId = :ownerId AND f.isDeleted = false")
    Long countByOwner(@Param("ownerId") Integer ownerId);
}
