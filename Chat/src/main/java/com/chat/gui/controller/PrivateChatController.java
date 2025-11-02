package com.chat.gui.controller;

import com.chat.core.ClientCore;
import com.chat.core.entity.Message;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import java.text.SimpleDateFormat;
import java.util.Date;

public class PrivateChatController {
    @FXML private VBox messageContainer;
    @FXML private ScrollPane scrollPane;
    @FXML private TextField inputField;
    @FXML private Button sendBtn;
    @FXML private Label titleLabel;

    private ClientCore clientCore;
    private String chatWithUsername;
    private Stage stage;

    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss");

    public void setClientCore(ClientCore core) {
        this.clientCore = core;
    }

    public void setChatWithUsername(String username) {
        this.chatWithUsername = username;
        titleLabel.setText("与 " + username + " 私聊");
    }

    public void setStage(Stage stage) {
        this.stage = stage;
        // 将controller存储在scene的userData中，方便后续访问
        if (stage.getScene() != null && stage.getScene().getRoot() != null) {
            stage.getScene().getRoot().setUserData(this);
        }
    }

    public Stage getStage() {
        return this.stage;
    }

    public String getChatWithUsername() {
        return this.chatWithUsername;
    }

    public void initialize() {
        scrollPane.vvalueProperty().bind(messageContainer.heightProperty());
        messageContainer.setSpacing(10);
        inputField.setOnAction(e -> onSendClick());
    }

    @FXML
    private void onSendClick() {
        String content = inputField.getText().trim();
        if (!content.isEmpty()) {
            clientCore.sendPrivateMessage(content, Message.MessageType.PRIVATE_TEXT, chatWithUsername);
            addMessageToUI("我", content, Pos.CENTER_RIGHT, "#95ec69");
            inputField.clear();
        }
    }

    public void onMessageReceived(Message message) {
        // 确保消息来自正确的发送者
        if (message.getSender().equals(this.chatWithUsername)) {
            Platform.runLater(() -> {
                addMessageToUI(message.getSender(), message.getContent(), Pos.CENTER_LEFT, "#ffffff");
                // 如果窗口最小化或不在前台，可以提醒用户
                if(stage != null && !stage.isFocused()){
                    stage.toFront();
                }
            });
        }
    }

    private void addMessageToUI(String sender, String content, Pos alignment, String bubbleColor) {
        HBox messageBox = new HBox();
        messageBox.setAlignment(alignment);
        messageBox.setSpacing(10);

        Label timeLabel = new Label(timeFormat.format(new Date()));
        timeLabel.setStyle("-fx-text-fill: #999999; -fx-font-size: 11px;");

        VBox bubble = createBubble(content, bubbleColor);

        if (alignment == Pos.CENTER_RIGHT) {
            messageBox.getChildren().addAll(bubble, timeLabel);
        } else {
            messageBox.getChildren().addAll(timeLabel, bubble);
        }

        messageContainer.getChildren().add(messageBox);
    }

    private VBox createBubble(String content, String bgColor) {
        VBox bubble = new VBox();
        bubble.setStyle("-fx-background-color: " + bgColor + "; " +
                "-fx-background-radius: 10; " +
                "-fx-padding: 10 15; " +
                "-fx-max-width: 300;");

        Label label = new Label(content);
        label.setWrapText(true);
        bubble.getChildren().add(label);

        return bubble;
    }
}