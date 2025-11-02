package com.chat.gui.controller;

import com.chat.core.ClientCore;
import com.chat.core.entity.Message;
import com.chat.core.entity.UserProfile;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

/**
 * 用户信息编辑控制器
 */
public class ProfileEditController {

    @FXML private Label avatarLabel;
    @FXML private Label usernameLabel;
    @FXML private TextField nicknameField;
    @FXML private ComboBox<String> genderCombo;
    @FXML private TextField birthdayField;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private TextArea signatureArea;
    @FXML private Label statusLabel;

    private ClientCore clientCore;
    private UserProfile currentProfile;
    private Stage stage;

    // 头像表情列表
    private static final String[] AVATARS = {
            "😊", "😎", "🤓", "😜", "🥳", "🤗", "😇", "🤠",
            "👨", "👩", "🧑", "👦", "👧", "🐱", "🐶", "🐼"
    };
    private int currentAvatarIndex = 0;

    /**
     * 设置ClientCore（必须方法）
     */
    public void setClientCore(ClientCore core) {
        this.clientCore = core;
    }

    public void setStage(Stage stage) {
        this.stage = stage;
    }

    public void setProfile(UserProfile profile) {
        this.currentProfile = profile;
        loadProfileData();
    }

    @FXML
    private void initialize() {
        if (genderCombo != null && genderCombo.getItems().size() > 0) {
            genderCombo.getSelectionModel().selectFirst();
        }
    }

    /**
     * 加载用户信息到界面
     */
    private void loadProfileData() {
        if (currentProfile == null) return;

        Platform.runLater(() -> {
            usernameLabel.setText(currentProfile.getUsername());
            nicknameField.setText(currentProfile.getNickname());

            // 设置性别
            String genderText = currentProfile.getGender().getLabel();
            genderCombo.getSelectionModel().select(genderText);

            birthdayField.setText(currentProfile.getBirthday());
            emailField.setText(currentProfile.getEmail());
            phoneField.setText(currentProfile.getPhone());
            signatureArea.setText(currentProfile.getSignature());

            // 设置头像（这里简化处理，使用表情符号）
            avatarLabel.setText(currentProfile.getAvatarPath().equals("default_avatar.png") ?
                    "😊" : currentProfile.getAvatarPath());
        });
    }

    /**
     * 更换头像
     */
    @FXML
    private void handleChangeAvatar() {
        currentAvatarIndex = (currentAvatarIndex + 1) % AVATARS.length;
        avatarLabel.setText(AVATARS[currentAvatarIndex]);
    }

    /**
     * 保存用户信息
     */
    @FXML
    private void handleSave() {
        if (currentProfile == null || clientCore == null) {
            showStatus("系统错误：无法保存", true);
            return;
        }

        // 验证输入
        String nickname = nicknameField.getText().trim();
        if (nickname.isEmpty()) {
            showStatus("昵称不能为空", true);
            return;
        }

        String email = emailField.getText().trim();
        if (!email.isEmpty() && !email.matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
            showStatus("邮箱格式不正确", true);
            return;
        }

        String phone = phoneField.getText().trim();
        if (!phone.isEmpty() && !phone.matches("^1[3-9]\\d{9}$")) {
            showStatus("手机号格式不正确", true);
            return;
        }

        // 更新profile对象
        currentProfile.setNickname(nickname);
        currentProfile.setAvatarPath(avatarLabel.getText());
        currentProfile.setSignature(signatureArea.getText().trim());
        currentProfile.setBirthday(birthdayField.getText().trim());
        currentProfile.setEmail(email);
        currentProfile.setPhone(phone);

        // 设置性别
        String selectedGender = genderCombo.getSelectionModel().getSelectedItem();
        if ("男".equals(selectedGender)) {
            currentProfile.setGender(UserProfile.Gender.MALE);
        } else if ("女".equals(selectedGender)) {
            currentProfile.setGender(UserProfile.Gender.FEMALE);
        } else {
            currentProfile.setGender(UserProfile.Gender.UNKNOWN);
        }

        // 发送更新请求到服务器
        if (clientCore != null && clientCore.isConnected()) {
            clientCore.sendMessage(
                    currentProfile.toTransferString(),
                    Message.MessageType.PROFILE_UPDATE,
                    "server"
            );
            showStatus("正在保存...", false);

            // 延迟关闭窗口
            new Thread(() -> {
                try {
                    Thread.sleep(1000);
                    Platform.runLater(() -> {
                        showStatus("✅ 保存成功", false);
                        Thread closeThread = new Thread(() -> {
                            try {
                                Thread.sleep(1000);
                                Platform.runLater(() -> {
                                    if (stage != null) stage.close();
                                });
                            } catch (InterruptedException ignored) {}
                        });
                        closeThread.start();
                    });
                } catch (InterruptedException ignored) {}
            }).start();
        } else {
            showStatus("未连接到服务器", true);
        }
    }

    /**
     * 取消编辑
     */
    @FXML
    private void handleCancel() {
        if (stage != null) {
            stage.close();
        }
    }

    /**
     * 显示状态信息
     */
    private void showStatus(String message, boolean isError) {
        Platform.runLater(() -> {
            statusLabel.setText(message);
            statusLabel.setStyle(isError ?
                    "-fx-text-fill: #fa5151; -fx-font-weight: bold;" :
                    "-fx-text-fill: #07c160; -fx-font-weight: bold;");
        });
    }
}