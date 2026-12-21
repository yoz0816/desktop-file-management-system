package com.filemanagement.server.repository;

import com.filemanagement.server.entity.TrashItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TrashRepository extends JpaRepository<TrashItem, Integer> {

    List<TrashItem> findByDeletedByOrderByDeletedAtDesc(Integer deletedBy);

    Optional<TrashItem> findByItemTypeAndItemId(TrashItem.ItemType itemType, Integer itemId);
}
