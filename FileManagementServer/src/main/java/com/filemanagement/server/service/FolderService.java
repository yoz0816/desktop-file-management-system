package com.filemanagement.server.service;

import com.filemanagement.server.dto.FolderDto;
import com.filemanagement.server.entity.ActivityLog;
import com.filemanagement.server.entity.Folder;
import com.filemanagement.server.entity.TrashItem;
import com.filemanagement.server.repository.ActivityLogRepository;
import com.filemanagement.server.repository.FolderRepository;
import com.filemanagement.server.repository.TrashRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Folder service handling CRUD operations on folder hierarchy.
 */
@Service
public class FolderService {

    private final FolderRepository folderRepository;
    private final TrashRepository trashRepository;
    private final ActivityLogRepository activityLogRepository;

    public FolderService(FolderRepository folderRepository,
                         TrashRepository trashRepository,
                         ActivityLogRepository activityLogRepository) {
        this.folderRepository = folderRepository;
        this.trashRepository = trashRepository;
        this.activityLogRepository = activityLogRepository;
    }

    /**
     * List folders in a parent (or root if parentId is null).
     */
    public List<FolderDto> listFolders(Integer ownerId, Integer parentId) {
        List<Folder> folders;
        if (parentId == null) {
            folders = folderRepository.findRootFoldersByOwnerId(ownerId);
        } else {
            folders = folderRepository.findByParentIdAndOwnerIdAndIsDeletedFalse(parentId, ownerId);
        }
        return folders.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    /**
     * Get a specific folder.
     */
    public FolderDto getFolder(Integer folderId) {
        Folder folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new RuntimeException("Folder not found"));
        return mapToDto(folder);
    }

    /**
     * Create a new folder.
     */
    @Transactional
    public FolderDto createFolder(String name, Integer parentId, Integer ownerId) {
        // Build path
        String path;
        if (parentId == null) {
            path = "/" + name;
        } else {
            Folder parent = folderRepository.findById(parentId)
                    .orElseThrow(() -> new RuntimeException("Parent folder not found"));
            path = parent.getPath() + "/" + name;
        }

        Folder folder = new Folder();
        folder.setName(name);
        folder.setParentId(parentId);
        folder.setOwnerId(ownerId);
        folder.setPath(path);
        folder.setIsDeleted(false);

        Folder saved = folderRepository.save(folder);

        // Log
        ActivityLog log = new ActivityLog();
        log.setUserId(ownerId);
        log.setAction(ActivityLog.ActionType.UPLOAD);
        log.setTargetType(ActivityLog.TargetType.FOLDER);
        log.setTargetId(saved.getId());
        log.setTargetName(name);
        log.setDetails("Folder created: " + path);
        activityLogRepository.save(log);

        return mapToDto(saved);
    }

    /**
     * Rename a folder.
     */
    @Transactional
    public FolderDto renameFolder(Integer folderId, String newName, Integer userId) {
        Folder folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new RuntimeException("Folder not found"));

        if (!folder.getOwnerId().equals(userId)) {
            throw new RuntimeException("Access denied");
        }

        String oldName = folder.getName();
        folder.setName(newName);
        // Update path
        String oldPath = folder.getPath();
        String newPath = oldPath.substring(0, oldPath.lastIndexOf("/") + 1) + newName;
        folder.setPath(newPath);

        Folder saved = folderRepository.save(folder);

        ActivityLog log = new ActivityLog();
        log.setUserId(userId);
        log.setAction(ActivityLog.ActionType.RENAME);
        log.setTargetType(ActivityLog.TargetType.FOLDER);
        log.setTargetId(folderId);
        log.setTargetName(newName);
        log.setDetails("Renamed from '" + oldName + "' to '" + newName + "'");
        activityLogRepository.save(log);

        return mapToDto(saved);
    }

    /**
     * Soft-delete a folder (move to trash).
     */
    @Transactional
    public void deleteFolder(Integer folderId, Integer userId) {
        Folder folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new RuntimeException("Folder not found"));

        if (!folder.getOwnerId().equals(userId)) {
            throw new RuntimeException("Access denied");
        }

        folder.setIsDeleted(true);
        folderRepository.save(folder);

        TrashItem trash = new TrashItem();
        trash.setItemType(TrashItem.ItemType.FOLDER);
        trash.setItemId(folderId);
        trash.setOriginalName(folder.getName());
        trash.setOriginalPath(folder.getPath());
        trash.setDeletedBy(userId);
        trashRepository.save(trash);

        ActivityLog log = new ActivityLog();
        log.setUserId(userId);
        log.setAction(ActivityLog.ActionType.DELETE);
        log.setTargetType(ActivityLog.TargetType.FOLDER);
        log.setTargetId(folderId);
        log.setTargetName(folder.getName());
        log.setDetails("Folder moved to trash");
        activityLogRepository.save(log);
    }

    private FolderDto mapToDto(Folder folder) {
        FolderDto dto = new FolderDto();
        dto.setId(folder.getId());
        dto.setName(folder.getName());
        dto.setParentId(folder.getParentId());
        dto.setOwnerId(folder.getOwnerId());
        dto.setPath(folder.getPath());
        dto.setCreatedAt(folder.getCreatedAt());
        dto.setUpdatedAt(folder.getUpdatedAt());
        return dto;
    }
}
