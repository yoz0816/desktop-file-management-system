package com.filemanagement.controller;

import com.filemanagement.App;
import com.filemanagement.dao.*;
import com.filemanagement.model.*;
import com.filemanagement.service.*;
import com.filemanagement.util.PasswordUtil;
import com.filemanagement.util.ZipUtil;
import com.filemanagement.util.FileCryptoUtil;
import javafx.application.Platform;
import java.time.format.DateTimeFormatter;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.awt.Desktop;
import java.io.ByteArrayInputStream;
import java.util.prefs.Preferences;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.io.File;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.Stack;

public class DashboardController {

    // Sidebar User Profile
    @FXML
    private Label userNameLabel;
    @FXML
    private Label userRoleBadge;
    @FXML
    private Label quotaTextLabel;
    @FXML
    private ProgressBar quotaProgressBar;

    // Navigation Buttons
    @FXML
    private Button navDashboard;
    @FXML
    private Button navMyFiles;
    @FXML
    private Button navShared;
    @FXML
    private Button navFavorites;
    @FXML
    private Button navRecent;
    @FXML
    private Button navTrash;
    @FXML
    private Button navStorage;
    @FXML
    private Button navSettings;
    @FXML
    private Button navPdf;
    @FXML
    private Button navDocs;
    @FXML
    private Button navImages;
    @FXML
    private Button navVideos;
    @FXML
    private Button navSpreadsheets;
    @FXML
    private Separator adminSectionSeparator;
    @FXML
    private Label adminSectionLabel;
    @FXML
    private Button btnDashViewAllActivities;
    @FXML
    private Button navActivity;
    @FXML
    private Button navUsers;
    @FXML
    private Button navBackups;
    @FXML
    private Button navHealth;

    // Top Toolbar
    @FXML
    private Label viewTitleLabel;
    @FXML
    private Label currentPathLabel;
    @FXML
    private TextField searchField;
    @FXML
    private ComboBox<Tag> cmbTagFilter;
    @FXML
    private Button btnToggleAdvancedFilter;
    @FXML
    private Button btnManageAllTags;
    @FXML
    private VBox advancedFilterPanel;
    @FXML
    private ComboBox<String> cmbExtFilter;
    @FXML
    private ComboBox<String> cmbSizeFilter;
    @FXML
    private ComboBox<String> cmbDateFilter;
    @FXML
    private HBox customDateRangeBox;
    @FXML
    private DatePicker dpStartDate;
    @FXML
    private DatePicker dpEndDate;
    @FXML
    private ComboBox<String> cmbSecurityFilter;
    @FXML
    private ComboBox<String> cmbSortFilter;
    @FXML
    private Button btnResetFilters;
    @FXML
    private FlowPane activeFilterChipsPane;
    @FXML
    private Label notifBadgeLabel;
    @FXML
    private Label topUserNameLabel;
    @FXML
    private Label topUserRoleBadge;
    @FXML
    private ImageView topProfileAvatarView;
    @FXML
    private Label topProfileFallbackIcon;
    @FXML
    private FlowPane actionToolbar;
    @FXML
    private Button btnUpload;
    @FXML
    private Button btnNewFolder;
    @FXML
    private Button btnPreview;
    @FXML
    private Button btnDownload;
    @FXML
    private Button btnFavorite;
    @FXML
    private Button btnManageTags;
    @FXML
    private Button btnZip;
    @FXML
    private Button btnVersions;
    @FXML
    private Button btnShare;
    @FXML
    private Button btnRename;
    @FXML
    private Button btnEncrypt;
    @FXML
    private Button btnDecrypt;
    @FXML
    private Button btnDelete;
    @FXML
    private Button btnNotifications;
    @FXML
    private Button btnLiveChat;
    @FXML
    private Button btnAbout;
    @FXML
    private Button btnRefresh;
    @FXML
    private HBox statusBannerBox;
    @FXML
    private Label statusBannerIcon;
    @FXML
    private Label statusBanner;
    @FXML
    private Label itemCountLabel;
    @FXML
    private Label recentCountLabel;

    // View Containers (StackPane)
    @FXML
    private VBox dashboardView;
    @FXML
    private VBox filesView;
    @FXML
    private VBox recentView;
    @FXML
    private VBox trashView;
    @FXML
    private VBox activityView;
    @FXML
    private VBox usersView;
    @FXML
    private VBox backupsView;
    @FXML
    private VBox healthView;
    @FXML
    private VBox storageView;
    @FXML
    private VBox settingsView;

    // Dashboard View Components
    @FXML
    private Label dashTotalFilesLabel;
    @FXML
    private Label dashTotalFoldersLabel;
    @FXML
    private Label dashStorageUsedLabel;
    @FXML
    private TableView<ItemEntry> dashRecentTable;
    @FXML
    private TableColumn<ItemEntry, String> colDashName;
    @FXML
    private TableColumn<ItemEntry, String> colDashType;
    @FXML
    private TableColumn<ItemEntry, String> colDashModified;
    @FXML
    private VBox dashActivitiesContainer;

    // Storage View Components
    @FXML
    private ProgressBar storageAnalysisProgressBar;
    @FXML
    private Label storageAnalysisQuotaLabel;
    @FXML
    private VBox categoryBreakdownContainer;

    // Settings & Profile View Components
    @FXML
    private ImageView profileAvatarView;
    @FXML
    private Label profileAvatarFallback;
    @FXML
    private Button btnRemoveMyAvatar;
    @FXML
    private Label profileFullNameLabel;
    @FXML
    private Label profileRoleBadge;
    @FXML
    private Label profileUsernameLabel;
    @FXML
    private Label profileEmailLabel;
    @FXML
    private Label profileStatusLabel;
    @FXML
    private Label profileQuotaLabel;
    @FXML
    private Label profileUsedLabel;

    // Theme & Background Appearance
    @FXML
    private BorderPane rootBorderPane;
    @FXML
    private VBox mainContentContainer;
    @FXML
    private ColorPicker themeBgColorPicker;
    @FXML
    private Label themeStatusLabel;
    @FXML
    private Button btnThemeLight;
    @FXML
    private Button btnThemeDark;
    @FXML
    private Button btnThemeSlate;

    @FXML
    private PasswordField settingsCurrentPass;
    @FXML
    private PasswordField settingsNewPass;
    @FXML
    private PasswordField settingsConfirmPass;
    @FXML
    private TableView<LoginHistory> loginHistoryTable;
    @FXML
    private TableColumn<LoginHistory, String> colLhTime;
    @FXML
    private TableColumn<LoginHistory, String> colLhStatus;
    @FXML
    private TableColumn<LoginHistory, String> colLhIp;
    @FXML
    private TableColumn<LoginHistory, String> colLhDuration;

    // Health diagnostics labels
    @FXML
    private Label healthJvmMemoryLabel;
    @FXML
    private Label healthJavaVersionLabel;
    @FXML
    private Label healthOsLabel;
    @FXML
    private Label healthDiskLabel;
    @FXML
    private Label healthActiveDbLabel;
    @FXML
    private Label healthDbLatencyLabel;
    @FXML
    private Label healthCountsLabel;
    @FXML
    private Label healthCategoryLabel;

    // 1. Files Table
    @FXML
    private TableView<ItemEntry> filesTable;
    @FXML
    private TableColumn<ItemEntry, Void> colStar;
    @FXML
    private TableColumn<ItemEntry, String> colName;
    @FXML
    private TableColumn<ItemEntry, Void> colTags;
    @FXML
    private TableColumn<ItemEntry, String> colCategory;
    @FXML
    private TableColumn<ItemEntry, String> colSize;
    @FXML
    private TableColumn<ItemEntry, String> colOwner;
    @FXML
    private TableColumn<ItemEntry, String> colModified;

    // Recently Accessed Files Table
    @FXML
    private TableView<RecentFile> recentTable;
    @FXML
    private TableColumn<RecentFile, String> colRecentName;
    @FXML
    private TableColumn<RecentFile, String> colRecentAction;
    @FXML
    private TableColumn<RecentFile, String> colRecentCategory;
    @FXML
    private TableColumn<RecentFile, String> colRecentSize;
    @FXML
    private TableColumn<RecentFile, String> colRecentTime;

    // 2. Trash Table
    @FXML
    private TableView<TrashItem> trashTable;
    @FXML
    private TableColumn<TrashItem, String> colTrashType;
    @FXML
    private TableColumn<TrashItem, String> colTrashName;
    @FXML
    private TableColumn<TrashItem, String> colTrashPath;
    @FXML
    private TableColumn<TrashItem, String> colTrashDeletedBy;
    @FXML
    private TableColumn<TrashItem, String> colTrashDate;

    // 3. Activity Table
    @FXML
    private CheckBox chkAllowManagersActivity;
    @FXML
    private CheckBox chkUsersAllowManagersActivity;
    @FXML
    private TableView<ActivityLog> activityTable;
    @FXML
    private TableColumn<ActivityLog, String> colLogTime;
    @FXML
    private TableColumn<ActivityLog, String> colLogUser;
    @FXML
    private TableColumn<ActivityLog, String> colLogAction;
    @FXML
    private TableColumn<ActivityLog, String> colLogTargetType;
    @FXML
    private TableColumn<ActivityLog, String> colLogTargetName;
    @FXML
    private TableColumn<ActivityLog, String> colLogDetails;

    // 4. Users Table
    @FXML
    private TableView<User> usersTable;
    @FXML
    private TableColumn<User, Integer> colUserId;
    @FXML
    private TableColumn<User, String> colUserAvatar;
    @FXML
    private TableColumn<User, String> colUserUsername;
    @FXML
    private TableColumn<User, String> colUserFullName;
    @FXML
    private TableColumn<User, String> colUserEmail;
    @FXML
    private TableColumn<User, String> colUserRole;
    @FXML
    private TableColumn<User, String> colUserStatus;
    @FXML
    private TableColumn<User, String> colUserStorage;

    // 5. Backups Table
    @FXML
    private TableView<BackupRecord> backupsTable;
    @FXML
    private TableColumn<BackupRecord, String> colBackupName;
    @FXML
    private TableColumn<BackupRecord, String> colBackupType;
    @FXML
    private TableColumn<BackupRecord, String> colBackupSize;
    @FXML
    private TableColumn<BackupRecord, String> colBackupStatus;
    @FXML
    private TableColumn<BackupRecord, String> colBackupCreatedBy;
    @FXML
    private TableColumn<BackupRecord, String> colBackupDate;

    // Services & DAOs
    private final FileDao fileDao = new FileDao();
    private final FolderDao folderDao = new FolderDao();
    private final UserDao userDao = new UserDao();
    private final TrashDao trashDao = new TrashDao();
    private final ActivityLogDao activityLogDao = new ActivityLogDao();
    private final BackupDao backupDao = new BackupDao();
    private final FavoriteDao favoriteDao = new FavoriteDao();
    private final RecentFileDao recentFileDao = new RecentFileDao();
    private final TagDao tagDao = new TagDao();
    private final LoginHistoryDao loginHistoryDao = new LoginHistoryDao();
    private final FileStorageService storageService = new FileStorageService();
    private final FolderService folderService = new FolderService();
    private final SharingService sharingService = new SharingService();
    private final BackupService backupService = new BackupService();
    private final NotificationService notificationService = new NotificationService();
    private final FileVersionService versionService = new FileVersionService();
    private final SystemHealthService healthService = new SystemHealthService();

    // State
    private User currentUser;
    private Integer currentFolderId = null;
    private final Stack<Folder> folderBreadcrumbs = new Stack<>();
    private final ObservableList<ItemEntry> masterItemList = FXCollections.observableArrayList();
    private FilteredList<ItemEntry> filteredItemList;
    private SortedList<ItemEntry> sortedItemList;
    private String currentView = "DASHBOARD";
    private boolean managersActivityAllowed = false;
    private boolean updatingManagerToggle = false;

    @FXML
    public void initialize() {
        this.currentUser = SessionManager.getInstance().getCurrentUser();
        if (currentUser == null) {
            handleSignOut(null);
            return;
        }

        setupUserProfile();
        setupRoleAccess();
        setupTableColumns();
        setupTableInteractions();
        setupSearchFilter();
        setupTagFilterComboBox();
        setupAdvancedFilterControls();

        if (btnNotifications != null)
            btnNotifications.setTooltip(new Tooltip("Notifications"));
        if (btnLiveChat != null)
            btnLiveChat.setTooltip(new Tooltip("Live Communication & WebRTC"));
        if (btnAbout != null)
            btnAbout.setTooltip(new Tooltip("About SecureFMS"));
        if (btnRefresh != null)
            btnRefresh.setTooltip(new Tooltip("Refresh"));

        Platform.runLater(this::setupThemePreferences);

        // Setup real-time WebSocket event listeners
        try {
            com.filemanagement.websocket.WebSocketClient ws = com.filemanagement.websocket.WebSocketClient
                    .getInstance();
            if (!ws.isConnected()) {
                ws.connect();
            }
            ws.addFileChangeListener(change -> {
                Platform.runLater(() -> {
                    showStatus("File changes synced from server.", false);
                    loadCurrentView();
                });
            });
            ws.addNotificationListener(notif -> {
                Platform.runLater(() -> {
                    updateNotificationBadge();
                    showStatus("New notification received!", false);
                });
            });
        } catch (Exception ignored) {
        }

        // Default initial view: display My Files directly on the desktop
        handleNavMyFiles(null);
    }

    private void setupUserProfile() {
        if (userNameLabel != null)
            userNameLabel.setText(currentUser.getFullName());
        if (userRoleBadge != null) {
            userRoleBadge.setText(currentUser.getRoleName());
            userRoleBadge.getStyleClass().clear();
            if (currentUser.isAdmin()) {
                userRoleBadge.getStyleClass().add("role-badge-admin");
            } else if (currentUser.isManager()) {
                userRoleBadge.getStyleClass().add("role-badge-manager");
            } else {
                userRoleBadge.getStyleClass().add("role-badge-user");
            }
        }

        if (topUserNameLabel != null) {
            topUserNameLabel.setText(currentUser.getFullName());
        }
        if (topUserRoleBadge != null) {
            topUserRoleBadge.setText(currentUser.getRoleName());
            if (currentUser.isAdmin()) {
                topUserRoleBadge.setStyle("-fx-font-size: 9px; -fx-font-weight: bold; -fx-text-fill: #7e22ce;");
            } else if (currentUser.isManager()) {
                topUserRoleBadge.setStyle("-fx-font-size: 9px; -fx-font-weight: bold; -fx-text-fill: #b45309;");
            } else {
                topUserRoleBadge.setStyle("-fx-font-size: 9px; -fx-font-weight: bold; -fx-text-fill: #2563eb;");
            }
        }

        updateStorageDisplay();
        refreshAvatarDisplays();
    }

    private void updateStorageDisplay() {
        quotaTextLabel.setText(currentUser.getFormattedUsedStorage() + " / " + currentUser.getFormattedQuota());
        quotaProgressBar.setProgress(currentUser.getStoragePercentage());
        updateNotificationBadge();
    }

    private void setupRoleAccess() {
        boolean isAdmin = currentUser.isAdmin();
        if (isAdmin || currentUser.isManager()) {
            refreshManagerActivityAccessFlag();
        } else {
            managersActivityAllowed = false;
        }
        boolean canViewActivity = canAccessActivityCatalog();

        if (adminSectionSeparator != null) {
            adminSectionSeparator.setVisible(canViewActivity || isAdmin);
            adminSectionSeparator.setManaged(canViewActivity || isAdmin);
        }
        if (adminSectionLabel != null) {
            adminSectionLabel.setVisible(canViewActivity || isAdmin);
            adminSectionLabel.setManaged(canViewActivity || isAdmin);
        }
        if (navActivity != null) {
            navActivity.setVisible(canViewActivity);
            navActivity.setManaged(canViewActivity);
        }
        if (btnDashViewAllActivities != null) {
            btnDashViewAllActivities.setVisible(canViewActivity);
            btnDashViewAllActivities.setManaged(canViewActivity);
        }

        navUsers.setVisible(isAdmin);
        navUsers.setManaged(isAdmin);
        navBackups.setVisible(isAdmin);
        navBackups.setManaged(isAdmin);
        navHealth.setVisible(isAdmin);
        navHealth.setManaged(isAdmin);

        syncManagerActivityCheckboxes(isAdmin);
    }

    private boolean canAccessActivityCatalog() {
        return currentUser != null && (currentUser.isAdmin() || (currentUser.isManager() && managersActivityAllowed));
    }

    private void syncManagerActivityCheckboxes(boolean isAdmin) {
        updatingManagerToggle = true;
        try {
            if (chkAllowManagersActivity != null) {
                chkAllowManagersActivity.setVisible(isAdmin);
                chkAllowManagersActivity.setManaged(isAdmin);
                chkAllowManagersActivity.setSelected(managersActivityAllowed);
            }
            if (chkUsersAllowManagersActivity != null) {
                chkUsersAllowManagersActivity.setVisible(isAdmin);
                chkUsersAllowManagersActivity.setManaged(isAdmin);
                chkUsersAllowManagersActivity.setSelected(managersActivityAllowed);
            }
        } finally {
            updatingManagerToggle = false;
        }
    }

    private void refreshManagerActivityAccessFlag() {
        if (com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
            managersActivityAllowed = new com.filemanagement.api.ActivityLogApiService().isManagersActivityAllowed();
            return;
        }
        try (java.sql.Connection conn = com.filemanagement.database.DatabaseConnection.getConnection()) {
            try (java.sql.Statement st = conn.createStatement()) {
                st.execute("CREATE TABLE IF NOT EXISTS system_settings (setting_key VARCHAR(100) PRIMARY KEY, setting_value VARCHAR(255) NULL, updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP)");
            }
            try (java.sql.PreparedStatement ps = conn.prepareStatement("SELECT setting_value FROM system_settings WHERE setting_key = 'ALLOW_MANAGERS_ACTIVITY_LOGS'")) {
                try (java.sql.ResultSet rs = ps.executeQuery()) {
                    managersActivityAllowed = rs.next() && Boolean.parseBoolean(rs.getString(1));
                }
            }
        } catch (Exception ignored) {
            managersActivityAllowed = false;
        }
    }

    @FXML
    private void handleToggleManagersActivity(ActionEvent event) {
        if (updatingManagerToggle || currentUser == null || !currentUser.isAdmin()) {
            return;
        }
        boolean desired = event != null && event.getSource() instanceof CheckBox cb
                ? cb.isSelected()
                : !managersActivityAllowed;
        try {
            if (com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
                managersActivityAllowed = new com.filemanagement.api.ActivityLogApiService()
                        .setManagersActivityAllowed(desired);
            } else {
                try (java.sql.Connection conn = com.filemanagement.database.DatabaseConnection.getConnection()) {
                    try (java.sql.Statement st = conn.createStatement()) {
                        st.execute("CREATE TABLE IF NOT EXISTS system_settings (setting_key VARCHAR(100) PRIMARY KEY, setting_value VARCHAR(255) NULL, updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP)");
                    }
                    try (java.sql.PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO system_settings (setting_key, setting_value) VALUES ('ALLOW_MANAGERS_ACTIVITY_LOGS', ?) ON DUPLICATE KEY UPDATE setting_value = VALUES(setting_value)")) {
                        ps.setString(1, String.valueOf(desired));
                        ps.executeUpdate();
                    }
                }
                managersActivityAllowed = desired;
            }
            syncManagerActivityCheckboxes(true);
            showStatus(managersActivityAllowed
                    ? "Managers are now allowed to view Activity Logs."
                    : "Manager access to Activity Logs revoked.", false);
        } catch (Exception e) {
            syncManagerActivityCheckboxes(true);
            showStatus("Failed to update Manager access: " + e.getMessage(), true);
        }
    }

