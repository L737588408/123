package com.chat.gui;

import com.chat.core.ClientCore;
import com.chat.core.ClientCore.OnMessageListener;
import com.chat.core.entity.Message;
import com.chat.core.entity.UserProfile;
import com.chat.gui.controller.*;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * 客户端主框架类，负责初始化、界面切换和处理 ClientCore 的网络回调
 */
public class WeChatClientFrame extends Application implements OnMessageListener {

    // 服务器配置
    private static final String SERVER_IP = "127.0.0.1";
    private static final int PORT = 8888;

    private Stage primaryStage;
    private ClientCore clientCore;
    private LoginController loginController;
    private ModernChatController modernChatController;
    private FriendManagementController friendManagementController;

    // 管理私聊窗口的Map
    private Map<String, Stage> privateChatWindows = new HashMap<>();
    private Map<String, PrivateChatController> privateChatControllers = new HashMap<>();

    @Override
    public void start(Stage primaryStage) throws Exception {
        this.primaryStage = primaryStage;
        this.primaryStage.setTitle("局域网聊天室");

        // 初始化 ClientCore 并设置监听器
        this.clientCore = new ClientCore(SERVER_IP, PORT);
        this.clientCore.setOnMessageListener(this);

        showLoginView();
        this.primaryStage.show();
    }

    /**
     * 显示登录界面
     */
    public void showLoginView() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/LoginView.fxml"));
            VBox loginRoot = loader.load();
            Scene scene = new Scene(loginRoot);
            primaryStage.setScene(scene);

            this.loginController = loader.getController();
            loginController.setClientCore(clientCore);
            loginController.setOnLoginCallback(loginData -> {
                clientCore.login(loginData.username, loginData.password);
            });

