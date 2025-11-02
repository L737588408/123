package com.chat.core;

import com.chat.core.entity.Message;
import com.chat.core.entity.User;
import java.io.*;
import java.net.InetAddress;
import java.net.Socket;
import java.net.UnknownHostException;

public class ClientCore {
    private String serverIp;
    private int port;
    private User user;
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private OnMessageListener onMessageListener;

    public interface OnMessageListener {
        void onMessageReceived(Message message);
        void onDisconnected();
        void onAuthenticated(boolean success, String reason);
    }

    public void setOnMessageListener(OnMessageListener listener) {
        this.onMessageListener = listener;
    }

    public ClientCore(String serverIp, int port) {
        this.serverIp = serverIp;
        this.port = port;
        this.user = new User("", getLocalIp());
    }

    private String getLocalIp() {
        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch (UnknownHostException e) {
            return "未知IP";
        }
    }

    public boolean login(String username, String password) {
        this.user = new User(username, getLocalIp());
        try {
            socket = new Socket(serverIp, port);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);

            String loginContent = username + ":::" + password;
            out.println(new Message(username, "server", loginContent, Message.MessageType.LOGIN).toString());

            new Thread(this::receiveMessages).start();
            return true;
        } catch (IOException e) {
            System.err.println("连接服务器失败：" + e.getMessage());
            if(onMessageListener != null) onMessageListener.onAuthenticated(false, "无法连接到服务器");
            return false;
        }
    }

    public void register(String username, String password) {
        new Thread(() -> {
            try (Socket regSocket = new Socket(serverIp, port);
                 PrintWriter regOut = new PrintWriter(regSocket.getOutputStream(), true);
                 BufferedReader regIn = new BufferedReader(new InputStreamReader(regSocket.getInputStream()))) {

                String registerContent = username + ":::" + password;
                regOut.println(new Message(username, "server", registerContent, Message.MessageType.REGISTER).toString());

                String response = regIn.readLine();
                Message msg = Message.fromString(response);
                if (onMessageListener != null && msg != null) {
                    if(msg.getMessageType() == Message.MessageType.AUTH_SUCCESS) {
                        onMessageListener.onAuthenticated(true, "注册成功");
                    } else {
                        onMessageListener.onAuthenticated(false, msg.getContent());
                    }
                }
            } catch (IOException e) {
                System.err.println("注册请求失败：" + e.getMessage());
                if(onMessageListener != null) onMessageListener.onAuthenticated(false, "注册请求失败");
            }
        }).start();
    }

    private void receiveMessages() {
        try {
            String msgStr;
            while ((msgStr = in.readLine()) != null) {
                Message message = Message.fromString(msgStr);
                if (message != null) {
                    if (message.getMessageType() == Message.MessageType.AUTH_SUCCESS) {
                        if (onMessageListener != null) onMessageListener.onAuthenticated(true, "登录成功");
                    } else if (message.getMessageType() == Message.MessageType.AUTH_FAIL) {
                        if (onMessageListener != null) onMessageListener.onAuthenticated(false, message.getContent());
                        disconnect();
                    } else if (onMessageListener != null) {
                        onMessageListener.onMessageReceived(message);
                    }
                }
            }
        } catch (IOException e) {
            // 连接中断
        }
        if (onMessageListener != null) {
            onMessageListener.onDisconnected();
        }
    }

    public void sendPublicMessage(String content, Message.MessageType type) {
        if (out != null && !content.isEmpty()) {
            Message message = new Message(user.getUsername(), "ALL", content, type);
            out.println(message.toString());
        }
    }

    public void sendPrivateMessage(String content, Message.MessageType type, String receiver) {
        if (out != null && !content.isEmpty()) {
            Message message = new Message(user.getUsername(), receiver, content, type);
            out.println(message.toString());
        }
    }

    // 【新增】发送不带内容的消息（用于请求类消息）
    public void sendMessage(Message.MessageType type) {
        sendMessage("", type, "server");
    }

    // 【新增】发送带内容的消息到指定接收者
    public void sendMessage(String content, Message.MessageType type, String receiver) {
        if (out != null) {
            Message message = new Message(user.getUsername(), receiver, content, type);
            out.println(message.toString());
        }
    }

    public void disconnect() {
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public User getUser() {
        return user;
    }

    public boolean isConnected() {
        return socket != null && !socket.isClosed();
    }
}