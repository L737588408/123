package com.chat.core;

import com.chat.core.entity.Message;
import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ServerCore {
    private int port;
    private ServerSocket serverSocket;
    private Map<String, ClientHandler> onlineUsers = new ConcurrentHashMap<>();
    private Map<String, String> registeredUsers = new ConcurrentHashMap<>();
    private final String USER_FILE = "users.txt";

    public ServerCore(int port) {
        this.port = port;
        loadUsers();
    }

    /** 读取本地注册用户文件 */
    private void loadUsers() {
        File file = new File(USER_FILE);
        if (!file.exists()) return;
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("\\|\\|\\|");
                if (parts.length == 2) {
                    registeredUsers.put(parts[0], parts[1]);
                }
            }
            System.out.println("✅ 用户数据加载完成，共 " + registeredUsers.size() + " 个用户。");
        } catch (IOException e) {
            System.err.println("❌ 加载用户文件失败: " + e.getMessage());
        }
    }

    /** 保存注册用户到文件 */
    private synchronized boolean saveUser(String username, String password) {
        if (registeredUsers.containsKey(username)) {
            return false;
        }
        registeredUsers.put(username, password);
        try (FileWriter writer = new FileWriter(USER_FILE, true)) {
            writer.write(username + "|||" + password + "\n");
            System.out.println("✅ 用户 " + username + " 注册成功。");
            return true;
        } catch (IOException e) {
            System.err.println("❌ 保存用户文件失败: " + e.getMessage());
            registeredUsers.remove(username);
            return false;
        }
    }

    /** 验证用户登录 */
    private boolean authenticateUser(String username, String password) {
        if (username == null || username.trim().isEmpty()) return false;
        String stored = registeredUsers.get(username);
        return stored != null && stored.equals(password);
    }

    /** 启动服务器 */
    public void start() {
        try {
            serverSocket = new ServerSocket(port);
            System.out.println("🚀 服务器启动成功，监听端口：" + port);
            while (true) {
                Socket clientSocket = serverSocket.accept();
                new ClientHandler(clientSocket).start();
            }
        } catch (IOException e) {
            System.err.println("❌ 服务器启动失败：" + e.getMessage());
        }
    }

    /** 核心：分发消息（区分私聊、群聊、系统） */
    public void dispatchMessage(Message message) {
        Message.MessageType type = message.getMessageType();
        String receiver = message.getReceiver();

        // 私聊：只发给对方和自己
        if (type == Message.MessageType.PRIVATE_TEXT) {
            ClientHandler target = onlineUsers.get(receiver);
            ClientHandler sender = onlineUsers.get(message.getSender());

            if (target != null) {
                target.send(message);
                System.out.println("💬 私聊消息 " + message.getSender() + " → " + receiver + ": " + message.getContent());
            } else if (sender != null) {
                sender.send(new Message(
                        "系统",
                        message.getSender(),
                        "用户 " + receiver + " 不在线，消息未送达。",
                        Message.MessageType.SYSTEM_ANNOUNCEMENT
                ));
            }
            return; // ❗ 一定要return，防止继续群发
        }

        // 登录/注册反馈
        if (type == Message.MessageType.AUTH_SUCCESS || type == Message.MessageType.AUTH_FAIL) {
            ClientHandler client = onlineUsers.get(receiver);
            if (client != null) client.send(message);
            return;
        }

        // 群聊消息 / 系统广播 / 用户列表
        if (type == Message.MessageType.PUBLIC_TEXT ||
                type == Message.MessageType.SYSTEM_ANNOUNCEMENT ||
                type == Message.MessageType.USER_LIST) {
            for (ClientHandler client : onlineUsers.values()) {
                client.send(message);
            }
        }
    }

    /** 广播在线用户列表 */
    private void broadcastUserList() {
        if (onlineUsers.isEmpty()) return;
        String userList = String.join(",", onlineUsers.keySet());
        Message msg = new Message("系统", "ALL", userList, Message.MessageType.USER_LIST);
        dispatchMessage(msg);
    }

    /** 每个客户端的处理线程 */
    public class ClientHandler extends Thread {
        private Socket clientSocket;
        private PrintWriter out;
        private BufferedReader in;
        private String username;
        private boolean isAuthenticated = false;

        public ClientHandler(Socket socket) {
            this.clientSocket = socket;
        }

        @Override
        public void run() {
            try {
                in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream(), "UTF-8"));
                out = new PrintWriter(new OutputStreamWriter(clientSocket.getOutputStream(), "UTF-8"), true);

                // 登录/注册认证阶段
                while (!isAuthenticated) {
                    String line = in.readLine();
                    if (line == null) break;
                    Message msg = Message.fromString(line);
                    if (msg == null) continue;
                    this.username = msg.getSender();

                    if (msg.getMessageType() == Message.MessageType.REGISTER) {
                        String[] parts = msg.getContent().split(":::");
                        if (parts.length < 2) continue;
                        if (saveUser(parts[0], parts[1])) {
                            out.println(new Message("系统", this.username, "注册成功，请重新登录", Message.MessageType.AUTH_SUCCESS).toString());
                        } else {
                            out.println(new Message("系统", this.username, "注册失败：用户名已存在", Message.MessageType.AUTH_FAIL).toString());
                        }
                        return;
                    }

                    if (msg.getMessageType() == Message.MessageType.LOGIN) {
                        String[] parts = msg.getContent().split(":::");
                        if (parts.length < 2) continue;
                        if (authenticateUser(parts[0], parts[1])) {
                            this.username = parts[0];
                            onlineUsers.put(this.username, this);
                            isAuthenticated = true;
                            out.println(new Message("系统", this.username, "", Message.MessageType.AUTH_SUCCESS).toString());
                            sendUserListToSelf();
                            dispatchMessage(new Message("系统", "ALL", this.username + " 上线了", Message.MessageType.SYSTEM_ANNOUNCEMENT));
                            broadcastUserList();
                        } else {
                            out.println(new Message("系统", this.username, "用户名或密码错误", Message.MessageType.AUTH_FAIL).toString());
                            return;
                        }
                    }
                }

                // 认证通过后接收消息
                String msgStr;
                while (isAuthenticated && (msgStr = in.readLine()) != null) {
                    Message message = Message.fromString(msgStr);
                    if (message != null) {
                        Message forward = new Message(this.username,
                                message.getReceiver(),
                                message.getContent(),
                                message.getMessageType());
                        dispatchMessage(forward);
                    }
                }

            } catch (IOException e) {
                System.err.println("⚠️ 客户端异常：" + e.getMessage());
            } finally {
                cleanup();
            }
        }

        /** 给客户端发消息 */
        public void send(Message msg) {
            if (out != null) {
                out.println(msg.toString());
            }
        }

        /** 登录成功后发自己的用户列表 */
        private void sendUserListToSelf() {
            String list = String.join(",", onlineUsers.keySet());
            Message msg = new Message("系统", this.username, list, Message.MessageType.USER_LIST);
            send(msg);
        }

        /** 用户断开清理 */
        private void cleanup() {
            try {
                if (username != null && onlineUsers.containsKey(username)) {
                    onlineUsers.remove(username);
                    dispatchMessage(new Message("系统", "ALL", this.username + " 下线了", Message.MessageType.SYSTEM_ANNOUNCEMENT));
                    broadcastUserList();
                }
                if (clientSocket != null && !clientSocket.isClosed()) clientSocket.close();
                if (in != null) in.close();
                if (out != null) out.close();
            } catch (IOException ignored) {}
        }
    }

    public static void main(String[] args) {
        new ServerCore(8888).start();
    }
}