            primaryStage.sizeToScene();

        } catch (IOException e) {
            System.err.println("无法加载 LoginView.fxml 文件");
            e.printStackTrace();
        }
    }

    /**
     * 显示主聊天界面
     */
    public void showMainChatView(String username) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/ModernChatView.fxml"));
            Parent mainRoot = loader.load();

            this.modernChatController = loader.getController();
            modernChatController.setClientCore(clientCore);

            // 设置私聊窗口打开回调
            modernChatController.setPrivateChatOpener(targetUser -> {
                openPrivateChatWindow(targetUser);
            });

            // 设置私聊消息处理回调
            modernChatController.setPrivateMessageHandler(message -> {
                handlePrivateMessage(message);
            });

            // 【新增】添加菜单栏
            addMenuBar(mainRoot);

            Scene scene = new Scene(mainRoot);
            primaryStage.setScene(scene);
            primaryStage.setTitle("局域网聊天室 - " + username);
            primaryStage.sizeToScene();

        } catch (IOException e) {
            System.err.println("无法加载 ModernChatView.fxml 文件");
            e.printStackTrace();
        }
    }

    /**
     * 【新增】添加菜单栏
     */
    private void addMenuBar(Parent mainRoot) {
        if (mainRoot instanceof VBox) {
            VBox vbox = (VBox) mainRoot;

            MenuBar menuBar = new MenuBar();

            // 个人中心菜单
            Menu personalMenu = new Menu("个人中心");
            MenuItem editProfileItem = new MenuItem("编辑资料");
            editProfileItem.setOnAction(e -> openProfileEditWindow());
            personalMenu.getItems().add(editProfileItem);

            // 好友菜单
            Menu friendMenu = new Menu("好友");
            MenuItem manageFriendsItem = new MenuItem("好友管理");
            manageFriendsItem.setOnAction(e -> openFriendManagementWindow());
            MenuItem addFriendItem = new MenuItem("快速添加好友");
            addFriendItem.setOnAction(e -> showQuickAddFriendDialog());
            friendMenu.getItems().addAll(manageFriendsItem, addFriendItem);

            menuBar.getMenus().addAll(personalMenu, friendMenu);

            // 将菜单栏插入到VBox的最顶部
            if (vbox.getChildren().size() > 0) {
                vbox.getChildren().add(0, menuBar);
            } else {
                vbox.getChildren().add(menuBar);
            }
        }
    }

    /**
     * 【新增】打开用户信息编辑窗口
     */
    private void openProfileEditWindow() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/ProfileEditView.fxml"));
            Parent root = loader.load();

            ProfileEditController controller = loader.getController();
            controller.setClientCore(clientCore);

            // 创建默认的用户信息
            UserProfile profile = new UserProfile(clientCore.getUser().getUsername());
            controller.setProfile(profile);

            Stage stage = new Stage();
            stage.setTitle("编辑个人资料");
            stage.setScene(new Scene(root));
            controller.setStage(stage);
            stage.show();

        } catch (IOException e) {
            showError("无法打开个人资料编辑窗口: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 【新增】打开好友管理窗口
     */
    private void openFriendManagementWindow() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/FriendManagementView.fxml"));
            Parent root = loader.load();

            this.friendManagementController = loader.getController();
            friendManagementController.setClientCore(clientCore);

            Stage stage = new Stage();
            friendManagementController.setStage(stage);

            // 设置私聊回调
            friendManagementController.setOnStartChatCallback(username -> {
                openPrivateChatWindow(username);
            });

            stage.setTitle("好友管理");
            stage.setScene(new Scene(root));
            stage.show();

            // 加载数据
            friendManagementController.loadData();

        } catch (IOException e) {
            showError("无法打开好友管理窗口: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 【新增】快速添加好友对话框
     */
    private void showQuickAddFriendDialog() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("添加好友");
        dialog.setHeaderText("请输入要添加的用户名");
        dialog.setContentText("用户名：");

        dialog.showAndWait().ifPresent(username -> {
            if (!username.trim().isEmpty()) {
                // 发送好友请求
                clientCore.sendPrivateMessage("请求添加您为好友", Message.MessageType.FRIEND_REQUEST, username.trim());
                showInfo("好友请求已发送给 " + username);
            }
        });
    }

    /**
     * 打开私聊窗口
     */
    private void openPrivateChatWindow(String targetUser) {
        if (privateChatWindows.containsKey(targetUser)) {
            Stage existingStage = privateChatWindows.get(targetUser);
            existingStage.toFront();
            existingStage.requestFocus();
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/PrivateChatView.fxml"));
            Parent root = loader.load();

            PrivateChatController controller = loader.getController();
            controller.setClientCore(clientCore);
            controller.setChatWithUsername(targetUser);

            Stage stage = new Stage();
            stage.setScene(new Scene(root));
            controller.setStage(stage);
            stage.setTitle("与 " + targetUser + " 私聊");

            stage.setOnCloseRequest(e -> {
                privateChatWindows.remove(targetUser);
                privateChatControllers.remove(targetUser);
            });

            privateChatWindows.put(targetUser, stage);
            privateChatControllers.put(targetUser, controller);
            stage.show();

        } catch (IOException e) {
            showError("无法打开私聊窗口: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 处理接收到的私聊消息
     */
    private void handlePrivateMessage(Message message) {
        String sender = message.getSender();

        Platform.runLater(() -> {
            if (privateChatControllers.containsKey(sender)) {
                PrivateChatController controller = privateChatControllers.get(sender);
                controller.onMessageReceived(message);
            } else {
                openPrivateChatWindow(sender);
                Platform.runLater(() -> {
                    if (privateChatControllers.containsKey(sender)) {
                        PrivateChatController controller = privateChatControllers.get(sender);
                        controller.onMessageReceived(message);
                    }
                });
            }
        });
    }

    // =========================================================
    // 【实现 ClientCore.OnMessageListener 接口，处理网络消息】
    // =========================================================

    @Override
    public void onMessageReceived(Message message) {
        Platform.runLater(() -> {
            switch (message.getMessageType()) {
                case FRIEND_REQUEST:
                    // 好友请求
                    if (friendManagementController != null) {
                        friendManagementController.handleIncomingFriendRequest(
                                message.getSender(),
                                message.getContent()
                        );
                    } else {
                        // 如果好友管理窗口未打开，显示系统通知
                        showFriendRequestAlert(message.getSender(), message.getContent());
                    }
                    break;

                case FRIEND_LIST_RESPONSE:
                    // 好友列表响应
                    if (friendManagementController != null) {
                        friendManagementController.updateFriendList(message.getContent());
                    }
                    break;

                case ONLINE_USERS_RESPONSE:
                    // 在线用户列表响应
                    if (friendManagementController != null) {
                        friendManagementController.updateOnlineUsers(message.getContent());
                    }
                    break;

                case SYSTEM_ANNOUNCEMENT:
                    // 系统通知（如好友请求结果）
                    if (message.getContent().contains("接受") ||
                            message.getContent().contains("拒绝") ||
                            message.getContent().contains("删除")) {
                        showInfo(message.getContent());
                    }
                    break;

                default:
                    // 其他消息类型由 ModernChatController 内部处理
                    break;
            }
        });
    }

    @Override
    public void onDisconnected() {
        Platform.runLater(() -> {
            if (loginController != null) {
                loginController.showLoginError("与服务器断开连接");
            }
            // 关闭所有私聊窗口
            for (Stage stage : privateChatWindows.values()) {
                stage.close();
            }
            privateChatWindows.clear();
            privateChatControllers.clear();

            showError("与服务器连接已断开");
        });
    }

    @Override
    public void onAuthenticated(boolean success, String reason) {
        Platform.runLater(() -> {
            if (loginController == null) return;

            if (clientCore.isConnected()) {
                // 登录认证结果
                if (success) {
                    loginController.showLoginSuccess();
                    showMainChatView(clientCore.getUser().getUsername());
                } else {
                    loginController.showLoginError(reason);
                }
            } else {
                // 注册认证结果
                loginController.showRegisterResult(success, reason);
            }
        });
    }

    /**
     * 【新增】显示好友请求提醒
     */
    private void showFriendRequestAlert(String requesterUsername, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("好友请求");
        alert.setHeaderText(requesterUsername + " 请求添加您为好友");
        alert.setContentText("验证消息：" + (message.isEmpty() ? "无" : message));

        ButtonType acceptButton = new ButtonType("接受");
        ButtonType rejectButton = new ButtonType("拒绝");
        ButtonType laterButton = new ButtonType("稍后处理", ButtonBar.ButtonData.CANCEL_CLOSE);
        alert.getButtonTypes().setAll(acceptButton, rejectButton, laterButton);

        alert.showAndWait().ifPresent(response -> {
            if (response == acceptButton) {
                clientCore.sendPrivateMessage("", Message.MessageType.FRIEND_ACCEPT, requesterUsername);
            } else if (response == rejectButton) {
                clientCore.sendPrivateMessage("", Message.MessageType.FRIEND_REJECT, requesterUsername);
            }
        });
    }

    /**
     * 显示错误提示
     */
    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("错误");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * 显示信息提示
     */
    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("提示");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}