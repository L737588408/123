package com.chat.gui.controller;

import com.chat.core.ClientCore;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.util.function.Consumer;

public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Button loginBtn;
    @FXML private Button registerBtn;
    @FXML private Label statusLabel;
    @FXML private ProgressBar progressBar;

    private ClientCore clientCore;
    private Consumer<LoginData> onLoginCallback;

    // 【新增】设置 ClientCore 的 Setter
    public void setClientCore(ClientCore clientCore) {
        this.clientCore = clientCore;
    }

    // 【修改】现在 LoginData 是一个独立类
    public void setOnLoginCallback(Consumer<LoginData> callback) {
        this.onLoginCallback = callback;
    }

    @FXML
    private void initialize() {
        statusLabel.setText("请输入用户名和密码");
        progressBar.setVisible(false);
        progressBar.setProgress(ProgressIndicator.INDETERMINATE_PROGRESS);
        loginBtn.setDefaultButton(true);
    }

    @FXML
    private void handleLogin() {
        String username = usernameField.getText();
        String password = passwordField.getText();

        if (username == null || username.trim().isEmpty()) {
            statusLabel.setText("用户名不能为空！");
            return;
        }

        if (password == null || password.trim().isEmpty()) {
            statusLabel.setText("密码不能为空！");
            return;
        }

        // 进入登录中状态
        statusLabel.setText("正在登录，请稍候...");
        loginBtn.setDisable(true);
        registerBtn.setDisable(true);
        progressBar.setVisible(true);

        // 通过回调将数据传递给调用者 (WeChatClientFrame)
        if (onLoginCallback != null) {
            onLoginCallback.accept(new LoginData(username, password));
        }
    }

    // 【修改：实现注册逻辑】
    @FXML
    private void handleRegister() {
        String username = usernameField.getText();
        String password = passwordField.getText();

        if (username == null || username.trim().isEmpty()) {
            statusLabel.setText("用户名不能为空！");
            return;
        }

        if (password == null || password.trim().isEmpty()) {
            statusLabel.setText("密码不能为空！");
            return;
        }

        if (clientCore == null) {
            statusLabel.setText("系统错误：客户端核心未初始化。");
            return;
        }

        // 进入注册中状态
        statusLabel.setText("正在发送注册请求...");
        loginBtn.setDisable(true);
        registerBtn.setDisable(true);
        progressBar.setVisible(true);

        // 调用 ClientCore 的注册方法。结果将通过 ClientCore 的监听器异步返回
        clientCore.register(username, password);
    }

    /**
     * 供外部调用的方法，用于显示登录错误或重置状态
     */
    public void showLoginError(String message) {
        statusLabel.setText(message);
        loginBtn.setDisable(false);
        registerBtn.setDisable(false);
        progressBar.setVisible(false);
        passwordField.clear();
    }

    /**
     * 供外部调用的方法，用于显示注册结果并重置状态
     */
    public void showRegisterResult(boolean success, String message) {
        if (success) {
            statusLabel.setText(message + "，请登录。");
        } else {
            statusLabel.setText("注册失败：" + message);
        }
        loginBtn.setDisable(false);
        registerBtn.setDisable(false);
        progressBar.setVisible(false);
        passwordField.clear();
        usernameField.clear(); // 注册失败后清空用户名
    }

    /**
     * 供外部调用的方法，用于显示登录成功状态
     */
    public void showLoginSuccess() {
        statusLabel.setText("登录成功！正在跳转...");
        progressBar.setProgress(1.0);
    }
}