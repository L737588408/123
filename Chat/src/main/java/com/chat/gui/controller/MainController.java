package com.chat.gui.controller;
import com.chat.core.ClientCore;
import com.chat.core.entity.Message;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
public class MainController {
    // --- FXML 组件 ---
    @FXML private ListView<String> onlineUsersList;
    @FXML private TabPane chatTabPane;
    @FXML private TextField mainInputField;
    @FXML private Button mainSendButton;
    @FXML private Tab mainChatTab;
    // --- 核心逻辑 ---
    private ClientCore clientCore;
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");
    private final Map<String, Tab> privateChatTabs = new HashMap<>();
    // 这个回调现在由WeChatClientMain设置，用于打开私聊窗口
    public Consumer<String> privateChatOpenerCallback;
    public void setClientCore(ClientCore core) {
        this.clientCore = core;
        mainChatTab.setText("群聊 (" + core.getUser().getUsername() + ")");
        // 【修复点】使用匿名内部类代替 Lambda 表达式，因为 OnMessageListener 不是函数式接口
        this.clientCore.setOnMessageListener(new ClientCore.OnMessageListener() {
            @Override
            public void onMessageReceived(Message message) {
                // 当收到消息时，调用我们自己的处理方法
                handleMessage(message);
            }
            @Override
            public void onDisconnected() {
                // 当连接断开时，执行UI更新
                Platform.runLater(() -> {
                    displaySystemMessage("与服务器连接已断开！");
                    // 可以在这里添加更多断开后的逻辑，比如禁用输入框
                    if (mainInputField != null) mainInputField.setDisable(true);
                    if (mainSendButton != null) mainSendButton.setDisable(true);
                });
            }
            @Override
            public void onAuthenticated(boolean success, String reason) {
                // 当认证结果返回时，执行UI更新
                Platform.runLater(() -> {
                    if (success) {
                        displaySystemMessage("认证成功，欢迎进入聊天室！");
                    } else {
                        displaySystemMessage("认证失败: " + reason);
                    }
                });
            }
        });
    }
    public void setPrivateChatOpenerCallback(Consumer<String> callback) {
        this.privateChatOpenerCallback = callback;
    }
    public void initialize() {
        // 主聊天发送按钮事件
        mainSendButton.setOnAction(e -> sendPublicMessage());
        mainInputField.setOnAction(e -> sendPublicMessage());
        // 双击用户列表打开私聊
        onlineUsersList.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                String selectedUser = onlineUsersList.getSelectionModel().getSelectedItem();
                if (selectedUser != null && !selectedUser.equals(clientCore.getUser().getUsername())) {
                    // 使用回调打开私聊窗口，而不是在本类中创建Tab
                    if (privateChatOpenerCallback != null) {
                        privateChatOpenerCallback.accept(selectedUser);
                    }
                }
            }
        });
    }
    // --- 核心消息处理方法 ---
    private void handleMessage(Message message) {
        Platform.runLater(() -> {
            // 【修复点】这里的 switch 语句需要使用非限定名称
            switch (message.getMessageType()) {
                case PUBLIC_TEXT:
                    displayPublicMessage(message);
                    break;
                case PRIVATE_TEXT:
                    // 私聊消息现在由 WeChatClientMain 分发到对应的 PrivateChatController
                    // 这里只做系统提示
                    displaySystemMessage(String.format("您收到来自 %s 的新私聊消息", message.getSender()));
                    break;
                case USER_LIST:
                    updateUserList(message.getContent());
                    break;
                case SYSTEM_ANNOUNCEMENT:
                    displaySystemMessage(message.getContent());
                    break;
                case AUTH_SUCCESS:
                case AUTH_FAIL:
                    // 认证消息已在 onAuthenticated 中处理
                    break;
                default:
                    // 忽略未知类型的消息
                    break;
            }
        });
    }
    private void sendPublicMessage() {
        String content = mainInputField.getText().trim();
        if (!content.isEmpty() && clientCore != null) {
            clientCore.sendPublicMessage(content, Message.MessageType.PUBLIC_TEXT);
            mainInputField.clear();
            // 在本地也显示发送的消息，以获得即时反馈
            Message selfMsg = new Message(clientCore.getUser().getUsername(), content, Message.MessageType.PUBLIC_TEXT);
            displayPublicMessage(selfMsg);
        }
    }
    // --- UI 更新方法 ---
    private void updateUserList(String userListJson) {
        if (userListJson == null || userListJson.isEmpty()) {
            return;
        }
        String[] users = userListJson.split(",");
        ObservableList<String> observableUsers = FXCollections.observableArrayList(users);
        // 确保客户端用户名格式一致
        String currentUser = clientCore.getUser().getUsername();
        observableUsers.removeIf(u -> u.equals(currentUser));
        onlineUsersList.setItems(observableUsers);
    }
    private void displayPublicMessage(Message message) {
        addMessageToTab(mainChatTab, message.getSender(), message.getContent(), message.getTimestamp());
    }
    private void displaySystemMessage(String content) {
        Label systemLabel = new Label("【系统通知】" + content);
        systemLabel.setStyle("-fx-text-fill: #888; -fx-font-style: italic; -fx-padding: 5;");
        // 添加到主聊天区
        ((VBox)mainChatTab.getContent()).getChildren().add(systemLabel);
    }
    private void addMessageToTab(Tab tab, String sender, String content, long timestamp) {
        VBox chatPane = (VBox) tab.getContent();
        HBox messageBox = new HBox(10);
        messageBox.setAlignment(Pos.CENTER_LEFT);
        messageBox.setPadding(new Insets(2, 5, 2, 5));
        Label timeLabel = new Label(timeFormat.format(new Date(timestamp)));
        timeLabel.setStyle("-fx-text-fill: #999; -fx-font-size: 0.8em;");
        Label senderLabel = new Label(sender + ":");
        senderLabel.setStyle("-fx-font-weight: bold;");
        TextFlow messageFlow = new TextFlow(new Text(content));
        messageFlow.setStyle("-fx-background-color: #f0f0f0; -fx-padding: 5 10; -fx-background-radius: 5;");
        // 如果是自己发的消息，右对齐并改变颜色
        if (sender.equals(clientCore.getUser().getUsername())) {
            messageBox.setAlignment(Pos.CENTER_RIGHT);
            messageFlow.setStyle("-fx-background-color: #95ec69; -fx-padding: 5 10; -fx-background-radius: 5;");
            messageBox.getChildren().addAll(timeLabel, messageFlow);
        } else {
            messageBox.getChildren().addAll(senderLabel, messageFlow, timeLabel);
        }
        chatPane.getChildren().add(messageBox);
    }
}