    private void setupTableColumns() {
        // Files Table
        if (colStar != null) {
            colStar.setCellFactory(col -> new TableCell<>() {
                private final Button starBtn = new Button("☆");
                {
                    starBtn.setOnAction(e -> {
                        ItemEntry item = getTableView().getItems().get(getIndex());
                        if (item != null && !item.isFolder()) {
                            toggleItemFavorite(item);
                        }
                    });
                }

                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || getIndex() >= getTableView().getItems().size()) {
                        setGraphic(null);
                    } else {
                        ItemEntry entry = getTableView().getItems().get(getIndex());
                        if (entry == null || entry.isFolder()) {
                            setGraphic(null);
                        } else {
                            if (entry.isStarred()) {
                                starBtn.setText("★");
                                starBtn.getStyleClass().clear();
                                starBtn.getStyleClass().add("btn-star");
                                starBtn.setTooltip(new Tooltip("Remove from Favorites"));
                            } else {
                                starBtn.setText("☆");
                                starBtn.getStyleClass().clear();
                                starBtn.getStyleClass().add("btn-star-empty");
                                starBtn.setTooltip(new Tooltip("Add to Favorites"));
                            }
                            setGraphic(starBtn);
                        }
                    }
                }
            });
        }

        colName.setCellValueFactory(new PropertyValueFactory<>("name"));

        if (colTags != null) {
            colTags.setCellFactory(col -> new TableCell<>() {
                private final HBox tagBox = new HBox(4);
                {
                    tagBox.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                }

                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || getIndex() >= getTableView().getItems().size()) {
                        setGraphic(null);
                    } else {
                        ItemEntry entry = getTableView().getItems().get(getIndex());
                        if (entry == null || entry.isFolder() || entry.getTags().isEmpty()) {
                            setGraphic(null);
                        } else {
                            tagBox.getChildren().clear();
                            for (Tag t : entry.getTags()) {
                                Label lbl = new Label(t.getName());
                                String c = t.getColor();
                                lbl.setStyle("-fx-background-color: " + c + "26; " +
                                        "-fx-text-fill: " + c + "; " +
                                        "-fx-border-color: " + c + "88; " +
                                        "-fx-border-radius: 9px; " +
                                        "-fx-background-radius: 9px; " +
                                        "-fx-padding: 1px 6px; " +
                                        "-fx-font-size: 10px; " +
                                        "-fx-font-weight: bold;");
                                tagBox.getChildren().add(lbl);
                            }
                            setGraphic(tagBox);
                        }
                    }
                }
            });
        }

        colCategory.setCellValueFactory(new PropertyValueFactory<>("category"));
        colSize.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getFormattedSize()));
        colOwner.setCellValueFactory(new PropertyValueFactory<>("ownerName"));
        colModified.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getModifiedAt() != null ? cell.getValue().getModifiedAt().toString() : "-"));

        filteredItemList = new FilteredList<>(masterItemList, p -> true);
        sortedItemList = new SortedList<>(filteredItemList);
        filesTable.setItems(sortedItemList);

        // Recent Files Table — styled cell factories matching screenshot design
        if (recentTable != null && colRecentName != null) {
            // File Name column: colored square icon box + filename
            colRecentName.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getFilename()));
            colRecentName.setCellFactory(col -> new TableCell<>() {
                @Override
                protected void updateItem(String name, boolean empty) {
                    super.updateItem(name, empty);
                    if (empty || name == null) {
                        setGraphic(null);
                        setText(null);
                    } else {
                        RecentFile rf = getTableView().getItems().get(getIndex());
                        FileCategory cat = rf.getFileCategory();

                        // Colored square icon box
                        String iconText;
                        String bgColor;
                        if (cat != null) {
                            switch (cat) {
                                case PDF -> {
                                    iconText = "PDF";
                                    bgColor = "#dc2626";
                                }
                                case DOCUMENTS -> {
                                    iconText = "DOC";
                                    bgColor = "#2563eb";
                                }
                                case IMAGES -> {
                                    iconText = "IMG";
                                    bgColor = "#16a34a";
                                }
                                case SPREADSHEETS -> {
                                    iconText = "XLS";
                                    bgColor = "#059669";
                                }
                                case VIDEOS -> {
                                    iconText = "VID";
                                    bgColor = "#7c3aed";
                                }
                                default -> {
                                    iconText = "FILE";
                                    bgColor = "#64748b";
                                }
                            }
                        } else {
                            iconText = "FILE";
                            bgColor = "#64748b";
                        }

                        Label iconBox = new Label(iconText);
                        iconBox.setStyle(
                                "-fx-background-color: " + bgColor + ";" +
                                        "-fx-text-fill: #ffffff;" +
                                        "-fx-font-size: 9px;" +
                                        "-fx-font-weight: bold;" +
                                        "-fx-padding: 4px 6px;" +
                                        "-fx-background-radius: 4px;" +
                                        "-fx-min-width: 32px;" +
                                        "-fx-alignment: center;");

                        Label nameLbl = new Label(name);
                        nameLbl.setStyle("-fx-text-fill: #0f172a; -fx-font-size: 13px;");

                        HBox box = new HBox(8, iconBox, nameLbl);
                        box.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                        setGraphic(box);
                        setText(null);
                    }
                }
            });

            // Action column: styled pill badges
            colRecentAction.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getActionType()));
            colRecentAction.setCellFactory(col -> new TableCell<>() {
                @Override
                protected void updateItem(String action, boolean empty) {
                    super.updateItem(action, empty);
                    if (empty || action == null) {
                        setGraphic(null);
                        setText(null);
                    } else {
                        String displayText;
                        String styleClass;
                        switch (action.toUpperCase()) {
                            case "DOWNLOADED" -> {
                                displayText = "Downloaded";
                                styleClass = "badge-action-downloaded";
                            }
                            case "OPENED" -> {
                                displayText = "Opened";
                                styleClass = "badge-action-opened";
                            }
                            case "MODIFIED" -> {
                                displayText = "Modified";
                                styleClass = "badge-action-modified";
                            }
                            default -> {
                                displayText = action;
                                styleClass = "badge-action-viewed";
                            }
                        }
                        Label badge = new Label(displayText);
                        badge.getStyleClass().add(styleClass);
                        setGraphic(badge);
                        setText(null);
                    }
                }
            });

            // Category column: styled category pill badges
            colRecentCategory.setCellValueFactory(cell -> new SimpleStringProperty(
                    cell.getValue().getFileCategory() != null ? cell.getValue().getFileCategory().name() : "OTHER"));
            colRecentCategory.setCellFactory(col -> new TableCell<>() {
                @Override
                protected void updateItem(String catName, boolean empty) {
                    super.updateItem(catName, empty);
                    if (empty || catName == null) {
                        setGraphic(null);
                        setText(null);
                    } else {
                        String displayText;
                        String styleClass;
                        switch (catName.toUpperCase()) {
                            case "PDF" -> {
                                displayText = "PDF";
                                styleClass = "badge-cat-pdf";
                            }
                            case "DOCUMENTS" -> {
                                displayText = "Documents";
                                styleClass = "badge-cat-docs";
                            }
                            case "IMAGES" -> {
                                displayText = "Images";
                                styleClass = "badge-cat-images";
                            }
                            case "SPREADSHEETS" -> {
                                displayText = "Spreadsheets";
                                styleClass = "badge-cat-spreadsheets";
                            }
                            case "VIDEOS" -> {
                                displayText = "Videos";
                                styleClass = "badge-cat-videos";
                            }
                            default -> {
                                displayText = catName;
                                styleClass = "badge-cat-other";
                            }
                        }
                        Label badge = new Label(displayText);
                        badge.getStyleClass().add(styleClass);
                        setGraphic(badge);
                        setText(null);
                    }
                }
            });

            // Size column
            colRecentSize.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getFormattedSize()));

            // Accessed At column: formatted timestamp
            colRecentTime.setCellValueFactory(cell -> {
                java.sql.Timestamp ts = cell.getValue().getAccessedAt();
                if (ts != null) {
                    return new SimpleStringProperty(
                            ts.toLocalDateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
                }
                return new SimpleStringProperty("-");
            });
        }

        // Trash Table
        colTrashType.setCellValueFactory(new PropertyValueFactory<>("itemType"));
        colTrashName.setCellValueFactory(new PropertyValueFactory<>("originalName"));
        colTrashPath.setCellValueFactory(new PropertyValueFactory<>("originalPath"));
        colTrashDeletedBy.setCellValueFactory(new PropertyValueFactory<>("deletedByName"));
        colTrashDate.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getDeletedAt() != null ? cell.getValue().getDeletedAt().toString() : "-"));

        // Activity Table
        colLogTime.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getTimestamp() != null ? cell.getValue().getTimestamp().toString() : "-"));
        colLogUser.setCellValueFactory(new PropertyValueFactory<>("username"));
        colLogAction.setCellValueFactory(new PropertyValueFactory<>("action"));
        colLogTargetType.setCellValueFactory(new PropertyValueFactory<>("targetType"));
        colLogTargetName.setCellValueFactory(new PropertyValueFactory<>("targetName"));
        colLogDetails.setCellValueFactory(new PropertyValueFactory<>("details"));

        // Users Table
        colUserId.setCellValueFactory(new PropertyValueFactory<>("id"));
        if (colUserAvatar != null) {
            colUserAvatar.setCellValueFactory(cell -> new SimpleStringProperty(
                    cell.getValue().getAvatarUrl() != null && !cell.getValue().getAvatarUrl().isBlank()
                            ? "🖼 Photo" : "—"));
        }
        colUserUsername.setCellValueFactory(new PropertyValueFactory<>("username"));
        colUserFullName.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        colUserEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colUserRole.setCellValueFactory(new PropertyValueFactory<>("roleName"));
        colUserStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colUserStorage.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getFormattedUsedStorage() + " / " + cell.getValue().getFormattedQuota()));

        // Backups Table
        colBackupName.setCellValueFactory(new PropertyValueFactory<>("backupName"));
        colBackupType.setCellValueFactory(new PropertyValueFactory<>("backupType"));
        colBackupSize.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getFormattedSize()));
        colBackupStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colBackupCreatedBy.setCellValueFactory(new PropertyValueFactory<>("createdByName"));
        colBackupDate.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getCreatedAt() != null ? cell.getValue().getCreatedAt().toString() : "-"));

        // Dashboard Recent Files Table (Panel 3 in design)
        if (dashRecentTable != null && colDashName != null) {
            colDashName.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getName()));
            colDashType.setCellValueFactory(cell -> new SimpleStringProperty(
                    cell.getValue().isFolder() ? "Folder"
                            : (cell.getValue().getFileRecord() != null
                                    ? cell.getValue().getFileRecord().getFileCategory().getDisplayName()
                                    : "File")));
            colDashModified.setCellValueFactory(cell -> new SimpleStringProperty(
                    cell.getValue().getModifiedAt() != null ? cell.getValue().getModifiedAt().toString() : "-"));

            dashRecentTable.setRowFactory(tv -> {
                TableRow<ItemEntry> row = new TableRow<>();
                row.setOnMouseClicked(event -> {
                    if (event.getClickCount() == 2 && !row.isEmpty()) {
                        ItemEntry entry = row.getItem();
                        if (entry != null && !entry.isFolder() && entry.getFileRecord() != null) {
                            previewFileRecord(entry.getFileRecord());
                        }
                    }
                });
                return row;
            });
        }

        // Login History Table (Panel 5 in design)
        if (loginHistoryTable != null && colLhTime != null) {
            colLhTime.setCellValueFactory(cell -> new SimpleStringProperty(
                    cell.getValue().getLoginTime() != null ? cell.getValue().getLoginTime().toString() : "-"));
            colLhStatus.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getLoginStatus()));
            colLhIp.setCellValueFactory(cell -> new SimpleStringProperty(
                    cell.getValue().getIpAddress() != null ? cell.getValue().getIpAddress() : "127.0.0.1"));
            colLhDuration.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getFormattedDuration()));
        }
    }

    private void setupTableInteractions() {
        filesTable.setRowFactory(tv -> {
            TableRow<ItemEntry> row = new TableRow<>();

            ContextMenu contextMenu = new ContextMenu();
            MenuItem miFavorite = new MenuItem("⭐ Toggle Favorite");
            miFavorite.setOnAction(e -> {
                ItemEntry item = row.getItem();
                if (item != null && !item.isFolder()) {
                    toggleItemFavorite(item);
                }
            });
            MenuItem miTags = new MenuItem("🏷 Manage Tags");
            miTags.setOnAction(e -> handleManageTagsSelected(null));
            MenuItem miPreview = new MenuItem("👁 Open in Project (Preview)");
            miPreview.setOnAction(e -> handlePreviewSelected(null));
            MenuItem miOpenDesktop = new MenuItem("🖥 Open in Desktop Application");
            miOpenDesktop.setOnAction(e -> {
                ItemEntry item = row.getItem();
                if (item != null && !item.isFolder() && item.getFileRecord() != null) {
                    if (!hasViewPermission(item.getFileRecord())) {
                        showStatus("View permission is required to open this file.", true);
                        return;
                    }
                    openFileInDesktopApp(item.getFileRecord());
                }
            });
            MenuItem miDownload = new MenuItem("⬇ Download to Disk");
            miDownload.setOnAction(e -> handleDownloadSelected(null));
            MenuItem miRename = new MenuItem("✏ Rename");
            miRename.setOnAction(e -> handleRenameSelected(null));
            MenuItem miShare = new MenuItem("🔗 Share");
            miShare.setOnAction(e -> handleShareSelected(null));
            MenuItem miDelete = new MenuItem("🗑 Delete");
            miDelete.setOnAction(e -> handleDeleteSelected(null));

            contextMenu.getItems().addAll(miPreview, miOpenDesktop, miFavorite, miTags, new SeparatorMenuItem(),
                    miDownload, miRename, miShare, new SeparatorMenuItem(), miDelete);

            row.contextMenuProperty().bind(
                    javafx.beans.binding.Bindings.when(row.emptyProperty())
                            .then((ContextMenu) null)
                            .otherwise(contextMenu));

            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && (!row.isEmpty())) {
                    ItemEntry entry = row.getItem();
                    if (entry.isFolder()) {
                        openFolder(entry.getFolder());
                    } else if (entry.getFileRecord() != null) {
                        if (!hasViewPermission(entry.getFileRecord())) {
                            showStatus("View permission is required to open this file.", true);
                            return;
                        }
                        previewFileRecord(entry.getFileRecord());
                    }
                }
            });
            return row;
        });

        filesTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if ("SHARED".equals(currentView)) {
                updateSharedToolbarForSelection(newSel);
            }
        });

        if (recentTable != null) {
            recentTable.setRowFactory(tv -> {
                TableRow<RecentFile> row = new TableRow<>();
                row.setOnMouseClicked(event -> {
                    if (event.getClickCount() == 2 && (!row.isEmpty())) {
                        RecentFile item = row.getItem();
                        if (item != null) {
                            previewFileRecord(item.toFileRecord());
                        }
                    }
                });
                return row;
            });
        }
    }

    private void setupSearchFilter() {
        searchField.textProperty().addListener((observable, oldValue, newValue) -> applyFilters());
    }

    private void setupAdvancedFilterControls() {
        // File extension options
        if (cmbExtFilter != null) {
            cmbExtFilter.setItems(FXCollections.observableArrayList(
                    "All Extensions",
                    "PDF (*.pdf)",
                    "Word (*.docx, *.doc)",
                    "Excel (*.xlsx, *.xls, *.csv)",
                    "Images (*.png, *.jpg, *.jpeg, *.gif)",
                    "Video (*.mp4, *.mkv, *.avi)",
                    "Code / Text (*.txt, *.json, *.sql, *.java)",
                    "Archive (*.zip, *.rar, *.tar)",
                    "Encrypted (*.enc)"));
            cmbExtFilter.getSelectionModel().selectFirst();
        }

        // File size range options
        if (cmbSizeFilter != null) {
            cmbSizeFilter.setItems(FXCollections.observableArrayList(
                    "Any Size",
                    "Tiny (< 100 KB)",
                    "Small (100 KB - 1 MB)",
                    "Medium (1 MB - 10 MB)",
                    "Large (10 MB - 50 MB)",
                    "Huge (> 50 MB)"));
            cmbSizeFilter.getSelectionModel().selectFirst();
        }

        // Date modified options
        if (cmbDateFilter != null) {
            cmbDateFilter.setItems(FXCollections.observableArrayList(
                    "Any Time",
                    "Today",
                    "Last 7 Days",
                    "Last 30 Days",
                    "This Year",
                    "Custom Range..."));
            cmbDateFilter.getSelectionModel().selectFirst();
        }

        // Security / Encryption options
        if (cmbSecurityFilter != null) {
            cmbSecurityFilter.setItems(FXCollections.observableArrayList(
                    "All Security",
                    "🔐 Encrypted Only",
                    "🔓 Plain / Decrypted"));
            cmbSecurityFilter.getSelectionModel().selectFirst();
        }

        // Sort options
        if (cmbSortFilter != null) {
            cmbSortFilter.setItems(FXCollections.observableArrayList(
                    "Default Sort",
                    "Name (A → Z)",
                    "Name (Z → A)",
                    "Size (Largest First)",
                    "Size (Smallest First)",
                    "Date (Newest First)",
                    "Date (Oldest First)"));
            cmbSortFilter.getSelectionModel().selectFirst();
        }
    }

    @FXML
    private void handleToggleAdvancedFilter(ActionEvent event) {
        if (advancedFilterPanel == null)
            return;
        boolean isVisible = !advancedFilterPanel.isVisible();
        advancedFilterPanel.setVisible(isVisible);
        advancedFilterPanel.setManaged(isVisible);
    }

    @FXML
    private void handleCloseAdvancedFilter(ActionEvent event) {
        if (advancedFilterPanel == null)
            return;
        advancedFilterPanel.setVisible(false);
        advancedFilterPanel.setManaged(false);
    }

    @FXML
    private void handleFilterChanged(ActionEvent event) {
        applyFilters();
    }

    @FXML
    private void handleDateFilterChanged(ActionEvent event) {
        if (cmbDateFilter != null && customDateRangeBox != null) {
            boolean isCustom = "Custom Range...".equals(cmbDateFilter.getValue());
            customDateRangeBox.setVisible(isCustom);
            customDateRangeBox.setManaged(isCustom);
        }
        applyFilters();
    }

    @FXML
    private void handleSortFilterChanged(ActionEvent event) {
        applySort();
    }

    @FXML
    private void handleResetFilters(ActionEvent event) {
        if (searchField != null)
            searchField.clear();
        if (cmbTagFilter != null && !cmbTagFilter.getItems().isEmpty())
            cmbTagFilter.getSelectionModel().selectFirst();
        if (cmbExtFilter != null)
            cmbExtFilter.getSelectionModel().selectFirst();
        if (cmbSizeFilter != null)
            cmbSizeFilter.getSelectionModel().selectFirst();
        if (cmbDateFilter != null)
            cmbDateFilter.getSelectionModel().selectFirst();
        if (dpStartDate != null)
            dpStartDate.setValue(null);
        if (dpEndDate != null)
            dpEndDate.setValue(null);
        if (customDateRangeBox != null) {
            customDateRangeBox.setVisible(false);
            customDateRangeBox.setManaged(false);
        }
        if (cmbSecurityFilter != null)
            cmbSecurityFilter.getSelectionModel().selectFirst();
        if (cmbSortFilter != null)
            cmbSortFilter.getSelectionModel().selectFirst();

        applyFilters();
        applySort();
        showStatus("All filters have been reset to default.", false);
    }

    private void applyFilters() {
        String query = searchField != null ? searchField.getText() : null;
        Tag selectedTag = cmbTagFilter != null ? cmbTagFilter.getValue() : null;
        String selectedExt = cmbExtFilter != null ? cmbExtFilter.getValue() : null;
        String selectedSize = cmbSizeFilter != null ? cmbSizeFilter.getValue() : null;
        String selectedDate = cmbDateFilter != null ? cmbDateFilter.getValue() : null;
        String selectedSecurity = cmbSecurityFilter != null ? cmbSecurityFilter.getValue() : null;
        LocalDate startDate = dpStartDate != null ? dpStartDate.getValue() : null;
        LocalDate endDate = dpEndDate != null ? dpEndDate.getValue() : null;

        filteredItemList.setPredicate(item -> {
            // 1. Tag Filter
            if (selectedTag != null && selectedTag.getTagId() != -1) {
                if (selectedTag.getTagId() == -2) {
                    // Untagged files only
                    if (item.isFolder() || (item.getTags() != null && !item.getTags().isEmpty())) {
                        return false;
                    }
                } else {
                    // Specific tag
                    if (item.isFolder() || !item.hasTag(selectedTag.getTagId())) {
                        return false;
                    }
                }
            }

            // 2. Extension Filter (folders are exempt unless user chose an extension)
            if (selectedExt != null && !selectedExt.equals("All Extensions")) {
                if (item.isFolder())
                    return false;
                String ext = item.getExtension().toLowerCase();
                boolean extMatch = switch (selectedExt) {
                    case "PDF (*.pdf)" -> ext.equals("pdf");
                    case "Word (*.docx, *.doc)" -> ext.equals("docx") || ext.equals("doc");
                    case "Excel (*.xlsx, *.xls, *.csv)" -> ext.equals("xlsx") || ext.equals("xls") || ext.equals("csv");
                    case "Images (*.png, *.jpg, *.jpeg, *.gif)" -> ext.equals("png") || ext.equals("jpg")
                            || ext.equals("jpeg") || ext.equals("gif") || ext.equals("webp");
                    case "Video (*.mp4, *.mkv, *.avi)" ->
                        ext.equals("mp4") || ext.equals("mkv") || ext.equals("avi") || ext.equals("mov");
                    case "Code / Text (*.txt, *.json, *.sql, *.java)" -> ext.equals("txt") || ext.equals("json")
                            || ext.equals("sql") || ext.equals("java") || ext.equals("xml") || ext.equals("html")
                            || ext.equals("css") || ext.equals("js") || ext.equals("py") || ext.equals("md");
                    case "Archive (*.zip, *.rar, *.tar)" -> ext.equals("zip") || ext.equals("rar") || ext.equals("tar")
                            || ext.equals("gz") || ext.equals("7z");
                    case "Encrypted (*.enc)" -> ext.equals("enc") || item.isEncrypted();
                    default -> true;
                };
                if (!extMatch)
                    return false;
            }

            // 3. Size Filter (folders are exempt)
            if (selectedSize != null && !selectedSize.equals("Any Size")) {
                if (item.isFolder())
                    return false;
                long sz = item.getSize();
                boolean sizeMatch = switch (selectedSize) {
                    case "Tiny (< 100 KB)" -> sz < 100 * 1024;
                    case "Small (100 KB - 1 MB)" -> sz >= 100 * 1024 && sz < 1024 * 1024;
                    case "Medium (1 MB - 10 MB)" -> sz >= 1024 * 1024 && sz < 10L * 1024 * 1024;
                    case "Large (10 MB - 50 MB)" -> sz >= 10L * 1024 * 1024 && sz < 50L * 1024 * 1024;
                    case "Huge (> 50 MB)" -> sz >= 50L * 1024 * 1024;
                    default -> true;
                };
                if (!sizeMatch)
                    return false;
            }

            // 4. Date Modified Filter
            if (selectedDate != null && !selectedDate.equals("Any Time")) {
                if (item.getModifiedAt() == null)
                    return false;
                LocalDate modDate = item.getModifiedAt().toLocalDateTime().toLocalDate();
                LocalDate today = LocalDate.now();
                boolean dateMatch = switch (selectedDate) {
                    case "Today" -> modDate.isEqual(today);
                    case "Last 7 Days" -> !modDate.isBefore(today.minusDays(7));
                    case "Last 30 Days" -> !modDate.isBefore(today.minusDays(30));
                    case "This Year" -> modDate.getYear() == today.getYear();
                    case "Custom Range..." -> {
                        boolean afterStart = (startDate == null) || !modDate.isBefore(startDate);
                        boolean beforeEnd = (endDate == null) || !modDate.isAfter(endDate);
                        yield afterStart && beforeEnd;
                    }
                    default -> true;
                };
                if (!dateMatch)
                    return false;
            }

            // 5. Security / Encryption Filter
            if (selectedSecurity != null && !selectedSecurity.equals("All Security")) {
                if (item.isFolder())
                    return false;
                if ("🔐 Encrypted Only".equals(selectedSecurity)) {
                    if (!item.isEncrypted())
                        return false;
                } else if ("🔓 Plain / Decrypted".equals(selectedSecurity)) {
                    if (item.isEncrypted())
                        return false;
                }
            }

            // 6. Text Query (Search across name, category, owner name, and tag names)
            if (query != null && !query.trim().isEmpty()) {
                String lower = query.toLowerCase().trim();
                boolean nameMatch = item.getName().toLowerCase().contains(lower);
                boolean catMatch = item.getCategory().toLowerCase().contains(lower);
                boolean ownerMatch = item.getOwnerName().toLowerCase().contains(lower);
                boolean tagMatch = false;
                if (item.getTags() != null) {
                    for (Tag t : item.getTags()) {
                        if (t.getName().toLowerCase().contains(lower)) {
                            tagMatch = true;
                            break;
                        }
                    }
                }
                if (!nameMatch && !catMatch && !ownerMatch && !tagMatch) {
                    return false;
                }
            }

            return true;
        });

        applySort();
        renderActiveFilterChips();
        updateItemCount();
    }

    private void applySort() {
        if (sortedItemList == null)
            return;
        String sort = cmbSortFilter != null && cmbSortFilter.getValue() != null ? cmbSortFilter.getValue()
                : "Default Sort";
        Comparator<ItemEntry> comp = switch (sort) {
            case "Name (A → Z)" -> (a, b) -> {
                if (a.isFolder() != b.isFolder())
                    return a.isFolder() ? -1 : 1;
                return a.getRawName().compareToIgnoreCase(b.getRawName());
            };
            case "Name (Z → A)" -> (a, b) -> {
                if (a.isFolder() != b.isFolder())
                    return a.isFolder() ? -1 : 1;
                return b.getRawName().compareToIgnoreCase(a.getRawName());
            };
            case "Size (Largest First)" -> (a, b) -> {
                if (a.isFolder() != b.isFolder())
                    return a.isFolder() ? -1 : 1;
                return Long.compare(b.getSize(), a.getSize());
            };
            case "Size (Smallest First)" -> (a, b) -> {
                if (a.isFolder() != b.isFolder())
                    return a.isFolder() ? -1 : 1;
                return Long.compare(a.getSize(), b.getSize());
            };
            case "Date (Newest First)" -> (a, b) -> {
                if (a.isFolder() != b.isFolder())
                    return a.isFolder() ? -1 : 1;
                if (a.getModifiedAt() == null || b.getModifiedAt() == null)
                    return 0;
                return b.getModifiedAt().compareTo(a.getModifiedAt());
            };
            case "Date (Oldest First)" -> (a, b) -> {
                if (a.isFolder() != b.isFolder())
                    return a.isFolder() ? -1 : 1;
                if (a.getModifiedAt() == null || b.getModifiedAt() == null)
                    return 0;
                return a.getModifiedAt().compareTo(b.getModifiedAt());
            };
            default -> (a, b) -> {
                if (a.isFolder() != b.isFolder())
                    return a.isFolder() ? -1 : 1;
                return a.getRawName().compareToIgnoreCase(b.getRawName());
            };
        };
        sortedItemList.setComparator(comp);
    }

    private void renderActiveFilterChips() {
        if (activeFilterChipsPane == null)
            return;
        activeFilterChipsPane.getChildren().clear();

        int filterCount = 0;

        // Search text chip
        String query = searchField != null ? searchField.getText() : null;
        if (query != null && !query.trim().isEmpty()) {
            filterCount++;
            activeFilterChipsPane.getChildren().add(createFilterChip("Search: \"" + query.trim() + "\"", () -> {
                searchField.clear();
                applyFilters();
            }));
        }

        // Tag chip
        Tag selectedTag = cmbTagFilter != null ? cmbTagFilter.getValue() : null;
        if (selectedTag != null && selectedTag.getTagId() != -1) {
            filterCount++;
            String tagName = selectedTag.getTagId() == -2 ? "Untagged Only" : "Tag: " + selectedTag.getName();
            activeFilterChipsPane.getChildren().add(createFilterChip(tagName, () -> {
                cmbTagFilter.getSelectionModel().selectFirst();
                applyFilters();
            }));
        }

        // Extension chip
        String selectedExt = cmbExtFilter != null ? cmbExtFilter.getValue() : null;
        if (selectedExt != null && !selectedExt.equals("All Extensions")) {
            filterCount++;
            activeFilterChipsPane.getChildren().add(createFilterChip("Ext: " + selectedExt, () -> {
                cmbExtFilter.getSelectionModel().selectFirst();
                applyFilters();
            }));
        }

        // Size chip
        String selectedSize = cmbSizeFilter != null ? cmbSizeFilter.getValue() : null;
        if (selectedSize != null && !selectedSize.equals("Any Size")) {
            filterCount++;
            activeFilterChipsPane.getChildren().add(createFilterChip("Size: " + selectedSize, () -> {
                cmbSizeFilter.getSelectionModel().selectFirst();
                applyFilters();
            }));
        }

        // Date chip
        String selectedDate = cmbDateFilter != null ? cmbDateFilter.getValue() : null;
        if (selectedDate != null && !selectedDate.equals("Any Time")) {
            filterCount++;
            String dateLabel = selectedDate;
            if ("Custom Range...".equals(selectedDate)) {
                LocalDate s = dpStartDate != null ? dpStartDate.getValue() : null;
                LocalDate e = dpEndDate != null ? dpEndDate.getValue() : null;
                dateLabel = "Date: " + (s != null ? s.toString() : "*") + " to " + (e != null ? e.toString() : "*");
            }
            activeFilterChipsPane.getChildren().add(createFilterChip(dateLabel, () -> {
                cmbDateFilter.getSelectionModel().selectFirst();
                if (dpStartDate != null)
                    dpStartDate.setValue(null);
                if (dpEndDate != null)
                    dpEndDate.setValue(null);
                if (customDateRangeBox != null) {
                    customDateRangeBox.setVisible(false);
                    customDateRangeBox.setManaged(false);
                }
                applyFilters();
            }));
        }

        // Security chip
        String selectedSecurity = cmbSecurityFilter != null ? cmbSecurityFilter.getValue() : null;
        if (selectedSecurity != null && !selectedSecurity.equals("All Security")) {
            filterCount++;
            activeFilterChipsPane.getChildren().add(createFilterChip("Security: " + selectedSecurity, () -> {
                cmbSecurityFilter.getSelectionModel().selectFirst();
                applyFilters();
            }));
        }

        // Show/hide chips container and update button
        if (filterCount > 0) {
            activeFilterChipsPane.setVisible(true);
            activeFilterChipsPane.setManaged(true);

            // Add clear all button if multiple filters
            if (filterCount > 1) {
                Button btnClearAll = new Button("Clear All (" + filterCount + ")");
                btnClearAll.setStyle(
                        "-fx-background-color: transparent; -fx-text-fill: #dc2626; -fx-font-weight: bold; -fx-cursor: hand; -fx-font-size: 11px; -fx-padding: 2px 6px;");
                btnClearAll.setOnAction(e -> handleResetFilters(null));
                activeFilterChipsPane.getChildren().add(btnClearAll);
            }

            if (btnToggleAdvancedFilter != null) {
                btnToggleAdvancedFilter.setText("⚡ Filters (" + filterCount + ")");
                if (!btnToggleAdvancedFilter.getStyleClass().contains("btn-filter-active")) {
                    btnToggleAdvancedFilter.getStyleClass().add("btn-filter-active");
                }
            }
        } else {
            activeFilterChipsPane.setVisible(false);
            activeFilterChipsPane.setManaged(false);
            if (btnToggleAdvancedFilter != null) {
                btnToggleAdvancedFilter.setText("⚡ Filters");
                btnToggleAdvancedFilter.getStyleClass().remove("btn-filter-active");
            }
        }
    }

    private HBox createFilterChip(String text, Runnable onRemove) {
        HBox chip = new HBox(4);
        chip.getStyleClass().add("filter-chip");
        chip.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        Label label = new Label(text);
        label.getStyleClass().add("filter-chip-text");

        Button removeBtn = new Button("✕");
        removeBtn.getStyleClass().add("filter-chip-remove");
        removeBtn.setOnAction(e -> onRemove.run());

        chip.getChildren().addAll(label, removeBtn);
        return chip;
    }

    private void setupTagFilterComboBox() {
        if (cmbTagFilter == null)
            return;
        refreshTagFilterItems();
        cmbTagFilter.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Tag item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else if (item.getTagId() <= 0) {
                    setText(item.getName());
                    setGraphic(null);
                } else {
                    HBox box = new HBox(6);
                    box.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                    Label dot = new Label("●");
                    dot.setStyle("-fx-text-fill: " + item.getColor() + "; -fx-font-size: 11px;");
                    Label name = new Label(item.getName());
                    box.getChildren().addAll(dot, name);
                    setGraphic(box);
                    setText(null);
                }
            }
        });
        cmbTagFilter.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Tag item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText("🏷 All Tags");
                    setGraphic(null);
                } else if (item.getTagId() <= 0) {
                    setText(item.getName());
                    setGraphic(null);
                } else {
                    HBox box = new HBox(6);
                    box.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                    Label dot = new Label("●");
                    dot.setStyle("-fx-text-fill: " + item.getColor() + "; -fx-font-size: 11px;");
                    Label name = new Label(item.getName());
                    box.getChildren().addAll(dot, name);
                    setGraphic(box);
                    setText(null);
                }
            }
        });
    }

    private void refreshTagFilterItems() {
        if (cmbTagFilter == null)
            return;
        try {
            List<Tag> tags = tagDao.findTagsByUser(currentUser.getId());
            ObservableList<Tag> options = FXCollections.observableArrayList();
            options.add(new Tag(-1, currentUser.getId(), "🏷 All Tags", "#94a3b8"));
            options.add(new Tag(-2, currentUser.getId(), "🏷 Untagged Only", "#64748b"));
            options.addAll(tags);
            Tag currentSelected = cmbTagFilter.getValue();
            cmbTagFilter.setItems(options);
            if (currentSelected != null && currentSelected.getTagId() > 0) {
                options.stream().filter(t -> t.getTagId() == currentSelected.getTagId())
                        .findFirst()
                        .ifPresentOrElse(cmbTagFilter::setValue, () -> cmbTagFilter.getSelectionModel().selectFirst());
            } else {
                cmbTagFilter.getSelectionModel().selectFirst();
            }
        } catch (SQLException e) {
            System.err.println("Could not load tag filter items: " + e.getMessage());
        }
    }

    @FXML
    private void handleTagFilterChanged(ActionEvent event) {
        applyFilters();
    }

    @FXML
    private void handleOpenTagManager(ActionEvent event) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Tag Manager - SecureFMS");
        dialog.setHeaderText("Create, edit, and organize custom tags for your files.");

        ButtonType closeBtn = new ButtonType("Close", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().add(closeBtn);

        VBox mainBox = new VBox(14);
        mainBox.setPrefWidth(460);
        mainBox.setPadding(new Insets(16));

        // Create Section
        Label lblCreate = new Label("Create New Tag:");
        lblCreate.setStyle("-fx-font-weight: bold; -fx-text-fill: #0f172a; -fx-font-size: 13px;");

        HBox createRow = new HBox(8);
        createRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        TextField txtNewTagName = new TextField();
        txtNewTagName.setPromptText("Enter tag name (e.g. Urgent, Q3, Legal)");
        HBox.setHgrow(txtNewTagName, Priority.ALWAYS);

        ColorPicker cpNewTag = new ColorPicker(Color.web("#3b82f6"));
        cpNewTag.setPrefWidth(65);

        Button btnAddTag = new Button("➕ Create");
        btnAddTag.getStyleClass().add("btn-primary");

        createRow.getChildren().addAll(txtNewTagName, cpNewTag, btnAddTag);

        // Preset Colors Palette Row
        HBox paletteRow = new HBox(6);
        paletteRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        Label lblPalette = new Label("Color presets:");
        lblPalette.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
        paletteRow.getChildren().add(lblPalette);

        String[] presets = new String[] {
                "#ef4444", "#f97316", "#f59e0b", "#10b981", "#06b6d4", "#3b82f6", "#8b5cf6", "#ec4899", "#64748b"
        };
        for (String hex : presets) {
            Button dot = new Button();
            dot.setStyle("-fx-background-color: " + hex
                    + "; -fx-min-width: 18px; -fx-min-height: 18px; -fx-max-width: 18px; -fx-max-height: 18px; -fx-background-radius: 9px; -fx-padding: 0; -fx-cursor: hand;");
            dot.setOnAction(ev -> cpNewTag.setValue(Color.web(hex)));
            paletteRow.getChildren().add(dot);
        }

        Separator sep = new Separator();

        // Existing Tags List
        Label lblList = new Label("Existing Tags:");
        lblList.setStyle("-fx-font-weight: bold; -fx-text-fill: #0f172a; -fx-font-size: 13px;");

        VBox tagsListBox = new VBox(8);
        ScrollPane scrollTags = new ScrollPane(tagsListBox);
        scrollTags.setFitToWidth(true);
        scrollTags.setPrefHeight(230);
        scrollTags.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

        Runnable[] reloadTags = new Runnable[1];
        reloadTags[0] = () -> {
            tagsListBox.getChildren().clear();
            try {
                List<Tag> list = tagDao.findTagsByUser(currentUser.getId());
                Map<Integer, Integer> usageCounts = tagDao.getTagUsageCounts(currentUser.getId());

                if (list.isEmpty()) {
                    Label emptyLbl = new Label("No tags created yet. Use the form above to add your first tag!");
                    emptyLbl.setStyle("-fx-text-fill: #64748b; -fx-font-style: italic; -fx-padding: 12px 0;");
                    tagsListBox.getChildren().add(emptyLbl);
                } else {
                    for (Tag t : list) {
                        HBox tagRow = new HBox(8);
                        tagRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                        tagRow.setStyle(
                                "-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 6px 10px;");

                        Label colorDot = new Label("●");
                        colorDot.setStyle("-fx-text-fill: " + t.getColor() + "; -fx-font-size: 16px;");

                        Label nameLbl = new Label(t.getName());
                        nameLbl.setStyle("-fx-font-weight: bold; -fx-text-fill: #0f172a;");

                        int count = usageCounts.getOrDefault(t.getTagId(), 0);
                        Label countBadge = new Label(count + " file" + (count == 1 ? "" : "s"));
                        countBadge.setStyle(
                                "-fx-background-color: #e2e8f0; -fx-text-fill: #475569; -fx-font-size: 10px; -fx-font-weight: bold; -fx-background-radius: 10px; -fx-padding: 1px 8px;");

                        Region spacer = new Region();
                        HBox.setHgrow(spacer, Priority.ALWAYS);

                        // Edit Button
                        Button editBtn = new Button("✏ Edit");
                        editBtn.setStyle(
                                "-fx-background-color: #eff6ff; -fx-text-fill: #2563eb; -fx-font-size: 11px; -fx-font-weight: bold; -fx-cursor: hand; -fx-padding: 3px 8px; -fx-background-radius: 6px;");
                        editBtn.setOnAction(e -> {
                            TextInputDialog editDialog = new TextInputDialog(t.getName());
                            editDialog.setTitle("Edit Tag");
                            editDialog.setHeaderText("Rename tag: " + t.getName());
                            editDialog.setContentText("Tag name:");
                            editDialog.showAndWait().ifPresent(newName -> {
                                if (newName != null && !newName.trim().isEmpty()) {
                                    try {
                                        tagDao.updateTag(currentUser.getId(), t.getTagId(), newName.trim(),
                                                t.getColor());
                                        activityLogDao.log(new ActivityLog(
                                                currentUser.getId(), "TAG_UPDATE", "SYSTEM", t.getTagId(),
                                                newName.trim(), "Renamed tag to " + newName.trim()));
                                        reloadTags[0].run();
                                        refreshTagFilterItems();
                                        filesTable.refresh();
                                        showStatus("Tag updated successfully.", false);
                                    } catch (SQLException ex) {
                                        showStatus("Failed to update tag: " + ex.getMessage(), true);
                                    }
                                }
                            });
                        });

                        // Delete Button
                        Button delBtn = new Button("🗑 Delete");
                        delBtn.setStyle(
                                "-fx-background-color: #fef2f2; -fx-text-fill: #dc2626; -fx-font-size: 11px; -fx-font-weight: bold; -fx-cursor: hand; -fx-padding: 3px 8px; -fx-background-radius: 6px;");
                        delBtn.setOnAction(e -> {
                            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                            confirm.setTitle("Delete Tag");
                            confirm.setHeaderText("Delete tag '" + t.getName() + "'?");
                            confirm.setContentText(
                                    "This will remove this tag from all assigned files. The files themselves will not be deleted.");
                            confirm.showAndWait().ifPresent(btn -> {
                                if (btn == ButtonType.OK) {
                                    try {
                                        tagDao.deleteTag(currentUser.getId(), t.getTagId());
                                        activityLogDao.log(new ActivityLog(
                                                currentUser.getId(), "TAG_DELETE", "SYSTEM", t.getTagId(),
                                                t.getName(), "Deleted tag " + t.getName()));
                                        reloadTags[0].run();
                                        refreshTagFilterItems();
                                        filesTable.refresh();
                                        applyFilters();
                                        showStatus("Tag '" + t.getName() + "' deleted.", false);
                                    } catch (SQLException ex) {
                                        showStatus("Failed to delete tag: " + ex.getMessage(), true);
                                    }
                                }
                            });
                        });

                        tagRow.getChildren().addAll(colorDot, nameLbl, countBadge, spacer, editBtn, delBtn);
                        tagsListBox.getChildren().add(tagRow);
                    }
                }
            } catch (SQLException ex) {
                tagsListBox.getChildren().add(new Label("Failed to load tags: " + ex.getMessage()));
            }
        };

        btnAddTag.setOnAction(e -> {
            String name = txtNewTagName.getText();
            if (name == null || name.trim().isEmpty()) {
                return;
            }
            Color c = cpNewTag.getValue();
            String hex = String.format("#%02x%02x%02x",
                    (int) (c.getRed() * 255),
                    (int) (c.getGreen() * 255),
                    (int) (c.getBlue() * 255));
            try {
                tagDao.createTag(currentUser.getId(), name.trim(), hex);
                activityLogDao.log(new ActivityLog(
                        currentUser.getId(), "TAG_CREATE", "SYSTEM", null,
                        name.trim(), "Created new tag: " + name.trim()));
                txtNewTagName.clear();
                reloadTags[0].run();
                refreshTagFilterItems();
                showStatus("Tag '" + name.trim() + "' created.", false);
            } catch (SQLException ex) {
                showStatus("Failed to create tag: " + ex.getMessage(), true);
            }
        });

        reloadTags[0].run();

        mainBox.getChildren().addAll(lblCreate, createRow, paletteRow, sep, lblList, scrollTags);
        dialog.getDialogPane().setContent(mainBox);

        dialog.showAndWait();
        refreshTagFilterItems();
        applyFilters();
    }

    private void openFolder(Folder folder) {
        folderBreadcrumbs.push(folder);
        currentFolderId = folder.getId();
        updatePathDisplay();
        loadMyFiles();
    }

    private void updatePathDisplay() {
        if (folderBreadcrumbs.isEmpty()) {
            currentPathLabel.setText("Location: /");
        } else {
            StringBuilder sb = new StringBuilder("Location: /");
            for (Folder f : folderBreadcrumbs) {
                sb.append(f.getName()).append(" / ");
            }
            currentPathLabel.setText(sb.toString());
        }
    }

    // ===================================================================
    // Navigation Handlers
    // ===================================================================

    @FXML
    private void handleNavDashboard(ActionEvent event) {
        if (navDashboard != null)
            setActiveNav(navDashboard);
        currentView = "DASHBOARD";
        viewTitleLabel.setText("Dashboard");
        currentPathLabel.setText("Overview");
        showOnlyView(dashboardView);
        if (actionToolbar != null) {
            actionToolbar.setVisible(false);
            actionToolbar.setManaged(false);
        }
        loadDashboardView();
    }

    @FXML
    private void handleNavStorage(ActionEvent event) {
        if (navStorage != null)
            setActiveNav(navStorage);
        currentView = "STORAGE";
        viewTitleLabel.setText("Storage Analysis");
        currentPathLabel.setText("Capacity & Usage");
        showOnlyView(storageView);
        if (actionToolbar != null) {
            actionToolbar.setVisible(false);
            actionToolbar.setManaged(false);
        }
        loadStorageAnalysisView();
    }

    @FXML
    private void handleNavSettings(ActionEvent event) {
        if (navSettings != null)
            setActiveNav(navSettings);
        currentView = "SETTINGS";
        viewTitleLabel.setText("Account & Security Settings");
        currentPathLabel.setText("Preferences & Audit");
        showOnlyView(settingsView);
        if (actionToolbar != null) {
            actionToolbar.setVisible(false);
            actionToolbar.setManaged(false);
        }
        loadSettingsView();
    }

    @FXML
    private void handleOpenProfile(MouseEvent event) {
        handleNavSettings(null);
    }

    // Quick Action Click Handlers (from Dashboard Panel 3)
    @FXML
    private void handleQuickUpload(MouseEvent event) {
        handleUploadFile(null);
    }

    @FXML
    private void handleQuickNewFolder(MouseEvent event) {
        handleNewFolder(null);
    }

    @FXML
    private void handleQuickSearch(MouseEvent event) {
        if (searchField != null) {
            searchField.requestFocus();
            searchField.selectAll();
        }
    }

    @FXML
    private void handleQuickShared(MouseEvent event) {
        handleNavShared(null);
    }

    @FXML
    private void handleQuickTrash(MouseEvent event) {
        handleNavTrash(null);
    }

    @FXML
    private void handleNavMyFiles(ActionEvent event) {
        setActiveNav(navMyFiles);
        currentView = "MY_FILES";
        viewTitleLabel.setText("My Files & Folders");
        showOnlyView(filesView);
        enableFileActions(true);
        loadMyFiles();
    }

    @FXML
    private void handleNavFavorites(ActionEvent event) {
        if (navFavorites != null)
            setActiveNav(navFavorites);
        currentView = "FAVORITES";
        viewTitleLabel.setText("⭐ Starred & Favorite Files");
        currentPathLabel.setText("Favorites");
        showOnlyView(filesView);
        enableFileActions(true);
        loadFavorites();
    }

    @FXML
    private void handleNavRecent(ActionEvent event) {
        if (navRecent != null)
            setActiveNav(navRecent);
        currentView = "RECENT";
        viewTitleLabel.setText("🕒 Recently Accessed Files");
        currentPathLabel.setText("Recent Files");
        showOnlyView(recentView);
        enableFileActions(false);
        loadRecentFiles();
    }

    @FXML
    private void handleNavShared(ActionEvent event) {
        setActiveNav(navShared);
        currentView = "SHARED";
        viewTitleLabel.setText("Shared With Me");
        currentPathLabel.setText("Location: / Shared");
        showOnlyView(filesView);
        enableFileActions(false);
        // Allow recipients to Preview (view) and Download based on share checkboxes
        if (btnPreview != null) {
            btnPreview.setVisible(true);
            btnPreview.setManaged(true);
            btnPreview.setText("👁 View File");
        }
        if (btnDownload != null) {
            btnDownload.setVisible(true);
            btnDownload.setManaged(true);
        }
        updateSharedToolbarForSelection(null);
        loadSharedFiles();
    }

    @FXML
    private void handleNavPdf(ActionEvent event) {
        loadCategoryView(navPdf, FileCategory.PDF, "PDF Documents");
    }

    @FXML
    private void handleNavDocs(ActionEvent event) {
        loadCategoryView(navDocs, FileCategory.DOCUMENTS, "Documents & Text");
    }

    @FXML
    private void handleNavImages(ActionEvent event) {
        loadCategoryView(navImages, FileCategory.IMAGES, "Images & Photos");
    }

    @FXML
    private void handleNavVideos(ActionEvent event) {
        loadCategoryView(navVideos, FileCategory.VIDEOS, "Video Files");
    }

    @FXML
    private void handleNavSpreadsheets(ActionEvent event) {
        loadCategoryView(navSpreadsheets, FileCategory.SPREADSHEETS, "Spreadsheets & Sheets");
    }

    private void loadCategoryView(Button button, FileCategory category, String title) {
        setActiveNav(button);
        currentView = "CAT_" + category.name();
        viewTitleLabel.setText(title);
        currentPathLabel.setText("Filter: " + category.getDisplayName());
        showOnlyView(filesView);
        enableFileActions(false);

        masterItemList.clear();
        try {
            Set<Integer> favIds = favoriteDao.getFavoriteFileIds(currentUser.getId());
            List<FileRecord> list = fileDao.findByCategory(category, currentUser.getId());
            List<ItemEntry> entries = new ArrayList<>();
            for (FileRecord f : list) {
                ItemEntry entry = new ItemEntry(f);
                if (favIds.contains(f.getId())) {
                    entry.setStarred(true);
                }
                entries.add(entry);
            }
            populateTagsForItems(entries);
            masterItemList.addAll(entries);
            updateItemCount();
        } catch (SQLException e) {
            showStatus("Failed to load category: " + e.getMessage(), true);
        }
    }

    @FXML
    private void handleNavTrash(ActionEvent event) {
        setActiveNav(navTrash);
        currentView = "TRASH";
        viewTitleLabel.setText("Recycle Bin (Trash)");
        currentPathLabel.setText("Trash Archive");
        showOnlyView(trashView);
        enableFileActions(false);
        loadTrash();
    }

    @FXML
    private void handleNavActivity(ActionEvent event) {
        if (currentUser.isManager()) {
            refreshManagerActivityAccessFlag();
        }
        if (!canAccessActivityCatalog()) {
            showStatus("Access restricted: Only Administrators (or Admin-authorized Managers) can view Activity Logs.", true);
            setupRoleAccess();
            return;
        }
        setActiveNav(navActivity);
        currentView = "ACTIVITY";
        viewTitleLabel.setText("Audit Activity Logs");
        currentPathLabel.setText("System Logs");
        showOnlyView(activityView);
        enableFileActions(false);
        syncManagerActivityCheckboxes(currentUser.isAdmin());
        loadActivity();
    }

    @FXML
    private void handleNavUsers(ActionEvent event) {
        if (!currentUser.isAdmin())
            return;
        setActiveNav(navUsers);
        currentView = "USERS";
        viewTitleLabel.setText("User Management");
        currentPathLabel.setText("Administration");
        showOnlyView(usersView);
        enableFileActions(false);
        loadUsers();
    }

    @FXML
    private void handleNavBackups(ActionEvent event) {
        if (!currentUser.isAdmin())
            return;
        setActiveNav(navBackups);
        currentView = "BACKUPS";
        viewTitleLabel.setText("Database Backups");
        currentPathLabel.setText("Database Dump Archives");
        showOnlyView(backupsView);
        enableFileActions(false);
        loadBackups();
    }

    @FXML
    private void handleRefresh(ActionEvent event) {
        setupRoleAccess();
        loadCurrentView();
        updateStorageDisplay();
        refreshTagFilterItems();
    }

    private void loadCurrentView() {
        switch (currentView) {
            case "DASHBOARD" -> loadDashboardView();
            case "MY_FILES" -> loadMyFiles();
            case "FAVORITES" -> loadFavorites();
            case "RECENT" -> loadRecentFiles();
            case "SHARED" -> loadSharedFiles();
            case "TRASH" -> loadTrash();
            case "ACTIVITY" -> loadActivity();
            case "USERS" -> loadUsers();
            case "BACKUPS" -> loadBackups();
            case "STORAGE" -> loadStorageAnalysisView();
            case "SETTINGS" -> loadSettingsView();
            default -> {
                if (currentView.startsWith("CAT_")) {
                    String catName = currentView.substring(4);
                    loadCategoryView(navMyFiles, FileCategory.valueOf(catName), viewTitleLabel.getText());
                } else {
                    loadDashboardView();
                }
            }
        }
    }

    private void loadDashboardView() {
        try {
            int fileCount = fileDao.countByUser(currentUser.getId());
            int folderCount = folderDao.countByUser(currentUser.getId());

            if (dashTotalFilesLabel != null) {
                dashTotalFilesLabel.setText(String.valueOf(fileCount));
            }
            if (dashTotalFoldersLabel != null) {
                dashTotalFoldersLabel.setText(String.valueOf(folderCount));
            }
            if (dashStorageUsedLabel != null) {
                dashStorageUsedLabel
                        .setText(currentUser.getFormattedUsedStorage() + " / " + currentUser.getFormattedQuota());
            }

            // Recent Files Table in Dashboard
            if (dashRecentTable != null) {
                List<FileRecord> recentFiles = fileDao.findRecentByUser(currentUser.getId(), 10);
                List<ItemEntry> items = new ArrayList<>();
                for (FileRecord fr : recentFiles) {
                    items.add(new ItemEntry(fr));
                }
                dashRecentTable.setItems(FXCollections.observableArrayList(items));
            }

            // Recent Activities Stream in Dashboard
            if (dashActivitiesContainer != null) {
                dashActivitiesContainer.getChildren().clear();
                List<ActivityLog> logs = canAccessActivityCatalog()
                        ? activityLogDao.findRecent(8)
                        : activityLogDao.findByUser(currentUser.getId(), 8);

                if (logs.isEmpty()) {
                    Label emptyLbl = new Label("No recent activities.");
                    emptyLbl.setStyle("-fx-text-fill: #94a3b8; -fx-font-style: italic;");
                    dashActivitiesContainer.getChildren().add(emptyLbl);
                } else {
                    for (ActivityLog log : logs) {
                        HBox actRow = new HBox(10.0);
                        actRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                        actRow.getStyleClass().add("activity-item-card");

                        String icon = "📋";
                        String action = log.getAction() != null ? log.getAction().toUpperCase() : "";
                        if (action.contains("UPLOAD"))
                            icon = "⬆";
                        else if (action.contains("FOLDER"))
                            icon = "📁";
                        else if (action.contains("SHARE"))
                            icon = "👥";
                        else if (action.contains("DOWNLOAD"))
                            icon = "⬇";
                        else if (action.contains("PASSWORD"))
                            icon = "🔑";
                        else if (action.contains("TRASH") || action.contains("DELETE"))
                            icon = "🗑";
                        else if (action.contains("LOGIN"))
                            icon = "👤";

                        Label iconLbl = new Label(icon);
                        iconLbl.setStyle("-fx-font-size: 16px; -fx-min-width: 24px; -fx-alignment: center;");

                        VBox textCol = new VBox(2.0);
                        HBox.setHgrow(textCol, Priority.ALWAYS);

                        String titleText = log.getDetails() != null && !log.getDetails().isBlank()
                                ? log.getDetails()
                                : (log.getAction() + " - " + log.getTargetName());
                        Label titleLbl = new Label(titleText);
                        titleLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 11px; -fx-text-fill: #0f172a;");

                        String timeStr = log.getTimestamp() != null ? log.getTimestamp().toString() : "";
                        Label timeLbl = new Label(timeStr);
                        timeLbl.setStyle("-fx-font-size: 10px; -fx-text-fill: #64748b;");

                        textCol.getChildren().addAll(titleLbl, timeLbl);
                        actRow.getChildren().addAll(iconLbl, textCol);
                        dashActivitiesContainer.getChildren().add(actRow);
                    }
                }
            }

            itemCountLabel.setText("System overview ready • " + fileCount + " files • " + folderCount + " folders");
        } catch (SQLException e) {
            showStatus("Failed to load dashboard metrics: " + e.getMessage(), true);
        }
    }

    private void loadStorageAnalysisView() {
        if (storageAnalysisProgressBar != null) {
            storageAnalysisProgressBar.setProgress(currentUser.getStoragePercentage());
        }
        if (storageAnalysisQuotaLabel != null) {
            storageAnalysisQuotaLabel
                    .setText(currentUser.getFormattedUsedStorage() + " used of " + currentUser.getFormattedQuota());
        }

        if (categoryBreakdownContainer != null) {
            categoryBreakdownContainer.getChildren().clear();
            try {
                Map<FileCategory, Long> breakdown = fileDao.getStorageBreakdownByUser(currentUser.getId());
                long totalUsed = currentUser.getUsedStorage();
                if (totalUsed <= 0)
                    totalUsed = 1;

                for (FileCategory cat : FileCategory.values()) {
                    long catBytes = breakdown.getOrDefault(cat, 0L);
                    double pct = (double) catBytes / (double) totalUsed;

                    VBox catBox = new VBox(4.0);
                    HBox topH = new HBox(8.0);
                    topH.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

                    Label catName = new Label(cat.getDisplayName());
                    catName.setStyle("-fx-font-weight: bold; -fx-text-fill: #0f172a;");

                    Region r = new Region();
                    HBox.setHgrow(r, Priority.ALWAYS);

                    String formattedBytes = FileRecord.formatSize(catBytes);
                    Label catUsage = new Label(formattedBytes + " (" + String.format("%.1f%%", pct * 100) + ")");
                    catUsage.setStyle("-fx-text-fill: #64748b; -fx-font-size: 11px;");

                    topH.getChildren().addAll(catName, r, catUsage);

                    ProgressBar pb = new ProgressBar(pct);
                    pb.setMaxWidth(Double.MAX_VALUE);
                    pb.setPrefHeight(8.0);

                    catBox.getChildren().addAll(topH, pb);
                    categoryBreakdownContainer.getChildren().add(catBox);
                }
            } catch (SQLException e) {
                showStatus("Failed to load storage breakdown: " + e.getMessage(), true);
            }
        }
    }

    private void loadSettingsView() {
        if (profileFullNameLabel != null)
            profileFullNameLabel.setText(currentUser.getFullName());
        if (profileRoleBadge != null) {
            profileRoleBadge.setText(currentUser.getRoleName());
            profileRoleBadge.getStyleClass().clear();
            if (currentUser.isAdmin())
                profileRoleBadge.getStyleClass().add("role-badge-admin");
            else if (currentUser.isManager())
                profileRoleBadge.getStyleClass().add("role-badge-manager");
            else
                profileRoleBadge.getStyleClass().add("role-badge-user");
        }
        if (profileUsernameLabel != null)
            profileUsernameLabel.setText("@" + currentUser.getUsername());
        if (profileEmailLabel != null)
            profileEmailLabel.setText(
                    currentUser.getEmail() != null && !currentUser.getEmail().isBlank() ? currentUser.getEmail()
                            : "No email configured");
        if (profileStatusLabel != null)
            profileStatusLabel.setText(currentUser.getStatus() != null ? currentUser.getStatus() : "ACTIVE");
        if (profileQuotaLabel != null)
            profileQuotaLabel.setText(currentUser.getFormattedQuota());
        if (profileUsedLabel != null)
            profileUsedLabel.setText(currentUser.getFormattedUsedStorage() + " ("
                    + String.format("%.1f%%", currentUser.getStoragePercentage() * 100) + ")");

        refreshAvatarDisplays();

        if (loginHistoryTable != null) {
            try {
                List<LoginHistory> histories = loginHistoryDao.findByUser(currentUser.getId(), 25);
                loginHistoryTable.setItems(FXCollections.observableArrayList(histories));
            } catch (SQLException e) {
                showStatus("Failed to load login history: " + e.getMessage(), true);
            }
        }
    }

    private void setupThemePreferences() {
        Preferences prefs = Preferences.userNodeForPackage(DashboardController.class);
        String savedTheme = prefs.get("app_theme", "light");
        String customBg = prefs.get("custom_bg", null);

        if (customBg != null && !customBg.isBlank()) {
            applyCustomBgColor(customBg, false);
            if (themeBgColorPicker != null) {
                try {
                    themeBgColorPicker.setValue(Color.web(customBg));
                } catch (Exception ignored) {
                }
            }
        } else {
            applyTheme(savedTheme, false);
        }
    }

    private void applyTheme(String themeName, boolean savePref) {
        String cssPath = "dark".equalsIgnoreCase(themeName) ? "/css/style-dark.css" : "/css/style-light.css";
        var cssUrl = getClass().getResource(cssPath);
        if (cssUrl != null && rootBorderPane != null && rootBorderPane.getScene() != null) {
            rootBorderPane.getScene().getStylesheets().clear();
            rootBorderPane.getScene().getStylesheets().add(cssUrl.toExternalForm());
        }

        if ("slate".equalsIgnoreCase(themeName)) {
            if (rootBorderPane != null)
                rootBorderPane.setStyle("-fx-background-color: #f1f5f9;");
            if (mainContentContainer != null)
                mainContentContainer.setStyle("-fx-background-color: #f1f5f9;");
            if (themeBgColorPicker != null)
                themeBgColorPicker.setValue(Color.web("#f1f5f9"));
        } else if ("dark".equalsIgnoreCase(themeName)) {
            if (rootBorderPane != null)
                rootBorderPane.setStyle("-fx-background-color: #060b18;");
            if (mainContentContainer != null)
                mainContentContainer.setStyle("-fx-background-color: #060b18;");
            if (themeBgColorPicker != null)
                themeBgColorPicker.setValue(Color.web("#060b18"));
        } else {
            if (rootBorderPane != null)
                rootBorderPane.setStyle("-fx-background-color: #f8fafc;");
            if (mainContentContainer != null)
                mainContentContainer.setStyle("-fx-background-color: #f8fafc;");
            if (themeBgColorPicker != null)
                themeBgColorPicker.setValue(Color.web("#f8fafc"));
        }

        if (savePref) {
            Preferences prefs = Preferences.userNodeForPackage(DashboardController.class);
            prefs.put("app_theme", themeName);
            prefs.remove("custom_bg");
            if (themeStatusLabel != null) {
                themeStatusLabel.setText("✔ Theme switched to " + themeName.toUpperCase());
            }
        }
    }

    private void applyCustomBgColor(String hexColor, boolean savePref) {
        if (rootBorderPane != null)
            rootBorderPane.setStyle("-fx-background-color: " + hexColor + ";");
        if (mainContentContainer != null)
            mainContentContainer.setStyle("-fx-background-color: " + hexColor + ";");

        if (savePref) {
            Preferences prefs = Preferences.userNodeForPackage(DashboardController.class);
            prefs.put("custom_bg", hexColor);
            if (themeStatusLabel != null) {
                themeStatusLabel.setText("✔ Background color set to: " + hexColor);
            }
        }
    }

    @FXML
    private void handleSetThemeLight(ActionEvent event) {
        applyTheme("light", true);
        showStatus("Light Theme activated.", false);
    }

    @FXML
    private void handleSetThemeDark(ActionEvent event) {
        applyTheme("dark", true);
        showStatus("Midnight Dark Theme activated.", false);
    }

    @FXML
    private void handleSetThemeSlate(ActionEvent event) {
        applyTheme("slate", true);
        showStatus("Cool Slate Theme activated.", false);
    }

    @FXML
    private void handleCustomBgColorChanged(ActionEvent event) {
        if (themeBgColorPicker == null)
            return;
        Color c = themeBgColorPicker.getValue();
        if (c != null) {
            String hex = String.format("#%02X%02X%02X",
                    (int) (c.getRed() * 255),
                    (int) (c.getGreen() * 255),
                    (int) (c.getBlue() * 255));
            applyCustomBgColor(hex, true);
        }
    }

    @FXML
    private void handleApplyCustomBgColor(ActionEvent event) {
        handleCustomBgColorChanged(event);
        showStatus("Custom background color applied.", false);
    }

    @FXML
    private void handleResetThemeDefault(ActionEvent event) {
        applyTheme("light", true);
        showStatus("Theme reset to default Light mode.", false);
    }

    @FXML
    private void handleSettingsUpdatePassword(ActionEvent event) {
        if (settingsCurrentPass == null || settingsNewPass == null || settingsConfirmPass == null)
            return;

        String curr = settingsCurrentPass.getText();
        String nPass = settingsNewPass.getText();
        String cPass = settingsConfirmPass.getText();

        if (curr == null || curr.isBlank() || nPass == null || nPass.isBlank() || cPass == null || cPass.isBlank()) {
            showStatus("All password fields are required.", true);
            return;
        }

        if (nPass.length() < 6) {
            showStatus("New password must be at least 6 characters.", true);
            return;
        }

        if (!nPass.equals(cPass)) {
            showStatus("New password and confirmation do not match.", true);
            return;
        }

        if (!PasswordUtil.verifyPassword(curr, currentUser.getPasswordHash())) {
            showStatus("Current password is incorrect.", true);
            return;
        }

        try {
            currentUser.setPasswordHash(PasswordUtil.hashPassword(nPass));
            userDao.updateUser(currentUser);
            activityLogDao.log(new ActivityLog(
                    currentUser.getId(), "UPDATE_PASSWORD", "USER", currentUser.getId(),
                    currentUser.getUsername(), "User updated password in Settings"));
            settingsCurrentPass.clear();
            settingsNewPass.clear();
            settingsConfirmPass.clear();
            showStatus("Password updated successfully!", false);
        } catch (Exception ex) {
            showStatus("Failed to update password: " + ex.getMessage(), true);
        }
    }

    private void loadRecentFiles() {
        if (recentTable == null)
            return;
        try {
            List<RecentFile> list = recentFileDao.findByUser(currentUser.getId(), 50);
            recentTable.setItems(FXCollections.observableArrayList(list));
            itemCountLabel.setText("Showing " + list.size() + " recently accessed files");
            if (recentCountLabel != null) {
                recentCountLabel.setText("Showing " + list.size() + " recent files");
            }
        } catch (SQLException e) {
            showStatus("Failed to load recent files: " + e.getMessage(), true);
        }
    }

    private void populateTagsForItems(List<ItemEntry> entries) {
        List<Integer> fileIds = new ArrayList<>();
        for (ItemEntry e : entries) {
            if (!e.isFolder()) {
                fileIds.add(e.getId());
            }
        }
        if (fileIds.isEmpty())
            return;
        try {
            Map<Integer, List<Tag>> tagsMap = tagDao.getTagsMapForFiles(fileIds);
            for (ItemEntry e : entries) {
                if (!e.isFolder() && tagsMap.containsKey(e.getId())) {
                    e.setTags(tagsMap.get(e.getId()));
                }
            }
        } catch (SQLException ex) {
            System.err.println("Failed to batch load tags for items: " + ex.getMessage());
        }
    }

    private void loadFavorites() {
        masterItemList.clear();
        try {
            List<FileRecord> list = favoriteDao.findFavoritesByUser(currentUser.getId());
            List<ItemEntry> entries = new ArrayList<>();
            for (FileRecord f : list) {
                ItemEntry entry = new ItemEntry(f);
                entry.setStarred(true);
                entries.add(entry);
            }
            populateTagsForItems(entries);
            masterItemList.addAll(entries);
            updateItemCount();
        } catch (SQLException e) {
            showStatus("Failed to load favorites: " + e.getMessage(), true);
        }
    }

    private void loadMyFiles() {
        masterItemList.clear();
        try {
            Set<Integer> favIds = favoriteDao.getFavoriteFileIds(currentUser.getId());

            // Folders
            List<Folder> subfolders = folderService.getSubfolders(currentFolderId, currentUser.getId());
            for (Folder f : subfolders) {
                masterItemList.add(new ItemEntry(f));
            }

            // Files
            List<FileRecord> files = fileDao.findByFolder(currentFolderId, currentUser.getId());
            List<ItemEntry> fileEntries = new ArrayList<>();
            for (FileRecord f : files) {
                ItemEntry entry = new ItemEntry(f);
                if (favIds.contains(f.getId())) {
                    entry.setStarred(true);
                }
                fileEntries.add(entry);
            }
            populateTagsForItems(fileEntries);
            masterItemList.addAll(fileEntries);

            updateItemCount();
        } catch (SQLException e) {
            showStatus("Failed to load files: " + e.getMessage(), true);
        }
    }

    private void loadSharedFiles() {
        masterItemList.clear();
        try {
            Set<Integer> favIds = favoriteDao.getFavoriteFileIds(currentUser.getId());
            List<FileRecord> shared = fileDao.findSharedWithUser(currentUser.getId());
            List<ItemEntry> fileEntries = new ArrayList<>();
            for (FileRecord f : shared) {
                ItemEntry entry = new ItemEntry(f);
                if (favIds.contains(f.getId())) {
                    entry.setStarred(true);
                }
                fileEntries.add(entry);
            }
            populateTagsForItems(fileEntries);
            masterItemList.addAll(fileEntries);

            updateItemCount();
        } catch (SQLException e) {
            showStatus("Failed to load shared files: " + e.getMessage(), true);
        }
    }

    private void loadTrash() {
        try {
            List<TrashItem> items = currentUser.isAdmin() ? trashDao.findAll()
                    : trashDao.findByDeletedBy(currentUser.getId());
            trashTable.setItems(FXCollections.observableArrayList(items));
            itemCountLabel.setText("Found " + items.size() + " items in recycle bin");
        } catch (SQLException e) {
            showStatus("Failed to load trash: " + e.getMessage(), true);
        }
    }

    private void loadActivity() {
        if (!canAccessActivityCatalog()) {
            activityTable.setItems(FXCollections.observableArrayList());
            return;
        }
        try {
            List<ActivityLog> logs = activityLogDao.findRecent(100);
            activityTable.setItems(FXCollections.observableArrayList(logs));
            itemCountLabel.setText("Showing last " + logs.size() + " system activity records");
        } catch (SQLException e) {
            showStatus("Failed to load activity logs: " + e.getMessage(), true);
        }
    }

    private void loadUsers() {
        try {
            List<User> users = userDao.findAll();
            usersTable.setItems(FXCollections.observableArrayList(users));
            itemCountLabel.setText("Total users: " + users.size());
        } catch (SQLException e) {
            showStatus("Failed to load users: " + e.getMessage(), true);
        }
    }

    private void loadBackups() {
        try {
            List<BackupRecord> backups = backupDao.findAll();
            backupsTable.setItems(FXCollections.observableArrayList(backups));
            itemCountLabel.setText("Found " + backups.size() + " backup archives");
        } catch (SQLException e) {
            showStatus("Failed to load backups: " + e.getMessage(), true);
        }
    }

    // ===================================================================
    // File / Folder Actions
    // ===================================================================

    @FXML
    private void handleUploadFile(ActionEvent event) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select File to Upload");
        File selectedFile = fileChooser.showOpenDialog(App.getPrimaryStage());

        if (selectedFile != null) {
            try {
                FileRecord uploaded = storageService.uploadFile(selectedFile, currentFolderId, currentUser);
                showStatus("Uploaded " + uploaded.getFilename() + " successfully!", false);
                loadMyFiles();
                updateStorageDisplay();
            } catch (Exception e) {
                showStatus("Upload failed: " + e.getMessage(), true);
            }
        }
    }

    @FXML
    private void handleNewFolder(ActionEvent event) {
        TextInputDialog dialog = new TextInputDialog("New Folder");
        dialog.setTitle("Create New Directory");
        dialog.setHeaderText("Create a Folder in Current Path");
        dialog.setContentText("Folder Name:");

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(name -> {
            try {
                Folder f = folderService.createFolder(name, currentFolderId, currentUser);
                showStatus("Folder '" + f.getName() + "' created!", false);
                loadMyFiles();
            } catch (Exception e) {
                showStatus("Failed to create folder: " + e.getMessage(), true);
            }
        });
    }

    private boolean hasViewPermission(FileRecord fileRecord) {
        if (currentUser == null || fileRecord == null)
            return false;
        if (currentUser.isAdmin() || fileRecord.getOwnerId() == currentUser.getId())
            return true;
        if (fileRecord.getCanView() != null)
            return fileRecord.getCanView();
        if (!com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
            try {
                com.filemanagement.model.FilePermission perm = new com.filemanagement.dao.PermissionDao()
                        .findByFileAndUser(fileRecord.getId(), currentUser.getId());
                if (perm != null) return perm.isCanView();
            } catch (Exception ignored) {}
        }
        return !"SHARED".equals(currentView);
    }

    private boolean hasDownloadPermission(FileRecord fileRecord) {
        if (currentUser == null || fileRecord == null)
            return false;
        // Administrator and file owner always have permission to download
        if (currentUser.isAdmin() || fileRecord.getOwnerId() == currentUser.getId()) {
            return true;
        }
        // Check permission flag returned from server for shared files
        if (fileRecord.getCanDownload() != null) {
            return fileRecord.getCanDownload();
        }
        // Fallback to local JDBC PermissionDao only in offline/JDBC mode
        if (!com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
            try {
                com.filemanagement.model.FilePermission perm = new com.filemanagement.dao.PermissionDao()
                        .findByFileAndUser(fileRecord.getId(), currentUser.getId());
                if (perm != null && perm.isCanDownload()) {
                    return true;
                }
            } catch (Exception ignored) {
            }
        }
        return false;
    }

    private boolean hasEditPermission(FileRecord fileRecord) {
        if (currentUser == null || fileRecord == null) return false;
        if (currentUser.isAdmin() || fileRecord.getOwnerId() == currentUser.getId()) return true;
        if (fileRecord.getCanEdit() != null) return fileRecord.getCanEdit();
        if (!com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
            try {
                com.filemanagement.model.FilePermission perm = new com.filemanagement.dao.PermissionDao()
                        .findByFileAndUser(fileRecord.getId(), currentUser.getId());
                if (perm != null) return perm.isCanEdit();
            } catch (Exception ignored) {}
        }
        return false;
    }

    private boolean hasDeletePermission(FileRecord fileRecord) {
        if (currentUser == null || fileRecord == null) return false;
        if (currentUser.isAdmin() || fileRecord.getOwnerId() == currentUser.getId()) return true;
        if (fileRecord.getCanDelete() != null) return fileRecord.getCanDelete();
        if (!com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
            try {
                com.filemanagement.model.FilePermission perm = new com.filemanagement.dao.PermissionDao()
                        .findByFileAndUser(fileRecord.getId(), currentUser.getId());
                if (perm != null) return perm.isCanDelete();
            } catch (Exception ignored) {}
        }
        return false;
    }

    private boolean hasSharePermission(FileRecord fileRecord) {
        if (currentUser == null || fileRecord == null) return false;
        if (currentUser.isAdmin() || fileRecord.getOwnerId() == currentUser.getId()) return true;
        if (fileRecord.getCanShare() != null) return fileRecord.getCanShare();
        if (!com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
            try {
                com.filemanagement.model.FilePermission perm = new com.filemanagement.dao.PermissionDao()
                        .findByFileAndUser(fileRecord.getId(), currentUser.getId());
                if (perm != null) return perm.isCanShare();
            } catch (Exception ignored) {}
        }
        return false;
    }

    private void updateSharedToolbarForSelection(ItemEntry selected) {
        if (selected == null || selected.isFolder() || selected.getFileRecord() == null) {
            if (btnPreview != null) btnPreview.setDisable(false);
            if (btnDownload != null) btnDownload.setDisable(false);
            if (btnRename != null) { btnRename.setVisible(false); btnRename.setManaged(false); }
            if (btnDelete != null) { btnDelete.setVisible(false); btnDelete.setManaged(false); }
            if (btnShare != null) { btnShare.setVisible(false); btnShare.setManaged(false); }
            return;
        }
        FileRecord f = selected.getFileRecord();
        boolean canView = hasViewPermission(f);
        boolean canDownload = hasDownloadPermission(f);
        boolean canEdit = hasEditPermission(f);
        boolean canDelete = hasDeletePermission(f);
        boolean canShare = hasSharePermission(f);

        if (btnPreview != null) {
            btnPreview.setVisible(true);
            btnPreview.setManaged(true);
            btnPreview.setDisable(!canView);
        }
        if (btnDownload != null) {
            btnDownload.setVisible(true);
            btnDownload.setManaged(true);
            btnDownload.setDisable(!canDownload);
        }
        if (btnRename != null) {
            btnRename.setVisible(canEdit);
            btnRename.setManaged(canEdit);
            btnRename.setDisable(!canEdit);
        }
        if (btnDelete != null) {
            btnDelete.setVisible(canDelete);
            btnDelete.setManaged(canDelete);
            btnDelete.setDisable(!canDelete);
        }
        if (btnShare != null) {
            btnShare.setVisible(canShare);
            btnShare.setManaged(canShare);
            btnShare.setDisable(!canShare);
        }
    }

    @FXML
    private void handleDownloadSelected(ActionEvent event) {
        ItemEntry selected = filesTable.getSelectionModel().getSelectedItem();
        if (selected == null || selected.isFolder()) {
            showStatus("Please select a file to download.", true);
            return;
        }

        FileRecord fileRecord = selected.getFileRecord();

        // Enforce Server File Policy: Only Admin can download, or if Admin granted
        // download permission
        if (!hasDownloadPermission(fileRecord)) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Download Restricted");
            alert.setHeaderText("Download Access Restricted by Security Policy");
            alert.setContentText(
                    "Files must remain securely on the project server.\nOnly an Administrator is allowed to download files or explicitly authorize downloads for users.");
            alert.showAndWait();
            showStatus("Download restricted: Administrator permission required to download files from server.", true);
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save File As");
        fileChooser.setInitialFileName(fileRecord.getFilename());
        File dest = fileChooser.showSaveDialog(App.getPrimaryStage());

        if (dest != null) {
            try {
                storageService.downloadFile(fileRecord, dest, currentUser);
                recentFileDao.recordAccess(currentUser.getId(), fileRecord.getId(), "DOWNLOADED");
                showStatus("Downloaded " + fileRecord.getFilename() + " to " + dest.getName(), false);
            } catch (Exception e) {
                showStatus("Download failed: " + e.getMessage(), true);
            }
        }
    }

    @FXML
    private void handleShareSelected(ActionEvent event) {
        ItemEntry selected = filesTable.getSelectionModel().getSelectedItem();
        if (selected == null || selected.isFolder()) {
            showStatus("Please select a file to share.", true);
            return;
        }

        FileRecord file = selected.getFileRecord();
        if (!hasSharePermission(file)) {
            showStatus("Share permission not granted for this file.", true);
            return;
        }
        showShareModal(file);
    }

    private void showShareModal(FileRecord file) {
        try {
            // Load user list: use REST API when authenticated, otherwise JDBC
            List<User> users;
            if (com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
                try {
                    users = new com.filemanagement.api.ActivityLogApiService().searchUsers("");
                } catch (Exception ex) {
                    users = userDao.findAll();
                }
            } else {
                users = userDao.findAll();
            }
            final List<User> usersFinal = users;
            usersFinal.removeIf(u -> u.getId() == currentUser.getId());

            Dialog<Boolean> dialog = new Dialog<>();
            dialog.setTitle("Share File");
            dialog.setHeaderText("Share '" + file.getFilename() + "' with team members");

            ButtonType shareButtonType = new ButtonType("Share File", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(shareButtonType, ButtonType.CANCEL);

            GridPane grid = new GridPane();
            grid.setHgap(10);
            grid.setVgap(12);
            grid.setPadding(new Insets(20, 20, 10, 10));

            ComboBox<User> userCombo = new ComboBox<>(FXCollections.observableArrayList(usersFinal));
            userCombo.setPromptText("Select recipient user");

            CheckBox cbView = new CheckBox("Can View");
            cbView.setSelected(true);
            CheckBox cbDownload = new CheckBox("Can Download");
            cbDownload.setSelected(true);
            CheckBox cbEdit = new CheckBox("Can Edit");
            CheckBox cbDelete = new CheckBox("Can Delete");
            CheckBox cbShare = new CheckBox("Can Share further");

            grid.add(new Label("Recipient:"), 0, 0);
            grid.add(userCombo, 1, 0);
            grid.add(new Label("Permissions:"), 0, 1);
            VBox permBox = new VBox(6, cbView, cbDownload, cbEdit, cbDelete, cbShare);
            grid.add(permBox, 1, 1);

            dialog.getDialogPane().setContent(grid);

            dialog.setResultConverter(dialogButton -> {
                if (dialogButton == shareButtonType) {
                    User targetUser = userCombo.getValue();
                    if (targetUser != null) {
                        try {
                            if (com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
                                // Use REST API path — avoids JDBC / local-DB mismatch
                                new com.filemanagement.api.SharingApiService().shareFile(
                                        file.getId(), targetUser.getUsername(),
                                        cbView.isSelected(), cbDownload.isSelected(),
                                        cbEdit.isSelected(), cbDelete.isSelected(), cbShare.isSelected());
                            } else {
                                sharingService.shareFileWithUser(
                                        file.getId(), targetUser.getId(), currentUser,
                                        cbView.isSelected(), cbDownload.isSelected(),
                                        cbEdit.isSelected(), cbDelete.isSelected(), cbShare.isSelected());
                            }
                            return true;
                        } catch (Exception e) {
                            showStatus("Sharing failed: " + e.getMessage(), true);
                        }
                    }
                }
                return false;
            });

            Optional<Boolean> res = dialog.showAndWait();
            if (res.isPresent() && res.get()) {
                showStatus("File shared successfully!", false);
                if ("SHARED".equals(currentView)) {
                    loadSharedFiles();
                }
            }
        } catch (SQLException e) {
            showStatus("Failed to open share dialog: " + e.getMessage(), true);
        }
    }

    @FXML
    private void handleDeleteSelected(ActionEvent event) {
        ItemEntry selected = filesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showStatus("Select an item to delete.", true);
            return;
        }
        if (!selected.isFolder() && !hasDeletePermission(selected.getFileRecord())) {
            showStatus("Delete permission not granted for this file.", true);
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Move to Trash");
        confirm.setHeaderText("Are you sure you want to move '" + selected.getRawName() + "' to the Recycle Bin?");
        confirm.setContentText("You can restore it later from the Recycle Bin.");

        Optional<ButtonType> res = confirm.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            try {
                if (selected.isFolder()) {
                    folderService.moveToTrash(selected.getFolder(), currentUser);
                } else {
                    storageService.moveToTrash(selected.getFileRecord(), currentUser);
                }
                showStatus("Moved '" + selected.getRawName() + "' to Recycle Bin.", false);
                loadCurrentView();
            } catch (Exception e) {
                showStatus("Delete failed: " + e.getMessage(), true);
            }
        }
    }

    // ===================================================================
    // Trash Handlers
    // ===================================================================

    @FXML
    private void handleRestoreTrash(ActionEvent event) {
        TrashItem selected = trashTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showStatus("Select an item to restore.", true);
            return;
        }

        try {
            if ("FOLDER".equalsIgnoreCase(selected.getItemType())) {
                folderService.restoreFolder(selected.getId(), selected.getItemId(), currentUser);
            } else {
                storageService.restoreFile(selected.getId(), selected.getItemId(), currentUser);
            }
            showStatus("Restored '" + selected.getOriginalName() + "' successfully!", false);
            loadTrash();
        } catch (Exception e) {
            showStatus("Restore failed: " + e.getMessage(), true);
        }
    }

    @FXML
    private void handleDeletePermanentTrash(ActionEvent event) {
        TrashItem selected = trashTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showStatus("Select an item to delete permanently.", true);
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.WARNING);
        confirm.setTitle("Permanent Deletion");
        confirm.setHeaderText("Permanently delete '" + selected.getOriginalName() + "'?");
        confirm.setContentText("This action CANNOT be undone!");

        Optional<ButtonType> res = confirm.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            try {
                if ("FOLDER".equalsIgnoreCase(selected.getItemType())) {
                    folderService.deletePermanently(selected.getId(), selected.getItemId(), currentUser);
                } else {
                    FileRecord f = fileDao.findById(selected.getItemId());
                    if (f != null) {
                        storageService.deletePermanently(selected.getId(), f, currentUser);
                    } else {
                        trashDao.removeFromTrash(selected.getId());
                    }
                }
                showStatus("Permanently deleted '" + selected.getOriginalName() + "'.", false);
                loadTrash();
                updateStorageDisplay();
            } catch (Exception e) {
                showStatus("Permanent deletion failed: " + e.getMessage(), true);
            }
        }
    }

    // ===================================================================
    // User Management Handlers (Admin)
    // ===================================================================

    @FXML
    private void handleAddUser(ActionEvent event) {
        Dialog<User> dialog = new Dialog<>();
        dialog.setTitle("Add New User");
        dialog.setHeaderText("Create a new system user");

        ButtonType createButton = new ButtonType("Create User", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(createButton, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField username = new TextField();
        TextField fullName = new TextField();
        TextField email = new TextField();
        PasswordField password = new PasswordField();
        ComboBox<String> roleCombo = new ComboBox<>(
                FXCollections.observableArrayList("ADMINISTRATOR", "MANAGER", "USER"));
        roleCombo.setValue("USER");

        grid.add(new Label("Username:"), 0, 0);
        grid.add(username, 1, 0);
        grid.add(new Label("Full Name:"), 0, 1);
        grid.add(fullName, 1, 1);
        grid.add(new Label("Email:"), 0, 2);
        grid.add(email, 1, 2);
        grid.add(new Label("Password:"), 0, 3);
        grid.add(password, 1, 3);
        grid.add(new Label("Role:"), 0, 4);
        grid.add(roleCombo, 1, 4);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == createButton) {
                try {
                    User u = new User();
                    u.setUsername(username.getText().trim());
                    u.setFullName(fullName.getText().trim());
                    u.setEmail(email.getText().trim());
                    u.setPasswordHash(PasswordUtil.hashPassword(password.getText()));
                    u.setRoleId(roleCombo.getValue().equals("ADMINISTRATOR") ? 1
                            : roleCombo.getValue().equals("MANAGER") ? 2 : 3);
                    u.setStatus("ACTIVE");
                    userDao.createUser(u);
                    return u;
                } catch (Exception e) {
                    showStatus("Failed to create user: " + e.getMessage(), true);
                }
            }
            return null;
        });

        dialog.showAndWait().ifPresent(u -> {
            showStatus("User '" + u.getUsername() + "' created!", false);
            loadUsers();
        });
    }

    @FXML
    private void handleToggleUserStatus(ActionEvent event) {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showStatus("Select a user to toggle status.", true);
            return;
        }

        if (selected.getId() == currentUser.getId()) {
            showStatus("You cannot suspend your own admin account!", true);
            return;
        }

        String newStatus = "ACTIVE".equalsIgnoreCase(selected.getStatus()) ? "SUSPENDED" : "ACTIVE";
        selected.setStatus(newStatus);
        try {
            if (com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
                new com.filemanagement.api.AuthApiService().updateUserStatus(selected.getId(), newStatus);
            } else {
                userDao.updateUser(selected);
            }
            showStatus("User '" + selected.getUsername() + "' status changed to " + newStatus, false);
            loadUsers();
        } catch (Exception e) {
            showStatus("Failed to update user status: " + e.getMessage(), true);
        }
    }

    @FXML
    private void handleUploadUserAvatar(ActionEvent event) {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showStatus("Select a user in the table first, then click Upload Photo.", true);
            return;
        }
        File imageFile = chooseAvatarImageFile("Upload Profile Photo for " + selected.getUsername());
        if (imageFile == null) return;

        showStatus("Uploading profile photo for " + selected.getUsername() + "...", false);
        new Thread(() -> {
            try {
                User updated = new com.filemanagement.api.AuthApiService()
                        .uploadAvatarForUser(selected.getId(), imageFile);
                Platform.runLater(() -> {
                    if (selected.getId() == currentUser.getId()) {
                        currentUser.setAvatarUrl(updated.getAvatarUrl());
                        refreshAvatarDisplays();
                    }
                    showStatus("Profile photo updated for " + selected.getUsername() + "!", false);
                    loadUsers();
                });
            } catch (Exception e) {
                Platform.runLater(() -> showStatus("Failed to upload photo: " + e.getMessage(), true));
            }
        }).start();
    }

    @FXML
    private void handleUploadMyAvatar(ActionEvent event) {
        File imageFile = chooseAvatarImageFile("Choose Your Profile Photo");
        if (imageFile == null) return;

        showStatus("Uploading your profile photo...", false);
        new Thread(() -> {
            try {
                User updated = new com.filemanagement.api.AuthApiService().uploadMyAvatar(imageFile);
                Platform.runLater(() -> {
                    currentUser.setAvatarUrl(updated.getAvatarUrl());
                    refreshAvatarDisplays();
                    showStatus("Your profile photo has been updated!", false);
                });
            } catch (Exception e) {
                Platform.runLater(() -> showStatus("Failed to upload photo: " + e.getMessage(), true));
            }
        }).start();
    }

    @FXML
    private void handleRemoveMyAvatar(ActionEvent event) {
        new Thread(() -> {
            try {
                new com.filemanagement.api.AuthApiService().removeMyAvatar();
                Platform.runLater(() -> {
                    currentUser.setAvatarUrl(null);
                    refreshAvatarDisplays();
                    showStatus("Profile photo removed.", false);
                });
            } catch (Exception e) {
                Platform.runLater(() -> showStatus("Failed to remove photo: " + e.getMessage(), true));
            }
        }).start();
    }

    private File chooseAvatarImageFile(String title) {
        FileChooser fc = new FileChooser();
        fc.setTitle(title);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "Image Files (*.png, *.jpg, *.jpeg, *.gif, *.webp)",
                "*.png", "*.jpg", "*.jpeg", "*.gif", "*.webp"));
        return fc.showOpenDialog(App.getPrimaryStage());
    }

    private void refreshAvatarDisplays() {
        String avatarUrl = currentUser != null ? currentUser.getAvatarUrl() : null;
        boolean hasAvatar = avatarUrl != null && !avatarUrl.isBlank();
        if (btnRemoveMyAvatar != null) {
            btnRemoveMyAvatar.setVisible(hasAvatar);
            btnRemoveMyAvatar.setManaged(hasAvatar);
        }
        loadAvatarInto(avatarUrl, topProfileAvatarView, topProfileFallbackIcon, 28.0);
        loadAvatarInto(avatarUrl, profileAvatarView, profileAvatarFallback, 68.0);
    }

    private void loadAvatarInto(String avatarUrl, ImageView imageView, Label fallbackLabel, double size) {
        if (imageView == null) return;
        if (avatarUrl == null || avatarUrl.isBlank()) {
            imageView.setImage(null);
            imageView.setVisible(false);
            if (fallbackLabel != null) fallbackLabel.setVisible(true);
            return;
        }
        new Thread(() -> {
            try {
                byte[] bytes = new com.filemanagement.api.AuthApiService().fetchAvatarBytes(avatarUrl);
                if (bytes != null && bytes.length > 0) {
                    Image img = new Image(new ByteArrayInputStream(bytes));
                    Platform.runLater(() -> {
                        imageView.setImage(img);
                        imageView.setFitWidth(size);
                        imageView.setFitHeight(size);
                        imageView.setClip(new Circle(size / 2.0, size / 2.0, size / 2.0));
                        imageView.setVisible(true);
                        if (fallbackLabel != null) fallbackLabel.setVisible(false);
                    });
                }
            } catch (Exception ignored) {
                // Keep fallback icon visible if avatar cannot be loaded
            }
        }).start();
    }

    // ===================================================================
    // Backup Handlers (Admin)
    // ===================================================================

    @FXML
    private void handleCreateBackup(ActionEvent event) {
        try {
            BackupRecord rec = backupService.createDatabaseBackup(currentUser);
            showStatus("Backup archive created: " + rec.getBackupName() + " (" + rec.getFormattedSize() + ")", false);
            loadBackups();
        } catch (Exception e) {
            showStatus("Backup failed: " + e.getMessage(), true);
        }
    }

    // ===================================================================
    // Sign Out
    // ===================================================================

    @FXML
    private void handleSignOut(ActionEvent event) {
        new AuthService().logout();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
            Parent root = loader.load();

            Stage stage = App.getPrimaryStage();
            Scene scene = new Scene(root, 900, 600);
            scene.getStylesheets().add(getClass().getResource("/css/style.css").toExternalForm());

            stage.setTitle("Secure Multi-User Desktop File Management System - Login");
            App.setApplicationIcon(stage);
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ===================================================================
    // Helpers
    // ===================================================================

    private void setActiveNav(Button active) {
        Button[] all = {
                navDashboard, navMyFiles, navFavorites, navRecent, navShared, navTrash,
                navStorage, navSettings, navPdf, navDocs, navImages, navVideos,
                navSpreadsheets, navActivity, navUsers, navBackups, navHealth
        };
        for (Button b : all) {
            if (b != null) {
                b.getStyleClass().remove("btn-nav-active");
            }
        }
        if (active != null) {
            active.getStyleClass().add("btn-nav-active");
        }
    }

    private void showOnlyView(VBox viewToShow) {
        VBox[] allViews = {
                dashboardView, filesView, recentView, trashView,
                activityView, usersView, backupsView, healthView,
                storageView, settingsView
        };
        for (VBox v : allViews) {
            if (v != null) {
                boolean match = (v == viewToShow);
                v.setVisible(match);
                v.setManaged(match);
            }
        }
        if (actionToolbar != null) {
            boolean showToolbar = (viewToShow == filesView);
            actionToolbar.setVisible(showToolbar);
            actionToolbar.setManaged(showToolbar);
        }
    }

    private void enableFileActions(boolean enable) {
        btnUpload.setVisible(enable);
        btnUpload.setManaged(enable);
        btnNewFolder.setVisible(enable);
        btnNewFolder.setManaged(enable);
        btnRename.setVisible(enable);
        btnRename.setManaged(enable);
        btnPreview.setVisible(enable);
        btnPreview.setManaged(enable);
        // Reset button states when switching away from Shared With Me
        if (enable) {
            btnPreview.setText("Preview");
            btnPreview.setDisable(false);
            btnDownload.setDisable(false);
            btnRename.setDisable(false);
            btnShare.setDisable(false);
            btnDelete.setDisable(false);
        }
        btnDownload.setVisible(enable);
        btnDownload.setManaged(enable);
        if (btnFavorite != null) {
            btnFavorite.setVisible(enable);
            btnFavorite.setManaged(enable);
        }
        if (btnManageTags != null) {
            btnManageTags.setVisible(enable);
            btnManageTags.setManaged(enable);
        }
        btnZip.setVisible(enable);
        btnZip.setManaged(enable);
        btnVersions.setVisible(enable);
        btnVersions.setManaged(enable);
        btnShare.setVisible(enable);
        btnShare.setManaged(enable);
        btnEncrypt.setVisible(enable);
        btnEncrypt.setManaged(enable);
        btnDecrypt.setVisible(enable);
        btnDecrypt.setManaged(enable);
        btnDelete.setVisible(enable);
        btnDelete.setManaged(enable);
    }

    @FXML
    private void handleToggleFavoriteSelected(ActionEvent event) {
        ItemEntry selected = filesTable.getSelectionModel().getSelectedItem();
        if (selected == null || selected.isFolder()) {
            showStatus("Please select a file to star / unstar", true);
            return;
        }
        toggleItemFavorite(selected);
    }

    private void toggleItemFavorite(ItemEntry item) {
        if (item == null || item.isFolder())
            return;
        try {
            boolean isNowStarred = favoriteDao.toggleFavorite(currentUser.getId(), item.getId());
            item.setStarred(isNowStarred);
            filesTable.refresh();
            if (isNowStarred) {
                showStatus("Added '" + item.getRawName() + "' to favorites ⭐", false);
            } else {
                showStatus("Removed '" + item.getRawName() + "' from favorites", false);
                if ("FAVORITES".equals(currentView)) {
                    masterItemList.remove(item);
                    updateItemCount();
                }
            }
        } catch (SQLException e) {
            showStatus("Failed to update favorite: " + e.getMessage(), true);
        }
    }

    @FXML
    private void handleManageTagsSelected(ActionEvent event) {
        ItemEntry selected = filesTable.getSelectionModel().getSelectedItem();
        if (selected == null || selected.isFolder()) {
            showStatus("Please select a file to manage tags.", true);
            return;
        }

        FileRecord fileRecord = selected.getFileRecord();
        int fileId = fileRecord.getId();

        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setTitle("Manage Tags");
        dialog.setHeaderText("Tags for: " + selected.getRawName());

        ButtonType saveBtnType = new ButtonType("Save Changes", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtnType, ButtonType.CANCEL);

        VBox contentBox = new VBox(12);
        contentBox.setPadding(new Insets(16));
        contentBox.setPrefWidth(380);

        Label lblExisting = new Label("Select Tags to Apply:");
        lblExisting.setStyle("-fx-font-weight: bold; -fx-text-fill: #0f172a;");

        VBox tagCheckBoxesBox = new VBox(8);
        Map<Tag, CheckBox> tagCheckBoxMap = new HashMap<>();

        Runnable[] reloadTagList = new Runnable[1];
        reloadTagList[0] = () -> {
            tagCheckBoxesBox.getChildren().clear();
            tagCheckBoxMap.clear();
            try {
                List<Tag> userTags = tagDao.findTagsByUser(currentUser.getId());
                Set<Integer> assignedTagIds = new HashSet<>();
                for (Tag t : selected.getTags()) {
                    assignedTagIds.add(t.getTagId());
                }

                if (userTags.isEmpty()) {
                    Label noTags = new Label("No tags created yet. Create one below!");
                    noTags.setStyle("-fx-text-fill: #64748b; -fx-font-style: italic;");
                    tagCheckBoxesBox.getChildren().add(noTags);
                } else {
                    for (Tag t : userTags) {
                        HBox tagRow = new HBox(8);
                        tagRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

                        CheckBox cb = new CheckBox(t.getName());
                        cb.setSelected(assignedTagIds.contains(t.getTagId()));
                        cb.setStyle("-fx-text-fill: #0f172a;");

                        Label pill = new Label("  ");
                        pill.setStyle("-fx-background-color: " + t.getColor()
                                + "; -fx-background-radius: 6px; -fx-pref-width: 14px; -fx-pref-height: 14px;");

                        Region spacer = new Region();
                        HBox.setHgrow(spacer, Priority.ALWAYS);

                        Button delBtn = new Button("✕");
                        delBtn.setStyle(
                                "-fx-background-color: transparent; -fx-text-fill: #ef4444; -fx-font-size: 11px; -fx-cursor: hand; -fx-padding: 2px 6px;");
                        delBtn.setTooltip(new Tooltip("Delete tag definition"));
                        delBtn.setOnAction(e -> {
                            try {
                                tagDao.deleteTag(currentUser.getId(), t.getTagId());
                                reloadTagList[0].run();
                                refreshTagFilterItems();
                            } catch (SQLException ex) {
                                showStatus("Failed to delete tag: " + ex.getMessage(), true);
                            }
                        });

                        tagRow.getChildren().addAll(pill, cb, spacer, delBtn);
                        tagCheckBoxesBox.getChildren().add(tagRow);
                        tagCheckBoxMap.put(t, cb);
                    }
                }
            } catch (SQLException e) {
                tagCheckBoxesBox.getChildren().add(new Label("Failed to load tags: " + e.getMessage()));
            }
        };

        reloadTagList[0].run();

        Separator sep = new Separator();

        Label lblCreate = new Label("Create New Tag:");
        lblCreate.setStyle("-fx-font-weight: bold; -fx-text-fill: #0f172a;");

        HBox createBox = new HBox(8);
        createBox.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        TextField tagNameInput = new TextField();
        tagNameInput.setPromptText("Tag name (e.g. Urgent, Work)");
        HBox.setHgrow(tagNameInput, Priority.ALWAYS);

        ColorPicker colorPicker = new ColorPicker(Color.web("#3b82f6"));
        colorPicker.setPrefWidth(65);

        Button btnAddTag = new Button("➕ Add");
        btnAddTag.getStyleClass().add("btn-primary");
        btnAddTag.setOnAction(e -> {
            String name = tagNameInput.getText();
            if (name == null || name.trim().isEmpty()) {
                return;
            }
            Color c = colorPicker.getValue();
            String hex = String.format("#%02x%02x%02x",
                    (int) (c.getRed() * 255),
                    (int) (c.getGreen() * 255),
                    (int) (c.getBlue() * 255));
            try {
                tagDao.createTag(currentUser.getId(), name.trim(), hex);
                tagNameInput.clear();
                reloadTagList[0].run();
                refreshTagFilterItems();
            } catch (SQLException ex) {
                showStatus("Failed to create tag: " + ex.getMessage(), true);
            }
        });

        createBox.getChildren().addAll(tagNameInput, colorPicker, btnAddTag);

        HBox paletteBox = new HBox(6);
        paletteBox.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        String[] swatches = new String[] {
                "#ef4444", "#f97316", "#f59e0b", "#10b981", "#06b6d4", "#3b82f6", "#8b5cf6", "#ec4899", "#64748b"
        };
        for (String hex : swatches) {
            Button dot = new Button();
            dot.setStyle("-fx-background-color: " + hex
                    + "; -fx-min-width: 16px; -fx-min-height: 16px; -fx-max-width: 16px; -fx-max-height: 16px; -fx-background-radius: 8px; -fx-padding: 0; -fx-cursor: hand;");
            dot.setOnAction(ev -> colorPicker.setValue(Color.web(hex)));
            paletteBox.getChildren().add(dot);
        }

        contentBox.getChildren().addAll(lblExisting, tagCheckBoxesBox, sep, lblCreate, createBox, paletteBox);
        dialog.getDialogPane().setContent(contentBox);

        dialog.setResultConverter(button -> button == saveBtnType);

        dialog.showAndWait().ifPresent(saved -> {
            if (saved) {
                try {
                    List<Tag> updatedTags = new ArrayList<>();
                    for (Map.Entry<Tag, CheckBox> mapEntry : tagCheckBoxMap.entrySet()) {
                        Tag t = mapEntry.getKey();
                        boolean isChecked = mapEntry.getValue().isSelected();
                        boolean wasAssigned = selected.getTags().contains(t);

                        if (isChecked && !wasAssigned) {
                            tagDao.assignTagToFile(fileId, t.getTagId());
                            updatedTags.add(t);
                        } else if (!isChecked && wasAssigned) {
                            tagDao.removeTagFromFile(fileId, t.getTagId());
                        } else if (isChecked && wasAssigned) {
                            updatedTags.add(t);
                        }
                    }
                    selected.setTags(updatedTags);
                    filesTable.refresh();
                    refreshTagFilterItems();
                    applyFilters();
                    activityLogDao.log(new ActivityLog(
                            currentUser.getId(), "TAGS_UPDATED", "FILE", fileId,
                            selected.getRawName(), "Updated tags for file"));
                    showStatus("Tags updated for '" + selected.getRawName() + "'", false);
                } catch (SQLException e) {
                    showStatus("Failed to update tags: " + e.getMessage(), true);
                }
            }
        });
    }

    @FXML
    private void handlePreviewSelected(ActionEvent event) {
        ItemEntry selected = filesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showStatus("Select a file or folder to preview.", true);
            return;
        }

        if (selected.isFolder()) {
            Alert info = new Alert(Alert.AlertType.INFORMATION);
            info.setTitle("Folder Details");
            info.setHeaderText("Directory: " + selected.getFolder().getName());
            info.setContentText("Full Path: " + selected.getFolder().getPath() + "\nOwner: " + selected.getOwnerName()
                    + "\nLast Updated: " + selected.getModifiedAt());
            info.showAndWait();
            return;
        }

        FileRecord fileRecord = selected.getFileRecord();
        previewFileRecord(fileRecord);
    }

    private void previewFileRecord(FileRecord fileRecord) {
        if (fileRecord == null) return;
        if (!hasViewPermission(fileRecord)) {
            showStatus("View permission is not granted for this file.", true);
            return;
        }
        File diskFile = null;
        if (fileRecord.getStoragePath() != null && !fileRecord.getStoragePath().isBlank()) {
            diskFile = new File(fileRecord.getStoragePath());
        }

        if (diskFile == null || !diskFile.exists()) {
            // Check if connected to Spring Boot server - fetch file to temporary preview cache so it opens inside project
            if (com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
                try {
                    java.nio.file.Path temp = Files.createTempFile("fms_preview_", "_" + fileRecord.getFilename());
                    temp.toFile().deleteOnExit();
                    new com.filemanagement.api.FileApiService().downloadFileForPreview(fileRecord.getId(), temp);
                    diskFile = temp.toFile();
                } catch (Exception e) {
                    showStatus("Failed to retrieve file from server for in-project preview: " + e.getMessage(), true);
                    return;
                }
            } else {
                showStatus("File not found on storage disk: " + (fileRecord.getStoragePath() != null ? fileRecord.getStoragePath() : "remote server"), true);
                return;
            }
        }

        recentFileDao.recordAccess(currentUser.getId(), fileRecord.getId(), "OPENED");

        String ext = fileRecord.getExtension();
        Dialog<Void> previewDialog = new Dialog<>();
        previewDialog.setTitle("Preview: " + fileRecord.getFilename());
        previewDialog.setHeaderText(fileRecord.getFilename() + " (" + fileRecord.getFormattedSize() + ") - " + fileRecord.getFileCategory().getDisplayName());
        previewDialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        final File targetDiskFile = diskFile;

        // Bottom toolbar available for all previewed files
        HBox previewBottomBar = new HBox(10);
        previewBottomBar.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);
        previewBottomBar.setPadding(new Insets(10, 0, 0, 0));

        Button btnOpenInDesktop = new Button("🖥 Open in Desktop Application");
        btnOpenInDesktop.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8px 16px; -fx-background-radius: 6px; -fx-cursor: hand;");
        btnOpenInDesktop.setOnAction(e -> {
            try {
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                    Desktop.getDesktop().open(targetDiskFile);
                    recentFileDao.recordAccess(currentUser.getId(), fileRecord.getId(), "OPENED");
                    showStatus("Opened '" + fileRecord.getFilename() + "' in system desktop application.", false);
                } else {
                    showStatus("Desktop integration is not supported on this operating system.", true);
                }
            } catch (Exception ex) {
                showStatus("Failed to open file in desktop app: " + ex.getMessage(), true);
            }
        });

        boolean canDownloadFile = hasDownloadPermission(fileRecord);
        Label serverNotice = new Label(canDownloadFile
                ? "🔒 Stored securely on server"
                : "👁 View-only access (Download restricted by sender)");
        serverNotice.setStyle("-fx-text-fill: #64748b; -fx-font-size: 11px;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        previewBottomBar.getChildren().addAll(serverNotice, spacer, btnOpenInDesktop);

        if (ext.matches("png|jpg|jpeg|gif|bmp")) {
            try {
                Image image = new Image(diskFile.toURI().toString(), 700, 480, true, true);
                ImageView imageView = new ImageView(image);
                imageView.setPreserveRatio(true);
                VBox box = new VBox(8, new ScrollPane(imageView), previewBottomBar);
                previewDialog.getDialogPane().setContent(box);
            } catch (Exception e) {
                VBox box = new VBox(8, new Label("Failed to load image preview: " + e.getMessage()), previewBottomBar);
                previewDialog.getDialogPane().setContent(box);
            }
        } else if (ext.matches("txt|json|sql|xml|md|java|properties|csv|log|html|css|js|py|c|cpp")) {
            try {
                String text = Files.readString(diskFile.toPath());
                TextArea textArea = new TextArea(text);
                textArea.setEditable(false);
                textArea.setWrapText(true);
                textArea.setPrefSize(700, 420);
                textArea.setStyle("-fx-font-family: 'Consolas', monospace; -fx-background-color: #ffffff; -fx-text-fill: #0f172a; -fx-border-color: #cbd5e1;");
                VBox box = new VBox(8, textArea, previewBottomBar);
                previewDialog.getDialogPane().setContent(box);
            } catch (Exception e) {
                VBox box = new VBox(8, new Label("Failed to read text file: " + e.getMessage()), previewBottomBar);
                previewDialog.getDialogPane().setContent(box);
            }
        } else if (ext.matches("mp4|webm|avi|mov|mkv")) {
            VBox videoBox = new VBox(12);
            videoBox.setPadding(new Insets(16));
            videoBox.setStyle("-fx-background-color: #0f172a; -fx-background-radius: 8px;");

            // Check if companion meeting recording metadata exists
            File metaFile = new File(diskFile.getAbsolutePath() + ".meta.json");
            boolean isMeetingRecording = metaFile.exists();

            HBox actionButtons = new HBox(10);
            actionButtons.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

            Button btnPlay = new Button("▶ Play in Media Player");
            btnPlay.setStyle("-fx-background-color: #10b981; -fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 13px; -fx-padding: 8px 18px; -fx-background-radius: 6px; -fx-cursor: hand;");
            btnPlay.setOnAction(e -> {
                try {
                    Desktop.getDesktop().open(targetDiskFile);
                    recentFileDao.recordAccess(currentUser.getId(), fileRecord.getId(), "OPENED");
                    showStatus("Playing '" + fileRecord.getFilename() + "' in system media player.", false);
                } catch (Exception ex) {
                    showStatus("Cannot open system player: " + ex.getMessage(), true);
                }
            });

            Button btnOpenFolder = new Button("📁 Open in Folder");
            btnOpenFolder.setStyle("-fx-background-color: #334155; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 8px 16px; -fx-background-radius: 6px; -fx-cursor: hand;");
            btnOpenFolder.setOnAction(e -> {
                try {
                    Desktop.getDesktop().open(targetDiskFile.getParentFile());
                } catch (Exception ex) {
                    showStatus("Cannot open folder: " + ex.getMessage(), true);
                }
            });
            actionButtons.getChildren().add(btnPlay);
            if (canDownloadFile) {
                actionButtons.getChildren().add(btnOpenFolder);
            }

            VBox detailsBox = new VBox(4);
            detailsBox.getChildren().addAll(
                new Label("File: " + fileRecord.getFilename()),
                new Label("Size: " + fileRecord.getFormattedSize() + " | Format: " + fileRecord.getFileType()),
                new Label("Checksum (SHA-256): " + fileRecord.getChecksum()),
                new Label("Location: " + targetDiskFile.getAbsolutePath())
            );
            detailsBox.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px;");
            for (var node : detailsBox.getChildren()) {
                if (node instanceof Label l) l.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px;");
            }

            if (isMeetingRecording) {
                // Meeting recording with metadata and transcripts
                String topic = "Meeting Session";
                String host = "-";
                String guest = "-";
                String duration = "-";
                String transcriptText = "";

                try {
                    String json = Files.readString(metaFile.toPath());
                    topic = com.filemanagement.api.JsonUtil.getString(json, "topic");
                    host = com.filemanagement.api.JsonUtil.getString(json, "host");
                    guest = com.filemanagement.api.JsonUtil.getString(json, "guest");
                    duration = com.filemanagement.api.JsonUtil.getString(json, "formattedDuration");
                    if (topic == null) topic = "Meeting Session";
                    if (host == null) host = "-";
                    if (guest == null) guest = "-";
                    if (duration == null) duration = "-";

                    List<String> entries = com.filemanagement.api.JsonUtil.splitArray(json);
                    StringBuilder sb = new StringBuilder();
                    for (String entry : entries) {
                        String time = com.filemanagement.api.JsonUtil.getString(entry, "time");
                        String sender = com.filemanagement.api.JsonUtil.getString(entry, "sender");
                        String text = com.filemanagement.api.JsonUtil.getString(entry, "text");
                        if (sender != null && text != null) {
                            sb.append("[").append(time != null ? time : "00:00").append("] ")
                              .append(sender).append(": ").append(text).append("\n");
                        }
                    }
                    transcriptText = sb.toString();
                } catch (Exception ignored) {}

                Label titleLabel = new Label("📹 P2P Meeting Recording: " + topic);
                titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #38bdf8;");

                HBox badgesBox = new HBox(10);
                badgesBox.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                Label lblHost = new Label("👑 Host: " + host);
                lblHost.setStyle("-fx-background-color: #3b82f6; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 3px 8px; -fx-background-radius: 4px;");
                Label lblGuest = new Label("👤 Guest: " + guest);
                lblGuest.setStyle("-fx-background-color: #6366f1; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 3px 8px; -fx-background-radius: 4px;");
                Label lblDur = new Label("⏱ Duration: " + duration);
                lblDur.setStyle("-fx-background-color: #059669; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 3px 8px; -fx-background-radius: 4px;");
                badgesBox.getChildren().addAll(lblHost, lblGuest, lblDur);

                videoBox.getChildren().addAll(titleLabel, badgesBox, detailsBox, actionButtons);

                if (!transcriptText.isBlank()) {
                    Label tTitle = new Label("Recorded Discussion Dialogue:");
                    tTitle.setStyle("-fx-text-fill: #f8fafc; -fx-font-weight: bold; -fx-font-size: 12px;");
                    TextArea transArea = new TextArea(transcriptText);
                    transArea.setEditable(false);
                    transArea.setPrefHeight(150);
                    transArea.setStyle("-fx-font-family: 'Consolas', monospace; -fx-background-color: #1e293b; -fx-text-fill: #f8fafc;");
                    videoBox.getChildren().addAll(tTitle, transArea);
                }
            } else {
                // Regular uploaded video file
                Label titleLabel = new Label("🎬 Video Media: " + fileRecord.getFilename());
                titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #38bdf8;");

                HBox badgesBox = new HBox(10);
                badgesBox.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                Label lblType = new Label("🎥 " + ext.toUpperCase() + " VIDEO");
                lblType.setStyle("-fx-background-color: #0284c7; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 3px 8px; -fx-background-radius: 4px;");
                Label lblSize = new Label("💾 " + fileRecord.getFormattedSize());
                lblSize.setStyle("-fx-background-color: #059669; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 3px 8px; -fx-background-radius: 4px;");
                Label lblOwner = new Label("👤 Owner: " + (fileRecord.getOwnerName() != null ? fileRecord.getOwnerName() : "System"));
                lblOwner.setStyle("-fx-background-color: #475569; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 3px 8px; -fx-background-radius: 4px;");
                badgesBox.getChildren().addAll(lblType, lblSize, lblOwner);

                Label hintLabel = new Label("💡 Tip: Click 'Play in Media Player' below to watch this video in your default media player (e.g. Windows Media Player, VLC, or Movies & TV).");
                hintLabel.setWrapText(true);
                hintLabel.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 12px; -fx-font-style: italic; -fx-padding: 4px 0;");

                videoBox.getChildren().addAll(titleLabel, badgesBox, hintLabel, detailsBox, actionButtons);
            }

            videoBox.getChildren().add(previewBottomBar);
            previewDialog.getDialogPane().setContent(videoBox);
        } else {
            VBox metaBox = new VBox(10);
            metaBox.setPadding(new Insets(16));
            metaBox.getChildren().addAll(
                new Label("📄 " + fileRecord.getFilename()) {{ setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0f172a;"); }},
                new Label("Category: " + fileRecord.getFileCategory().getDisplayName()),
                new Label("MIME Type: " + fileRecord.getFileType()),
                new Label("Size: " + fileRecord.getFormattedSize()),
                new Label("Checksum (SHA-256): " + fileRecord.getChecksum()),
                new Label("Server Location: " + (fileRecord.getStoragePath() != null ? fileRecord.getStoragePath() : "Secure Cloud / DB Storage")),
                new Label("Owner: " + fileRecord.getOwnerName()),
                new Label("Uploaded At: " + fileRecord.getCreatedAt()),
                new Separator(),
                previewBottomBar
            );
            previewDialog.getDialogPane().setContent(metaBox);
        }

        previewDialog.showAndWait();
    }

    private void openFileInDesktopApp(FileRecord fileRecord) {
        if (fileRecord == null)
            return;
        if (!hasViewPermission(fileRecord)) {
            showStatus("View permission is not granted for this file.", true);
            return;
        }
        File diskFile = null;
        if (fileRecord.getStoragePath() != null && !fileRecord.getStoragePath().isBlank()) {
            diskFile = new File(fileRecord.getStoragePath());
        }

        if (diskFile == null || !diskFile.exists()) {
            if (com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
                try {
                    java.nio.file.Path temp = Files.createTempFile("fms_desktop_", "_" + fileRecord.getFilename());
                    temp.toFile().deleteOnExit();
                    new com.filemanagement.api.FileApiService().downloadFileForPreview(fileRecord.getId(), temp);
                    diskFile = temp.toFile();
                } catch (Exception e) {
                    showStatus("Failed to retrieve file from server: " + e.getMessage(), true);
                    return;
                }
            } else {
                showStatus(
                        "File not found on storage disk: "
                                + (fileRecord.getStoragePath() != null ? fileRecord.getStoragePath() : "remote server"),
                        true);
                return;
            }
        }

        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(diskFile);
                recentFileDao.recordAccess(currentUser.getId(), fileRecord.getId(), "OPENED");
                showStatus("Opened '" + fileRecord.getFilename() + "' in system desktop application.", false);
            } else {
                showStatus("Desktop integration is not supported on this operating system.", true);
            }
        } catch (Exception ex) {
            showStatus("Failed to open file in desktop app: " + ex.getMessage(), true);
        }
    }

    @FXML
    private void handleZipExport(ActionEvent event) {
        List<File> filesToZip = new ArrayList<>();
        ItemEntry selected = filesTable.getSelectionModel().getSelectedItem();

        if (selected != null && !selected.isFolder()) {
            File f = new File(selected.getFileRecord().getStoragePath());
            if (f.exists())
                filesToZip.add(f);
        } else {
            for (ItemEntry item : masterItemList) {
                if (!item.isFolder()) {
                    File f = new File(item.getFileRecord().getStoragePath());
                    if (f.exists())
                        filesToZip.add(f);
                }
            }
        }

        if (filesToZip.isEmpty()) {
            showStatus("No files available in this directory to package into ZIP archive.", true);
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Compressed ZIP Archive");
        fileChooser.setInitialFileName("FMS_Export_" + System.currentTimeMillis() + ".zip");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("ZIP Archive (*.zip)", "*.zip"));
        File destZip = fileChooser.showSaveDialog(App.getPrimaryStage());

        if (destZip != null) {
            try {
                ZipUtil.zipFiles(filesToZip, destZip);
                showStatus("Created ZIP archive with " + filesToZip.size() + " files at: " + destZip.getName(), false);
            } catch (Exception e) {
                showStatus("Zip creation failed: " + e.getMessage(), true);
            }
        }
    }

    @FXML
    private void handleShowNotifications(ActionEvent event) {
        try {
            List<Notification> list = notificationService.getUserNotifications(currentUser.getId());
            Dialog<Void> dialog = new Dialog<>();
            dialog.setTitle("Notifications & System Alerts");
            dialog.setHeaderText("Your Recent Alerts & Shared Items (" + list.size() + ")");
            dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

            ListView<String> listView = new ListView<>();
            listView.setPrefSize(520, 320);

            if (list.isEmpty()) {
                listView.getItems().add("No notifications yet.");
            } else {
                for (Notification n : list) {
                    String line = String.format("[%s] %s\n%s (%s)", n.getType(), n.getTitle(), n.getMessage(),
                            n.getCreatedAt());
                    listView.getItems().add(line);
                }
            }

            dialog.getDialogPane().setContent(listView);
            dialog.showAndWait();

            // Mark all as read
            notificationService.markAllAsRead(currentUser.getId());
            updateNotificationBadge();
        } catch (SQLException e) {
            showStatus("Failed to load notifications: " + e.getMessage(), true);
        }
    }

    private void updateNotificationBadge() {
        int unread = notificationService.getUnreadCount(currentUser.getId());
        if (btnNotifications != null) {
            if (unread > 0) {
                btnNotifications.setText("🔔");
                btnNotifications.setStyle("-fx-background-color: #b45309; -fx-text-fill: #fef3c7;");
            } else {
                btnNotifications.setText("🔔");
                btnNotifications.setStyle("");
            }
        }
        if (notifBadgeLabel != null) {
            if (unread > 0) {
                notifBadgeLabel.setText(String.valueOf(unread));
                notifBadgeLabel.setVisible(true);
                notifBadgeLabel.setManaged(true);
            } else {
                notifBadgeLabel.setVisible(false);
                notifBadgeLabel.setManaged(false);
            }
        }
    }

    @FXML
    private void handleVersionHistory(ActionEvent event) {
        ItemEntry selected = filesTable.getSelectionModel().getSelectedItem();
        if (selected == null || selected.isFolder()) {
            showStatus("Please select a file to view version history.", true);
            return;
        }

        FileRecord fileRecord = selected.getFileRecord();
        try {
            List<FileVersion> versions = versionService.getVersionHistory(fileRecord.getId());

            Dialog<Void> dialog = new Dialog<>();
            dialog.setTitle("Version History: " + fileRecord.getFilename());
            dialog.setHeaderText("Revisions for " + fileRecord.getFilename() + " (Current Size: "
                    + fileRecord.getFormattedSize() + ")");
            dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

            VBox contentBox = new VBox(12);
            contentBox.setPrefWidth(600);

            TableView<FileVersion> vTable = new TableView<>(FXCollections.observableArrayList(versions));
            TableColumn<FileVersion, Integer> colVer = new TableColumn<>("Ver #");
            colVer.setCellValueFactory(new PropertyValueFactory<>("versionNumber"));
            colVer.setPrefWidth(60);

            TableColumn<FileVersion, String> colSize = new TableColumn<>("Size");
            colSize.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getFormattedSize()));
            colSize.setPrefWidth(90);

            TableColumn<FileVersion, String> colAuthor = new TableColumn<>("Author");
            colAuthor.setCellValueFactory(new PropertyValueFactory<>("createdByName"));
            colAuthor.setPrefWidth(120);

            TableColumn<FileVersion, String> colNote = new TableColumn<>("Change Summary");
            colNote.setCellValueFactory(new PropertyValueFactory<>("changeSummary"));
            colNote.setPrefWidth(180);

            TableColumn<FileVersion, String> colDate = new TableColumn<>("Date");
            colDate.setCellValueFactory(cell -> new SimpleStringProperty(
                    cell.getValue().getCreatedAt() != null ? cell.getValue().getCreatedAt().toString() : "-"));
            colDate.setPrefWidth(140);

            vTable.getColumns().addAll(colVer, colSize, colAuthor, colNote, colDate);
            vTable.setPrefHeight(220);

            HBox actionsBar = new HBox(10);
            Button btnRevert = new Button("♻️ Revert to Selected Version");
            btnRevert.getStyleClass().add("btn-secondary");
            btnRevert.setOnAction(e -> {
                FileVersion targetVer = vTable.getSelectionModel().getSelectedItem();
                if (targetVer != null) {
                    try {
                        versionService.revertToVersion(fileRecord, targetVer, currentUser);
                        showStatus("Reverted '" + fileRecord.getFilename() + "' to revision v"
                                + targetVer.getVersionNumber(), false);
                        loadMyFiles();
                        dialog.close();
                    } catch (Exception ex) {
                        showStatus("Revert failed: " + ex.getMessage(), true);
                    }
                }
            });

            Button btnNewVer = new Button("⬆️ Upload New Revision");
            btnNewVer.getStyleClass().add("btn-primary");
            btnNewVer.setOnAction(e -> {
                FileChooser chooser = new FileChooser();
                chooser.setTitle("Select Replacement File");
                File replacement = chooser.showOpenDialog(App.getPrimaryStage());
                if (replacement != null) {
                    TextInputDialog noteDialog = new TextInputDialog("Updated document contents");
                    noteDialog.setTitle("Revision Note");
                    noteDialog.setHeaderText("Describe changes made in this revision");
                    noteDialog.setContentText("Change Summary:");
                    noteDialog.showAndWait().ifPresent(note -> {
                        try {
                            versionService.uploadNewVersion(fileRecord, replacement, note, currentUser);
                            showStatus("Uploaded revision for '" + fileRecord.getFilename() + "' successfully!", false);
                            loadMyFiles();
                            dialog.close();
                        } catch (Exception ex) {
                            showStatus("Version upload failed: " + ex.getMessage(), true);
                        }
                    });
                }
            });

            actionsBar.getChildren().addAll(btnRevert, btnNewVer);
            contentBox.getChildren().addAll(vTable, actionsBar);
            dialog.getDialogPane().setContent(contentBox);
            dialog.showAndWait();

        } catch (SQLException e) {
            showStatus("Failed to load version history: " + e.getMessage(), true);
        }
    }

    @FXML
    private void handleNavHealth(ActionEvent event) {
        if (!currentUser.isAdmin())
            return;
        setActiveNav(navHealth);
        currentView = "HEALTH";
        viewTitleLabel.setText("System Health & Diagnostics");
        currentPathLabel.setText("Telemetry / Performance Metrics");
        showOnlyView(healthView);
        enableFileActions(false);
        loadHealthData();
    }

    @FXML
    private void handleRefreshHealth(ActionEvent event) {
        loadHealthData();
    }

    private void loadHealthData() {
        SystemHealthService.SystemHealthReport report = healthService.generateReport();
        healthJvmMemoryLabel.setText("Heap Memory: " + report.jvmMemoryFormatted);
        healthJavaVersionLabel.setText("Java Runtime: " + report.javaVersion);
        healthOsLabel.setText("Operating System: " + report.osName);

        healthDiskLabel.setText("Disk Capacity: " + report.diskSpaceFormatted);
        healthActiveDbLabel
                .setText("Active Database: " + report.activeDatabase + " (MySQL " + report.databaseVersion + ")");
        healthDbLatencyLabel.setText("Ping Latency: " + report.dbPingLatencyMs + " ms");

        healthCountsLabel.setText(String.format("Users: %d | Files: %d | Folders: %d | Backups: %d | Audit Logs: %d",
                report.totalUsers, report.totalFiles, report.totalFolders, report.totalBackups,
                report.totalActivityLogs));

        StringBuilder catSb = new StringBuilder();
        report.categoryDistribution
                .forEach((cat, count) -> catSb.append(cat).append(": ").append(count).append("  •  "));
        if (catSb.length() > 5)
            catSb.setLength(catSb.length() - 5);
        healthCategoryLabel.setText("Category Distribution: " + (catSb.isEmpty() ? "None" : catSb.toString()));
    }

    private void updateItemCount() {
        int filteredCount = filteredItemList != null ? filteredItemList.size() : masterItemList.size();
        int totalCount = masterItemList.size();
        if (filteredCount < totalCount) {
            itemCountLabel.setText("Showing " + filteredCount + " of " + totalCount + " items (filtered)");
        } else {
            itemCountLabel.setText("Showing " + totalCount + " items in current view");
        }
    }

    private void showStatus(String message, boolean isError) {
        if (statusBannerBox != null) {
            statusBanner.setText(message);
            if (isError) {
                statusBannerBox.setStyle(
                        "-fx-background-color: #fef2f2; -fx-border-color: #fecaca; -fx-border-radius: 8px;" +
                                "-fx-background-radius: 8px; -fx-border-width: 1px; -fx-padding: 10px 16px;");
                statusBanner.setStyle("-fx-text-fill: #991b1b; -fx-font-weight: 500; -fx-font-size: 13px;");
                if (statusBannerIcon != null) {
                    statusBannerIcon.setText("✕");
                    statusBannerIcon.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 14px; -fx-font-weight: bold;");
                }
            } else {
                statusBannerBox.setStyle(
                        "-fx-background-color: #ecfdf5; -fx-border-color: #a7f3d0; -fx-border-radius: 8px;" +
                                "-fx-background-radius: 8px; -fx-border-width: 1px; -fx-padding: 10px 16px;");
                statusBanner.setStyle("-fx-text-fill: #065f46; -fx-font-weight: 500; -fx-font-size: 13px;");
                if (statusBannerIcon != null) {
                    statusBannerIcon.setText("✔");
                    statusBannerIcon.setStyle("-fx-text-fill: #059669; -fx-font-size: 14px; -fx-font-weight: bold;");
                }
            }
            statusBannerBox.setVisible(true);
            statusBannerBox.setManaged(true);
        } else {
            statusBanner.setText(message);
            statusBanner.setVisible(true);
            statusBanner.setManaged(true);
        }
    }

    @FXML
    private void handleDismissStatus(ActionEvent event) {
        if (statusBannerBox != null) {
            statusBannerBox.setVisible(false);
            statusBannerBox.setManaged(false);
        }
        if (statusBanner != null) {
            statusBanner.setVisible(false);
            statusBanner.setManaged(false);
        }
    }

    // ===================================================================
    // Rename Handler
    // ===================================================================

    @FXML
    private void handleRenameSelected(ActionEvent event) {
        ItemEntry selected = filesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showStatus("Select a file or folder to rename.", true);
            return;
        }
        if (!selected.isFolder() && !hasEditPermission(selected.getFileRecord())) {
            showStatus("Edit permission not granted for this file.", true);
            return;
        }

        String currentName = selected.getRawName();
        TextInputDialog dialog = new TextInputDialog(currentName);
        dialog.setTitle("Rename Item");
        dialog.setHeaderText("Rename: " + currentName);
        dialog.setContentText("New Name:");

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(newName -> {
            if (newName.isBlank() || newName.equals(currentName))
                return;
            try {
                if (selected.isFolder()) {
                    Folder f = selected.getFolder();
                    String newPath = f.getPath().substring(0, f.getPath().lastIndexOf('/') + 1) + newName;
                    folderDao.renameFolder(f.getId(), newName, newPath);
                    activityLogDao.log(new ActivityLog(
                            currentUser.getId(), "RENAME", "FOLDER", f.getId(), newName,
                            "Renamed folder from '" + currentName + "'"));
                } else {
                    storageService.renameFile(selected.getFileRecord(), newName, currentUser);
                    recentFileDao.recordAccess(currentUser.getId(), selected.getFileRecord().getId(), "MODIFIED");
                }
                showStatus("Renamed '" + currentName + "' → '" + newName + "' successfully.", false);
                loadCurrentView();
            } catch (Exception e) {
                showStatus("Rename failed: " + e.getMessage(), true);
            }
        });
    }

    // ===================================================================
    // AES-256 Encrypt / Decrypt Handlers
    // ===================================================================

    @FXML
    private void handleEncryptSelected(ActionEvent event) {
        ItemEntry selected = filesTable.getSelectionModel().getSelectedItem();
        if (selected == null || selected.isFolder()) {
            showStatus("Select a file to encrypt.", true);
            return;
        }

        FileRecord fileRecord = selected.getFileRecord();
        File diskFile = new File(fileRecord.getStoragePath());
        if (!diskFile.exists()) {
            showStatus("File not found on storage: " + fileRecord.getStoragePath(), true);
            return;
        }

        Dialog<String> passDialog = new Dialog<>();
        passDialog.setTitle("AES-256-GCM Encryption");
        passDialog.setHeaderText("Encrypt '" + fileRecord.getFilename() + "' with a passphrase");
        ButtonType encBtn = new ButtonType("🔐 Encrypt", ButtonBar.ButtonData.OK_DONE);
        passDialog.getDialogPane().getButtonTypes().addAll(encBtn, ButtonType.CANCEL);

        VBox content = new VBox(8);
        content.setPadding(new Insets(15));
        PasswordField pf = new PasswordField();
        pf.setPromptText("Enter encryption passphrase");
        PasswordField pfConfirm = new PasswordField();
        pfConfirm.setPromptText("Confirm passphrase");
        content.getChildren().addAll(new Label("Passphrase:"), pf, new Label("Confirm:"), pfConfirm,
                new Label("⚠️ Keep the passphrase safe — you need it to decrypt.") {
                    {
                        getStyleClass().add("dim-label");
                    }
                });
        passDialog.getDialogPane().setContent(content);
        passDialog.setResultConverter(btn -> btn == encBtn ? pf.getText() : null);

        passDialog.showAndWait().ifPresent(pass -> {
            if (pass == null || pass.isBlank()) {
                showStatus("Passphrase cannot be empty.", true);
                return;
            }
            if (!pass.equals(pfConfirm.getText())) {
                showStatus("Passphrases do not match.", true);
                return;
            }
            try {
                File encFile = new File(fileRecord.getStoragePath() + ".aes");
                com.filemanagement.util.FileCryptoUtil.encryptFile(diskFile, encFile, pass);
                recentFileDao.recordAccess(currentUser.getId(), fileRecord.getId(), "MODIFIED");
                showStatus("✅ Encrypted '" + fileRecord.getFilename() + "' → '" + encFile.getName() + "' (AES-256-GCM)",
                        false);
                activityLogDao.log(new ActivityLog(
                        currentUser.getId(), "ENCRYPT", "FILE", fileRecord.getId(),
                        fileRecord.getFilename(), "File encrypted with AES-256-GCM"));
            } catch (Exception e) {
                showStatus("Encryption failed: " + e.getMessage(), true);
            }
        });
    }

    @FXML
    private void handleDecryptSelected(ActionEvent event) {
        // Let user pick the .aes file from disk
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select AES-Encrypted File to Decrypt");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Encrypted Files (*.aes)", "*.aes"));
        File encFile = chooser.showOpenDialog(App.getPrimaryStage());
        if (encFile == null)
            return;

        Dialog<String> passDialog = new Dialog<>();
        passDialog.setTitle("AES-256-GCM Decryption");
        passDialog.setHeaderText("Decrypt '" + encFile.getName() + "'");
        ButtonType decBtn = new ButtonType("🔓 Decrypt", ButtonBar.ButtonData.OK_DONE);
        passDialog.getDialogPane().getButtonTypes().addAll(decBtn, ButtonType.CANCEL);

        VBox content = new VBox(8);
        content.setPadding(new Insets(15));
        PasswordField pf = new PasswordField();
        pf.setPromptText("Enter decryption passphrase");
        content.getChildren().addAll(new Label("Passphrase:"), pf);
        passDialog.getDialogPane().setContent(content);
        passDialog.setResultConverter(btn -> btn == decBtn ? pf.getText() : null);

        passDialog.showAndWait().ifPresent(pass -> {
            if (pass == null || pass.isBlank()) {
                showStatus("Passphrase cannot be empty.", true);
                return;
            }
            // Output file removes .aes suffix
            String outName = encFile.getName().endsWith(".aes")
                    ? encFile.getName().substring(0, encFile.getName().length() - 4)
                    : encFile.getName() + ".decrypted";
            File outFile = new File(encFile.getParent(), outName);
            try {
                com.filemanagement.util.FileCryptoUtil.decryptFile(encFile, outFile, pass);
                showStatus("✅ Decrypted → '" + outFile.getName() + "' (" + outFile.getParent() + ")", false);
                activityLogDao.log(new ActivityLog(
                        currentUser.getId(), "DECRYPT", "FILE", 0,
                        encFile.getName(), "File decrypted with AES-256-GCM"));
            } catch (Exception e) {
                showStatus("Decryption failed — wrong passphrase or corrupted file: " + e.getMessage(), true);
            }
        });
    }

    // ===================================================================
    // Recent View Actions
    // ===================================================================

    @FXML
    private void handleDownloadRecentSelected(ActionEvent event) {
        if (recentTable == null)
            return;
        RecentFile selected = recentTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showStatus("Please select a file to download.", true);
            return;
        }
        FileRecord fileRecord = selected.toFileRecord();

        if (!hasDownloadPermission(fileRecord)) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Download Restricted");
            alert.setHeaderText("Download Access Restricted by Security Policy");
            alert.setContentText(
                    "Files must remain securely on the project server.\nOnly an Administrator is allowed to download files or explicitly authorize downloads for users.");
            alert.showAndWait();
            showStatus("Download restricted: Administrator permission required to download files from server.", true);
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save File As");
        fileChooser.setInitialFileName(fileRecord.getFilename());
        File dest = fileChooser.showSaveDialog(App.getPrimaryStage());
        if (dest != null) {
            try {
                storageService.downloadFile(fileRecord, dest, currentUser);
                recentFileDao.recordAccess(currentUser.getId(), fileRecord.getId(), "DOWNLOADED");
                showStatus("Downloaded " + fileRecord.getFilename() + " to " + dest.getName(), false);
            } catch (Exception e) {
                showStatus("Download failed: " + e.getMessage(), true);
            }
        }
    }

    @FXML
    private void handlePreviewRecentSelected(ActionEvent event) {
        if (recentTable == null)
            return;
        RecentFile selected = recentTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showStatus("Please select a file to preview.", true);
            return;
        }
        previewFileRecord(selected.toFileRecord());
    }

    @FXML
    private void handleClearRecentHistory(ActionEvent event) {
        try {
            recentFileDao.clearByUser(currentUser.getId());
            loadRecentFiles();
            showStatus("Recent access history cleared.", false);
        } catch (SQLException e) {
            showStatus("Failed to clear history: " + e.getMessage(), true);
        }
    }

    // ===================================================================
    // Admin: Reset User Password
    // ===================================================================

    @FXML
    private void handleResetPassword(ActionEvent event) {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showStatus("Select a user to reset their password.", true);
            return;
        }

        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Reset Password");
        dialog.setHeaderText("Reset password for: " + selected.getFullName() + " (" + selected.getUsername() + ")");
        ButtonType resetBtn = new ButtonType("🔑 Reset Password", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(resetBtn, ButtonType.CANCEL);

        VBox content = new VBox(8);
        content.setPadding(new Insets(15));
        PasswordField newPass = new PasswordField();
        newPass.setPromptText("Enter new password");
        PasswordField confirmPass = new PasswordField();
        confirmPass.setPromptText("Confirm new password");
        content.getChildren().addAll(
                new Label("New Password:"), newPass,
                new Label("Confirm Password:"), confirmPass);
        dialog.getDialogPane().setContent(content);
        dialog.setResultConverter(btn -> btn == resetBtn ? newPass.getText() : null);

        dialog.showAndWait().ifPresent(pass -> {
            if (pass == null || pass.isBlank()) {
                showStatus("Password cannot be empty.", true);
                return;
            }
            if (!pass.equals(confirmPass.getText())) {
                showStatus("Passwords do not match!", true);
                return;
            }
            try {
                selected.setPasswordHash(com.filemanagement.util.PasswordUtil.hashPassword(pass));
                userDao.updateUser(selected);
                activityLogDao.log(new ActivityLog(
                        currentUser.getId(), "RESET_PASSWORD", "USER", selected.getId(),
                        selected.getUsername(), "Admin reset password for user"));
                showStatus("Password reset for '" + selected.getUsername() + "' successfully.", false);
            } catch (Exception e) {
                showStatus("Password reset failed: " + e.getMessage(), true);
            }
        });
    }

    // ===================================================================
    // About Dialog
    // ===================================================================

    @FXML
    private void handleAbout(ActionEvent event) {
        Alert about = new Alert(Alert.AlertType.INFORMATION);
        about.setTitle("About SecureFMS");
        about.setHeaderText("🔒 Secure Multi-User File Management System v1.0");
        about.setContentText(
                "Enterprise desktop file management with role-based access control.\n\n" +
                        "Stack:\n" +
                        "  • JavaFX 21  — Rich desktop UI\n" +
                        "  • MySQL 8.0  — Relational database\n" +
                        "  • BCrypt      — Password hashing\n" +
                        "  • AES-256-GCM — File encryption\n" +
                        "  • SHA-256     — File integrity checksums\n\n" +
                        "Features:\n" +
                        "  • Multi-user auth (Admin / Manager / User)\n" +
                        "  • File upload, download, versioning, sharing\n" +
                        "  • AES-256 file encryption & decryption\n" +
                        "  • Recycle Bin & permanent delete\n" +
                        "  • ZIP archive export\n" +
                        "  • Full audit activity log\n" +
                        "  • System health diagnostics & DB backup\n\n" +
                        "Logged in as: " + currentUser.getFullName() + " (" + currentUser.getRoleName() + ")");
        about.showAndWait();
    }

    // ===================================================================
    // WebRTC Live Communication & Peer Chat Dialog
    // ===================================================================

    @FXML
    private void handleOpenLiveChat(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/live_chat.fxml"));
            Parent root = loader.load();
            LiveChatController controller = loader.getController();
            controller.setOnRecordingSavedCallback(() -> {
                loadMyFiles();
                showStatus("🎬 New video recording added to your Videos repository!", false);
            });

            Stage stage = new Stage();
            stage.setTitle("Live P2P Video Studio & Meeting Recording — " + currentUser.getFullName());
            App.setApplicationIcon(stage);
            stage.setScene(new Scene(root, 1020, 680));
            stage.setOnHidden(e -> controller.shutdown());
            stage.show();
        } catch (Exception e) {
            showStatus("Failed to open Live Chat: " + e.getMessage(), true);
        }
    }
}
