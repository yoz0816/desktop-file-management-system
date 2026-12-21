package com.filemanagement.server.repository;

import com.filemanagement.server.entity.ActivityLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ActivityLogRepository extends JpaRepository<ActivityLog, Integer> {

    Page<ActivityLog> findByUserIdOrderByTimestampDesc(Integer userId, Pageable pageable);

    Page<ActivityLog> findAllByOrderByTimestampDesc(Pageable pageable);

    List<ActivityLog> findByUserIdAndActionOrderByTimestampDesc(Integer userId, ActivityLog.ActionType action);

    List<ActivityLog> findTop50ByOrderByTimestampDesc();

    List<ActivityLog> findTop100ByOrderByTimestampDesc();

    List<ActivityLog> findTop50ByUserIdOrderByTimestampDesc(Integer userId);
}
