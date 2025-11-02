package com.chat.gui;
import com.chat.core.ClientCore;
import com.chat.core.entity.Message;
import com.chat.gui.component.MsgTextArea;
import com.chat.gui.component.InputPanel;
import com.chat.gui.dialog.ConnectDialog;
import javax.swing.*;
import java.awt.*;

public class ClientFrame extends JFrame {
    private final MsgTextArea msgArea;
    private final InputPanel inputPanel;
    private ClientCore clientCore;
    private String username;
    private boolean isConnecting = false; // 防止重复连接

    public ClientFrame() {
        super("局域网聊天 - 未连接");
        msgArea = new MsgTextArea();
        inputPanel = new InputPanel();
        init();
    }

    private void init() {
        setSize(600, 500);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        initLayout();
        initListener();
        showConnectDialog();
        setVisible(true);
    }

    private void initLayout() {
        JScrollPane scrollPane = new JScrollPane(msgArea);
        scrollPane.setPreferredSize(new Dimension(580, 400));
        add(scrollPane, BorderLayout.CENTER);
        add(inputPanel, BorderLayout.SOUTH);
    }

    private void initListener() {
        inputPanel.setOnSendClickListener(content -> {
            if (clientCore != null) {
                // 【修复点】将 TEXT 修改为 PUBLIC_TEXT
                clientCore.sendPublicMessage(content, Message.MessageType.PUBLIC_TEXT);
                // 发送后立即显示，无需等待服务器回传
                msgArea.addMessage("[自己]：" + content);
            }
        });
    }

    private void showConnectDialog() {
        if (isConnecting) return;
        isConnecting = true;
        ConnectDialog dialog = new ConnectDialog(this);
        if (dialog.showDialog()) {
            String serverIp = dialog.getServerIp();
            username = dialog.getUsername();
            int port = 8888;
            new Thread(() -> {
                // 【修改点】ClientCore构造函数也需要修改，与ClientMain同样的问题
                clientCore = new ClientCore(serverIp, port);
                // 【修改点】使用login方法代替connect
                boolean isSuccess = clientCore.login(username, "123456"); // 简化处理，密码写死

                SwingUtilities.invokeLater(() -> {
                    isConnecting = false;
                    if (isSuccess) {
                        setTitle("局域网聊天 - " + username + "（已连接：" + serverIp + "）");
                        inputPanel.setInputEnabled(true);
                        msgArea.addMessage("【系统】成功连接到服务端！");
                        // 添加消息监听
                        clientCore.setOnMessageListener(new ClientCore.OnMessageListener() {
                            @Override
                            public void onMessageReceived(Message message) {
                                // 【修复点】如果消息的发送者是当前用户自己，则不处理，避免重复显示
                                if (!message.getSender().equals(clientCore.getUser().getUsername())) {
                                    SwingUtilities.invokeLater(() ->
                                            msgArea.addMessage("[" + message.getSender() + "]：" + message.getContent())
                                    );
                                }
                            }
                            @Override
                            public void onDisconnected() {
                                SwingUtilities.invokeLater(() -> {
                                    msgArea.addMessage("【系统】连接已断开！");
                                    showConnectDialog(); // 断开后重新连接
                                });
                            }

                            @Override
                            public void onAuthenticated(boolean success, String reason) {
                                // 这个回调在 Swing 客户端中也需要实现
                                if (!success) {
                                    msgArea.addMessage("【系统】认证失败：" + reason);
                                    showConnectDialog(); // 认证失败也重连
                                }
                            }
                        });
                    } else {
                        msgArea.addMessage("【系统】连接失败，请重试！");
                        showConnectDialog();
                    }
                });
            }).start();
        } else {
            isConnecting = false;
            dispose();
            System.exit(0);
        }
    }

    public static void main(String[] args) {
        // 设置一个现代的观感
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        new ClientFrame();
    }
}
