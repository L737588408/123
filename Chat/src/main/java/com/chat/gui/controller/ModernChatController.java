package com.chat.gui.controller;

import com.chat.core.ClientCore;
import com.chat.core.entity.Message;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.function.Consumer;

public class ModernChatController {
    private ClientCore clientCore;
    private Consumer<String> privateChatOpener;
    private Consumer<Message> privateMessageHandler;

    @FXML private VBox messageContainer;
    @FXML private ScrollPane scrollPane;
    @FXML private TextField inputField;
    @FXML private Button sendBtn;
    @FXML private Label titleLabel;
    @FXML private Label statusLabel;
    @FXML private ListView<String> onlineUsersList;

    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");

    public void setClientCore(ClientCore core) {
        this.clientCore = core;
        titleLabel.setText("聊天室 - " + core.getUser().getUsername());
        statusLabel.setText("在线");
        statusLabel.setStyle("-fx-text-fill: #07c160;");

        this.clientCore.setOnMessageListener(new ClientCore.OnMessageListener() {
            @Override
            public void onMessageReceived(Message message) {
                handleIncomingMessage(message);
            }

            @Override
            public void onDisconnected() {
                Platform.runLater(() -> {
                    statusLabel.setText("已断开");
                    statusLabel.setStyle("-fx-text-fill: #fa5151;");
                    addSystemMessage("连接已断开");
                });
            }

            @Override
            public void onAuthenticated(boolean success, String reason) {
                // 主界面不处理认证
            }
        });
    }

    public void setPrivateChatOpener(Consumer<String> opener) {
        this.privateChatOpener = opener;
    }

    public void setPrivateMessageHandler(Consumer<Message> handler) {
        this.privateMessageHandler = handler;
    }

    public void initialize() {
        scrollPane.vvalueProperty().bind(messageContainer.heightProperty());
        inputField.setOnAction(e -> onSendClick());
        messageContainer.setSpacing(15);

        onlineUsersList.setCellFactory(lv -> new ListCell<String>() {
            @Override
            protected void updateItem(String user, boolean empty) {
                super.updateItem(user, empty);
                if (empty) {
                    setText(null);
                } else {
                    setText(user);
                }
            }
        });

        onlineUsersList.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                String selectedUser = onlineUsersList.getSelectionModel().getSelectedItem();
                if (selectedUser != null && !selectedUser.equals(clientCore.getUser().getUsername())) {
                    if(privateChatOpener != null) {
                        privateChatOpener.accept(selectedUser);
                    }
                }
            }
        });
    }

    private void handleIncomingMessage(Message message) {
        Platform.runLater(() -> {
            switch (message.getMessageType()) {
                case PUBLIC_TEXT:
                case IMAGE:
                case EMOJI:
                    if (!message.getSender().equals(clientCore.getUser().getUsername())) {
                        addReceivedMessage(message);
                    }
                    break;
                case PRIVATE_TEXT:
                    if (privateMessageHandler != null) {
                        privateMessageHandler.accept(message);
                    }
                    addSystemMessage("您收到来自 " + message.getSender() + " 的新私聊消息");
                    break;
                case USER_LIST:
                    updateUserList(message.getContent());
                    break;
                case SYSTEM_ANNOUNCEMENT:
                    addSystemMessage(message.getContent());
                    break;
                case AUTH_SUCCESS:
                case AUTH_FAIL:
                    // 认证消息已在 onAuthenticated 中处理
                    break;
                default:
                    System.out.println("收到未知类型的消息: " + message.getMessageType());
                    break;
            }
        });
    }

    private void updateUserList(String userListJson) {
        if (userListJson == null || userListJson.isEmpty()) return;

        String[] userArray = userListJson.split(",");
        ObservableList<String> users = FXCollections.observableArrayList();

        // 过滤掉自己的用户名
        String currentUsername = clientCore.getUser().getUsername();
        for (String user : userArray) {
            if (!user.trim().isEmpty() && !user.equals(currentUsername)) {
                users.add(user);
            }
        }

        Platform.runLater(() -> onlineUsersList.setItems(users));
    }

    @FXML
    private void onSendClick() {
        String content = inputField.getText().trim();
        if (!content.isEmpty() && clientCore != null) {
            clientCore.sendPublicMessage(content, Message.MessageType.PUBLIC_TEXT);
            addSentMessage(content, Message.MessageType.PUBLIC_TEXT);
            inputField.clear();
        }
    }

    private void addSentMessage(String content, Message.MessageType type) {
        HBox messageBox = new HBox();
        messageBox.setAlignment(Pos.CENTER_RIGHT);
        messageBox.setSpacing(10);

        Label timeLabel = new Label(timeFormat.format(new Date()));
        timeLabel.setStyle("-fx-text-fill: #999999; -fx-font-size: 11px;");

        VBox bubble = createMessageBubble(content, type, "#95ec69", "#000000");

        messageBox.getChildren().addAll(timeLabel, bubble);
        messageContainer.getChildren().add(messageBox);
    }

    private void addReceivedMessage(Message message) {
        HBox messageBox = new HBox();
        messageBox.setAlignment(Pos.CENTER_LEFT);
        messageBox.setSpacing(10);

        VBox contentBox = new VBox(5);
        Label nameLabel = new Label(message.getSender());
        nameLabel.setStyle("-fx-text-fill: #666666; -fx-font-size: 12px;");

        VBox bubble = createMessageBubble(message.getContent(), message.getMessageType(), "#ffffff", "#000000");

        Label timeLabel = new Label(timeFormat.format(new Date(message.getTimestamp())));
        timeLabel.setStyle("-fx-text-fill: #999999; -fx-font-size: 11px;");

        contentBox.getChildren().addAll(nameLabel, bubble);
        messageBox.getChildren().addAll(contentBox, timeLabel);
        messageContainer.getChildren().add(messageBox);
    }

    private void addSystemMessage(String content) {
        HBox messageBox = new HBox();
        messageBox.setAlignment(Pos.CENTER);

        Label systemLabel = new Label(content);
        systemLabel.setStyle(
                "-fx-background-color: #e0e0e0; " +
                        "-fx-text-fill: #666666; " +
                        "-fx-padding: 5 10; " +
                        "-fx-background-radius: 5; " +
                        "-fx-font-size: 12px;"
        );

        messageBox.getChildren().add(systemLabel);
        messageContainer.getChildren().add(messageBox);
    }

    private VBox createMessageBubble(String content, Message.MessageType type, String bgColor, String textColor) {
        VBox bubble = new VBox();
        bubble.setStyle(
                "-fx-background-color: " + bgColor + "; " +
                        "-fx-background-radius: 10; " +
                        "-fx-padding: 10 15; " +
                        "-fx-max-width: 400; " +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 5, 0, 0, 2);"
        );

        if (type == Message.MessageType.PUBLIC_TEXT || type == Message.MessageType.PRIVATE_TEXT) {
            Text textNode = new Text(content);
            textNode.setFill(javafx.scene.paint.Color.web(textColor));
            textNode.setWrappingWidth(350);
            bubble.getChildren().add(textNode);
        } else if (type == Message.MessageType.EMOJI) {
            bubble.getChildren().add(new Label(content));
        } else if (type == Message.MessageType.IMAGE) {
            Label imageLabel = new Label("[图片]");
            bubble.getChildren().add(imageLabel);
        }

        return bubble;
    }
}