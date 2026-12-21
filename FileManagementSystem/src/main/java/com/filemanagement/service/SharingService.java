package com.filemanagement.service;

import com.filemanagement.dao.ActivityLogDao;
import com.filemanagement.dao.FileDao;
import com.filemanagement.dao.PermissionDao;
import com.filemanagement.dao.SharingDao;
import com.filemanagement.model.ActivityLog;
import com.filemanagement.model.FilePermission;
import com.filemanagement.model.FileRecord;
import com.filemanagement.model.User;

import java.sql.SQLException;

public class SharingService {

    private final SharingDao sharingDao = new SharingDao();
    private final PermissionDao permissionDao = new PermissionDao();
    private final FileDao fileDao = new FileDao();
    private final ActivityLogDao activityLogDao = new ActivityLogDao();

    public boolean shareFileWithUser(int fileId, int targetUserId, User granter,
                                     boolean canView, boolean canDownload, boolean canEdit, boolean canDelete, boolean canShare) throws Exception {
        FileRecord file = fileDao.findById(fileId);
        if (file == null) {
            throw new IllegalArgumentException("File not found.");
        }

        // 1. Save sharing record
        boolean shared = sharingDao.shareFile(fileId, granter.getId(), targetUserId);

        // 2. Save permission record
        FilePermission perm = new FilePermission();
        perm.setFileId(fileId);
        perm.setUserId(targetUserId);
        perm.setCanView(canView);
        perm.setCanDownload(canDownload);
        perm.setCanEdit(canEdit);
        perm.setCanDelete(canDelete);
        perm.setCanShare(canShare);
        perm.setGrantedBy(granter.getId());
        permissionDao.saveOrUpdate(perm);

        // 3. Activity Log
        activityLogDao.log(new ActivityLog(
            granter.getId(), "SHARE", "FILE", fileId, file.getFilename(),
            "Shared with user ID " + targetUserId + " (View:" + canView + ", DL:" + canDownload + ", Edit:" + canEdit + ")"
        ));

        // 4. Send Notification
        new NotificationService().sendNotification(
            targetUserId, "File Shared With You", 
            granter.getFullName() + " shared '" + file.getFilename() + "' with you.", "SHARE"
        );

        return shared;
    }

    public boolean revokeShare(int fileId, int targetUserId, User granter) throws Exception {
        FileRecord file = fileDao.findById(fileId);
        sharingDao.revokeShare(fileId, targetUserId);
        permissionDao.revoke(fileId, targetUserId);

        activityLogDao.log(new ActivityLog(
            granter.getId(), "PERMISSION_CHANGE", "FILE", fileId, file != null ? file.getFilename() : "File #" + fileId,
            "Revoked sharing access for user ID " + targetUserId
        ));

        new NotificationService().sendNotification(
            targetUserId, "File Access Revoked",
            granter.getFullName() + " revoked your access to " + (file != null ? file.getFilename() : "file #" + fileId), "PERMISSION"
        );
        return true;
    }
}
