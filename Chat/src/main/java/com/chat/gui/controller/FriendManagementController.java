package com.chat.gui.controller;

import com.chat.core.ClientCore;
import com.chat.core.entity.Message;
import com.chat.core.entity.UserProfile;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.util.*;
import java.util.function.Consumer;

/**
 * 好友管理控制器
 */
public class FriendManagementController {

    @FXML private TextField searchField;
    @FXML private ListView<String> onlineUsersList;
    @FXML private ListView<FriendItem> friendsList;
    @FXML private Label statusLabel;
    @FXML private Label friendCountLabel;

    private ClientCore clientCore;
    private Stage stage;
    private String currentUsername;

    // 好友列表数据
    private ObservableList<FriendItem> friendsData = FXCollections.observableArrayList();
    private Map<String, UserProfile.FriendInfo> friendInfoMap = new HashMap<>();

    // 回调函数
    private Consumer<String> onStartChatCallback;

    /**
     * 好友项数据类
     */
    public static class FriendItem {
        private String username;
        private String displayName;
        private String remark;
        private boolean isOnline;

        public FriendItem(String username, String remark, boolean isOnline) {
            this.username = username;
            this.remark = remark;
            this.displayName = (remark != null && !remark.isEmpty()) ? remark : username;
            this.isOnline = isOnline;
        }

        public String getUsername() { return username; }
        public String getDisplayName() { return displayName; }
        public String getRemark() { return remark; }
        public boolean isOnline() { return isOnline; }

        @Override
        public String toString() {
            String status = isOnline ? "🟢" : "⚪";
            String remarkText = (remark != null && !remark.isEmpty()) ?
                    String.format("%s (%s)", displayName, username) : username;
            return String.format("%s %s", status, remarkText);
        }
    }

    /**
     * 设置ClientCore（必须方法）
     */
    public void setClientCore(ClientCore core) {
        this.clientCore = core;
        if (core != null && core.getUser() != null) {
            this.currentUsername = core.getUser().getUsername();
        }
    }

    public void setStage(Stage stage) {
        this.stage = stage;
    }

    public void setOnStartChatCallback(Consumer<String> callback) {
        this.onStartChatCallback = callback;
    }

    @FXML
    private void initialize() {
        friendsList.setItems(friendsData);

        // 自定义好友列表显示
        friendsList.setCellFactory(lv -> new ListCell<FriendItem>() {
            @Override
            protected void updateItem(FriendItem item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    setText(item.toString());
                    setStyle(item.isOnline() ? "-fx-font-weight: bold;" : "");
                }
            }
        });

