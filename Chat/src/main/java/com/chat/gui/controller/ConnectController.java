package com.chat.gui.controller;
import com.chat.core.ClientCore;
import com.chat.core.entity.Message;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.io.IOException;
import java.util.function.Consumer;
public class ConnectController {
    @FXML private TextField ipField;
    @FXML private TextField portField;
    @FXML private TextField usernameField;
    @FXML private Button connectBtn;
    @FXML private ProgressBar progressIndicator;
    @FXML private Label statusLabel;
    private Consumer<ClientCore> onConnectedCallback;
    private Stage stage;
    public void setOnConnectedCallback(Consumer<ClientCore> callback) {
        this.onConnectedCallback = callback;
    }
    public void setStage(Stage stage) {
        this.stage = stage;
    }
    @FXML
    private void handleConnect(ActionEvent event) {
        String ip = ipField.getText().trim();
        String portText = portField.getText().trim();
        String username = usernameField.getText().trim();
        if (ip.isEmpty() || portText.isEmpty() || username.isEmpty()) {
            statusLabel.setText("所有字段都不能为空！");
            return;
        }
        int port;
        try {
            port = Integer.parseInt(portText);
        } catch (NumberFormatException e) {
            statusLabel.setText("端口号必须是数字！");
            return;
        }
        // UI更新：显示加载状态
        connectBtn.setDisable(true);
        progressIndicator.setVisible(true);
        statusLabel.setText("正在连接...");
        // 在新线程中执行网络操作，避免阻塞UI
        new Thread(() -> {
            try {
                // 【修改点1】使用新的构造函数，只传入 ip 和 port
                ClientCore clientCore = new ClientCore(ip, port);
                // 【修改点2】调用 login 方法进行认证
                // login 方法内部会处理连接和发送认证信息，并返回一个布尔值表示请求是否已成功发出
                boolean loginInitiated = clientCore.login(username, "123456"); // 密码可以暂时写死或从界面获取
                if (loginInitiated) {
                    // 连接请求已成功发送，设置监听器等待服务器响应
                    clientCore.setOnMessageListener(new ClientCore.OnMessageListener() {
                        @Override
                        public void onMessageReceived(Message message) {
                            // 在连接窗口，通常不处理普通消息
                        }
                        @Override
                        public void onDisconnected() {
                            Platform.runLater(() -> {
                                statusLabel.setText("连接已断开");
                                connectBtn.setDisable(false);
                                progressIndicator.setVisible(false);
                            });
                        }
                        @Override
                        public void onAuthenticated(boolean success, String reason) {
                            Platform.runLater(() -> {
                                if (success) {
                                    statusLabel.setText("认证成功！");
                                    // 通过回调将 ClientCore 实例传递给主应用
                                    if (onConnectedCallback != null) {
                                        onConnectedCallback.accept(clientCore);
                                    }
                                    // 关闭连接窗口
                                    if (stage != null) {
                                        stage.close();
                                    }
                                } else {
                                    statusLabel.setText("认证失败: " + reason);
                                    connectBtn.setDisable(false);
                                    progressIndicator.setVisible(false);
                                }
                            });
                        }
                    });
                } else {
                    Platform.runLater(() -> {
                        statusLabel.setText("无法发起连接，请检查网络或服务器状态。");
                        connectBtn.setDisable(false);
                        progressIndicator.setVisible(false);
                    });
                }
            } catch (Exception e) {
                Platform.runLater(() -> {
                    statusLabel.setText("连接出错: " + e.getMessage());
                    connectBtn.setDisable(false);
                    progressIndicator.setVisible(false);
                });
                e.printStackTrace();
            }
        }).start();
    }
    @FXML
    private void handleCancel() {
        if (stage != null) {
            stage.close();
        }
    }
}