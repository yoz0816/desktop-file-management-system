package com.filemanagement.service;

import com.filemanagement.dao.ActivityLogDao;
import com.filemanagement.dao.FolderDao;
import com.filemanagement.dao.TrashDao;
import com.filemanagement.model.ActivityLog;
import com.filemanagement.model.Folder;
import com.filemanagement.model.TrashItem;
import com.filemanagement.model.User;

import java.sql.SQLException;
import java.util.List;

public class FolderService {

    private final FolderDao folderDao = new FolderDao();
    private final TrashDao trashDao = new TrashDao();
    private final ActivityLogDao activityLogDao = new ActivityLogDao();

    public Folder createFolder(String folderName, Integer parentFolderId, User user) throws Exception {
        if (folderName == null || folderName.trim().isEmpty()) {
            throw new IllegalArgumentException("Folder name cannot be empty.");
        }

        if (com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
            return new com.filemanagement.api.FolderApiService().createFolder(folderName.trim(), parentFolderId);
        }

        String path = "/" + folderName.trim();
        if (parentFolderId != null) {
            Folder parent = folderDao.findById(parentFolderId);
            if (parent != null) {
                path = parent.getPath() + "/" + folderName.trim();
            }
        }

        Folder folder = new Folder();
        folder.setName(folderName.trim());
        folder.setParentId(parentFolderId);
        folder.setOwnerId(user.getId());
        folder.setPath(path);

        boolean created = folderDao.createFolder(folder);
        if (created) {
            activityLogDao.log(new ActivityLog(
                user.getId(), "UPLOAD", "FOLDER", folder.getId(), folder.getName(), "Created folder: " + path
            ));
            return folder;
        }
        throw new SQLException("Failed to create folder in database.");
    }

    public List<Folder> getSubfolders(Integer parentFolderId, int ownerId) throws SQLException {
        return folderDao.findByOwnerAndParent(ownerId, parentFolderId);
    }

    public boolean renameFolder(int folderId, String newName, User user) throws Exception {
        Folder folder = folderDao.findById(folderId);
        if (folder == null) return false;

        String oldPath = folder.getPath();
        String parentPath = oldPath.contains("/") ? oldPath.substring(0, oldPath.lastIndexOf("/")) : "";
        String newPath = parentPath + "/" + newName.trim();

        boolean updated = folderDao.renameFolder(folderId, newName.trim(), newPath);
        if (updated) {
            activityLogDao.log(new ActivityLog(
                user.getId(), "RENAME", "FOLDER", folderId, newName, "Renamed folder from " + folder.getName()
            ));
        }
        return updated;
    }

    public boolean moveToTrash(Folder folder, User user) throws Exception {
        boolean deleted = folderDao.softDeleteFolder(folder.getId());
        if (deleted) {
            trashDao.addToTrash(new TrashItem(
                "FOLDER", folder.getId(), folder.getName(), folder.getPath(), user.getId()
            ));
            activityLogDao.log(new ActivityLog(
                user.getId(), "DELETE", "FOLDER", folder.getId(), folder.getName(), "Moved folder to trash"
            ));
        }
        return deleted;
    }

    public boolean restoreFolder(int trashId, int folderId, User user) throws Exception {
        boolean restored = folderDao.restoreFolder(folderId);
        if (restored) {
            trashDao.removeFromTrash(trashId);
            activityLogDao.log(new ActivityLog(
                user.getId(), "RESTORE", "FOLDER", folderId, "Folder #" + folderId, "Restored folder from trash"
            ));
        }
        return restored;
    }

    public boolean deletePermanently(int trashId, int folderId, User user) throws Exception {
        trashDao.removeFromTrash(trashId);
        boolean deleted = folderDao.deletePermanent(folderId);
        activityLogDao.log(new ActivityLog(
            user.getId(), "DELETE", "FOLDER", folderId, "Folder #" + folderId, "Permanently deleted folder"
        ));
        return deleted;
    }
}
