package com.filemanagement.server.controller;

import com.filemanagement.server.dto.ApiResponse;
import com.filemanagement.server.dto.TagDto;
import com.filemanagement.server.entity.User;
import com.filemanagement.server.repository.UserRepository;
import com.filemanagement.server.service.TagService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST controller for tag operations.
 */
@RestController
@RequestMapping("/api/tags")
public class TagController {

    private final TagService tagService;
    private final UserRepository userRepository;

    public TagController(TagService tagService, UserRepository userRepository) {
        this.tagService = tagService;
        this.userRepository = userRepository;
    }

    /**
     * GET /api/tags
     * Get all tags for the current user.
     */
    @GetMapping
    public ResponseEntity<?> getUserTags(Authentication authentication) {
        Integer userId = getUserId(authentication);
        List<TagDto> tags = tagService.getUserTags(userId);
        return ResponseEntity.ok(tags);
    }

    /**
     * POST /api/tags
     * Create a new tag.
     */
    @PostMapping
    public ResponseEntity<?> createTag(
            @RequestBody Map<String, String> body,
            Authentication authentication) {
        try {
            Integer userId = getUserId(authentication);
            TagDto result = tagService.createTag(userId, body.get("name"), body.get("color"));
            return ResponseEntity.ok(ApiResponse.ok("Tag created", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * PUT /api/tags/{id}
     * Update a tag.
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateTag(
            @PathVariable Integer id,
            @RequestBody Map<String, String> body,
            Authentication authentication) {
        try {
            Integer userId = getUserId(authentication);
            TagDto result = tagService.updateTag(id, userId, body.get("name"), body.get("color"));
            return ResponseEntity.ok(ApiResponse.ok("Tag updated", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * DELETE /api/tags/{id}
     * Delete a tag.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteTag(
            @PathVariable Integer id,
            Authentication authentication) {
        try {
            Integer userId = getUserId(authentication);
            tagService.deleteTag(id, userId);
            return ResponseEntity.ok(ApiResponse.ok("Tag deleted"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * POST /api/tags/assign
     * Assign tags to a file.
     */
    @PostMapping("/assign")
    public ResponseEntity<?> assignTags(
            @RequestBody Map<String, Object> body,
            Authentication authentication) {
        try {
            Integer userId = getUserId(authentication);
            Integer fileId = Integer.parseInt(body.get("fileId").toString());
            @SuppressWarnings("unchecked")
            List<Integer> tagIds = ((List<?>) body.get("tagIds")).stream()
                    .map(o -> Integer.parseInt(o.toString()))
                    .toList();

            tagService.assignTagsToFile(fileId, tagIds, userId);
            return ResponseEntity.ok(ApiResponse.ok("Tags assigned"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    private Integer getUserId(Authentication authentication) {
        String username = authentication.getName();
        return userRepository.findByUsername(username)
                .map(User::getId)
                .orElseThrow(() -> new RuntimeException("User not found: " + username));
    }
}