        // 双击在线用户添加好友
        onlineUsersList.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                String selectedUser = onlineUsersList.getSelectionModel().getSelectedItem();
                if (selectedUser != null && currentUsername != null && !selectedUser.equals(currentUsername)) {
                    sendFriendRequest(selectedUser);
                }
            }
        });

        // 双击好友发起私聊
        friendsList.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                handleStartChat();
            }
        });
    }

    /**
     * 加载数据
     */
    public void loadData() {
        if (clientCore == null) {
            showStatus("客户端未初始化", true);
            return;
        }
        requestOnlineUsers();
        requestFriendList();
    }

    /**
     * 请求在线用户列表
     */
    private void requestOnlineUsers() {
        if (clientCore != null && clientCore.isConnected()) {
            // 发送在线用户请求
            clientCore.sendMessage(Message.MessageType.ONLINE_USERS_REQUEST);
        }
    }

    /**
     * 更新在线用户列表
     */
    public void updateOnlineUsers(String userListStr) {
        Platform.runLater(() -> {
            if (userListStr == null || userListStr.isEmpty()) {
                onlineUsersList.setItems(FXCollections.observableArrayList());
                return;
            }

            String[] users = userListStr.split(",");
            ObservableList<String> userList = FXCollections.observableArrayList();

            for (String user : users) {
                if (currentUsername != null && !user.equals(currentUsername)) {
                    // 标记是否已是好友
                    boolean isFriend = friendInfoMap.containsKey(user);
                    userList.add(isFriend ? user + " ✓" : user);
                }
            }

            onlineUsersList.setItems(userList);
        });
    }

    /**
     * 请求好友列表
     */
    private void requestFriendList() {
        if (clientCore != null && clientCore.isConnected()) {
            clientCore.sendMessage(Message.MessageType.FRIEND_LIST_REQUEST);
        }
    }

    /**
     * 更新好友列表
     */
    public void updateFriendList(String friendListStr) {
        Platform.runLater(() -> {
            friendsData.clear();
            friendInfoMap.clear();

            if (friendListStr == null || friendListStr.isEmpty()) {
                updateFriendCount();
                return;
            }

            String[] friends = friendListStr.split(";;;");
            Set<String> onlineUsers = getOnlineUsersSet();

            for (String friendStr : friends) {
                String[] parts = friendStr.split(":::");
                if (parts.length >= 3) {
                    String username = parts[0];
                    String remark = parts[1];
                    String group = parts[2];

                    boolean isOnline = onlineUsers.contains(username);

                    UserProfile.FriendInfo info = new UserProfile.FriendInfo(username);
                    info.setRemark(remark);
                    info.setGroup(group);
                    friendInfoMap.put(username, info);

                    friendsData.add(new FriendItem(username, remark, isOnline));
                }
            }

            // 排序：在线的排前面
            friendsData.sort((a, b) -> {
                if (a.isOnline() != b.isOnline()) {
                    return a.isOnline() ? -1 : 1;
                }
                return a.getDisplayName().compareTo(b.getDisplayName());
            });

            updateFriendCount();
        });
    }

    /**
     * 获取在线用户集合
     */
    private Set<String> getOnlineUsersSet() {
        Set<String> online = new HashSet<>();
        ObservableList<String> items = onlineUsersList.getItems();
        if (items != null) {
            for (String item : items) {
                String username = item.replace(" ✓", "").trim();
                online.add(username);
            }
        }
        return online;
    }

    /**
     * 更新好友数量显示
     */
    private void updateFriendCount() {
        friendCountLabel.setText("好友数量：" + friendsData.size());
    }

    /**
     * 添加好友
     */
    @FXML
    private void handleAddFriend() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("添加好友");
        dialog.setHeaderText("请输入要添加的用户名");
        dialog.setContentText("用户名：");

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(username -> {
            if (!username.trim().isEmpty()) {
                sendFriendRequest(username.trim());
            }
        });
    }

    /**
     * 发送好友请求
     */
    private void sendFriendRequest(String targetUsername) {
        if (currentUsername == null) {
            showStatus("用户未登录", true);
            return;
        }

        if (targetUsername.equals(currentUsername)) {
            showStatus("不能添加自己为好友", true);
            return;
        }

        if (friendInfoMap.containsKey(targetUsername)) {
            showStatus("该用户已经是您的好友", true);
            return;
        }

        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("好友请求");
        dialog.setHeaderText("向 " + targetUsername + " 发送好友请求");
        dialog.setContentText("验证消息：");

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(message -> {
            if (clientCore != null && clientCore.isConnected()) {
                clientCore.sendPrivateMessage(message, Message.MessageType.FRIEND_REQUEST, targetUsername);
                showStatus("好友请求已发送", false);
            }
        });
    }

    /**
     * 处理收到的好友请求
     */
    public void handleIncomingFriendRequest(String requesterUsername, String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("好友请求");
            alert.setHeaderText(requesterUsername + " 请求添加您为好友");
            alert.setContentText("验证消息：" + (message.isEmpty() ? "无" : message));

            ButtonType acceptButton = new ButtonType("接受");
            ButtonType rejectButton = new ButtonType("拒绝");
            alert.getButtonTypes().setAll(acceptButton, rejectButton);

            Optional<ButtonType> result = alert.showAndWait();
            if (result.isPresent()) {
                if (result.get() == acceptButton) {
                    acceptFriendRequest(requesterUsername);
                } else {
                    rejectFriendRequest(requesterUsername);
                }
            }
        });
    }

    /**
     * 接受好友请求
     */
    private void acceptFriendRequest(String requesterUsername) {
        if (clientCore != null && clientCore.isConnected()) {
            clientCore.sendPrivateMessage("", Message.MessageType.FRIEND_ACCEPT, requesterUsername);
            showStatus("已接受 " + requesterUsername + " 的好友请求", false);
            // 刷新好友列表
            new Thread(() -> {
                try {
                    Thread.sleep(500);
                    Platform.runLater(this::requestFriendList);
                } catch (InterruptedException ignored) {}
            }).start();
        }
    }

    /**
     * 拒绝好友请求
     */
    private void rejectFriendRequest(String requesterUsername) {
        if (clientCore != null && clientCore.isConnected()) {
            clientCore.sendPrivateMessage("", Message.MessageType.FRIEND_REJECT, requesterUsername);
            showStatus("已拒绝 " + requesterUsername + " 的好友请求", false);
        }
    }

    /**
     * 查看好友信息
     */
    @FXML
    private void handleViewProfile() {
        FriendItem selected = friendsList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showStatus("请先选择一个好友", true);
            return;
        }

        UserProfile.FriendInfo info = friendInfoMap.get(selected.getUsername());
        if (info == null) return;

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("好友信息");
        alert.setHeaderText(selected.getDisplayName());

        String content = String.format(
                "用户名：%s\n备　注：%s\n分　组：%s\n状　态：%s",
                info.getUsername(),
                info.getRemark().isEmpty() ? "无" : info.getRemark(),
                info.getGroup(),
                selected.isOnline() ? "在线" : "离线"
        );

        alert.setContentText(content);
        alert.showAndWait();
    }

    /**
     * 设置好友备注
     */
    @FXML
    private void handleSetRemark() {
        FriendItem selected = friendsList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showStatus("请先选择一个好友", true);
            return;
        }

        TextInputDialog dialog = new TextInputDialog(selected.getRemark());
        dialog.setTitle("设置备注");
        dialog.setHeaderText("为 " + selected.getUsername() + " 设置备注");
        dialog.setContentText("备注名：");

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(remark -> {
            String content = selected.getUsername() + ":::" + remark;

            if (clientCore != null && clientCore.isConnected()) {
                clientCore.sendMessage(content, Message.MessageType.FRIEND_REMARK_UPDATE, "server");
                showStatus("备注已更新", false);

                // 刷新列表
                new Thread(() -> {
                    try {
                        Thread.sleep(300);
                        Platform.runLater(this::requestFriendList);
                    } catch (InterruptedException ignored) {}
                }).start();
            }
        });
    }

    /**
     * 发起私聊
     */
    @FXML
    private void handleStartChat() {
        FriendItem selected = friendsList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showStatus("请先选择一个好友", true);
            return;
        }

        if (onStartChatCallback != null) {
            onStartChatCallback.accept(selected.getUsername());
            if (stage != null) {
                stage.close();
            }
        }
    }

    /**
     * 删除好友
     */
    @FXML
    private void handleDeleteFriend() {
        FriendItem selected = friendsList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showStatus("请先选择一个好友", true);
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("删除好友");
        alert.setHeaderText("确认删除好友？");
        alert.setContentText("您确定要删除好友 " + selected.getDisplayName() + " 吗？");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            if (clientCore != null && clientCore.isConnected()) {
                clientCore.sendMessage(selected.getUsername(), Message.MessageType.FRIEND_DELETE, "server");
                showStatus("已删除好友 " + selected.getDisplayName(), false);

                // 刷新列表
                friendsData.remove(selected);
                friendInfoMap.remove(selected.getUsername());
                updateFriendCount();
            }
        }
    }

    /**
     * 刷新列表
     */
    @FXML
    private void handleRefresh() {
        showStatus("正在刷新...", false);
        requestOnlineUsers();
        requestFriendList();

        new Thread(() -> {
            try {
                Thread.sleep(1000);
                Platform.runLater(() -> showStatus("刷新完成", false));
            } catch (InterruptedException ignored) {}
        }).start();
    }

    /**
     * 搜索好友
     */
    @FXML
    private void handleSearch() {
        String keyword = searchField.getText().trim().toLowerCase();
        if (keyword.isEmpty()) {
            friendsList.setItems(friendsData);
            return;
        }

        ObservableList<FriendItem> filtered = FXCollections.observableArrayList();
        for (FriendItem item : friendsData) {
            if (item.getUsername().toLowerCase().contains(keyword) ||
                    item.getDisplayName().toLowerCase().contains(keyword)) {
                filtered.add(item);
            }
        }

        friendsList.setItems(filtered);
        showStatus("找到 " + filtered.size() + " 个结果", false);
    }

    /**
     * 显示状态信息
     */
    private void showStatus(String message, boolean isError) {
        Platform.runLater(() -> {
            statusLabel.setText(message);
            statusLabel.setStyle(isError ? "-fx-text-fill: #fa5151;" : "-fx-text-fill: #07c160;");
        });
    }
}