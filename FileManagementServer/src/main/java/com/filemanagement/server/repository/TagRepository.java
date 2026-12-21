package com.filemanagement.server.repository;

import com.filemanagement.server.entity.Tag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TagRepository extends JpaRepository<Tag, Integer> {

    List<Tag> findByUserId(Integer userId);

    Optional<Tag> findByUserIdAndName(Integer userId, String name);

    boolean existsByUserIdAndName(Integer userId, String name);
}
