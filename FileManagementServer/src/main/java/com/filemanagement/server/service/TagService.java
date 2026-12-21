package com.filemanagement.server.service;

import com.filemanagement.server.dto.FileDto;
import com.filemanagement.server.dto.TagDto;
import com.filemanagement.server.entity.*;
import com.filemanagement.server.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Tag service handling tag CRUD and file-tag assignments.
 */
@Service
public class TagService {

    private final TagRepository tagRepository;
    private final FileRepository fileRepository;
    private final ActivityLogRepository activityLogRepository;

    public TagService(TagRepository tagRepository,
                      FileRepository fileRepository,
                      ActivityLogRepository activityLogRepository) {
        this.tagRepository = tagRepository;
        this.fileRepository = fileRepository;
        this.activityLogRepository = activityLogRepository;
    }

    /**
     * Get all tags for a user.
     */
    public List<TagDto> getUserTags(Integer userId) {
        return tagRepository.findByUserId(userId).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    /**
     * Create a new tag.
     */
    @Transactional
    public TagDto createTag(Integer userId, String name, String color) {
        if (tagRepository.existsByUserIdAndName(userId, name)) {
            throw new RuntimeException("Tag '" + name + "' already exists");
        }

        Tag tag = new Tag(userId, name, color != null ? color : "#3b82f6");
        Tag saved = tagRepository.save(tag);

        ActivityLog log = new ActivityLog();
        log.setUserId(userId);
        log.setAction(ActivityLog.ActionType.TAG_CREATE);
        log.setTargetType(ActivityLog.TargetType.FILE);
        log.setTargetId(saved.getTagId());
        log.setTargetName(name);
        log.setDetails("Tag created: " + name);
        activityLogRepository.save(log);

        return mapToDto(saved);
    }

    /**
     * Update a tag (name and/or color).
     */
    @Transactional
    public TagDto updateTag(Integer tagId, Integer userId, String name, String color) {
        Tag tag = tagRepository.findById(tagId)
                .orElseThrow(() -> new RuntimeException("Tag not found"));

        if (!tag.getUserId().equals(userId)) {
            throw new RuntimeException("Access denied");
        }

        if (name != null) tag.setName(name);
        if (color != null) tag.setColor(color);

        Tag saved = tagRepository.save(tag);

        ActivityLog log = new ActivityLog();
        log.setUserId(userId);
        log.setAction(ActivityLog.ActionType.TAG_UPDATE);
        log.setTargetType(ActivityLog.TargetType.FILE);
        log.setTargetId(tagId);
        log.setTargetName(saved.getName());
        log.setDetails("Tag updated");
        activityLogRepository.save(log);

        return mapToDto(saved);
    }

    /**
     * Delete a tag.
     */
    @Transactional
    public void deleteTag(Integer tagId, Integer userId) {
        Tag tag = tagRepository.findById(tagId)
                .orElseThrow(() -> new RuntimeException("Tag not found"));

        if (!tag.getUserId().equals(userId)) {
            throw new RuntimeException("Access denied");
        }

        tagRepository.delete(tag);

        ActivityLog log = new ActivityLog();
        log.setUserId(userId);
        log.setAction(ActivityLog.ActionType.TAG_DELETE);
        log.setTargetType(ActivityLog.TargetType.FILE);
        log.setTargetId(tagId);
        log.setTargetName(tag.getName());
        log.setDetails("Tag deleted");
        activityLogRepository.save(log);
    }

    /**
     * Assign tags to a file.
     */
    @Transactional
    public void assignTagsToFile(Integer fileId, List<Integer> tagIds, Integer userId) {
        FileRecord file = fileRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("File not found"));

        Set<Tag> tags = new HashSet<>(tagRepository.findAllById(tagIds));
        file.setTags(tags);
        fileRepository.save(file);

        ActivityLog log = new ActivityLog();
        log.setUserId(userId);
        log.setAction(ActivityLog.ActionType.TAGS_UPDATED);
        log.setTargetType(ActivityLog.TargetType.FILE);
        log.setTargetId(fileId);
        log.setTargetName(file.getFilename());
        log.setDetails("Tags updated: " + tags.stream().map(Tag::getName).collect(Collectors.joining(", ")));
        activityLogRepository.save(log);
    }

    private TagDto mapToDto(Tag tag) {
        TagDto dto = new TagDto();
        dto.setTagId(tag.getTagId());
        dto.setName(tag.getName());
        dto.setColor(tag.getColor());
        dto.setCreatedAt(tag.getCreatedAt());
        return dto;
    }
}
