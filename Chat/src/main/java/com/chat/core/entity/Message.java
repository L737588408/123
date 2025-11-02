package com.chat.core.entity;

public class Message {
    private String sender;
    private String receiver;
    private String content;
    private long timestamp;
    private MessageType messageType;

    // 【扩展】消息类型枚举
    public enum MessageType {
        // 聊天相关
        PUBLIC_TEXT,    // 【旧：TEXT】群聊文本
        PRIVATE_TEXT,   // 【新增】私聊文本
        IMAGE,          // 图片
        EMOJI,          // 表情

        // 认证相关
        LOGIN,          // 【新增】登录请求
        REGISTER,       // 【新增】注册请求
        AUTH_SUCCESS,   // 【新增】认证成功
        AUTH_FAIL,      // 【新增】认证失败

        // 系统相关
        USER_LIST,      // 【新增】服务器返回的在线用户列表
        SYSTEM_ANNOUNCEMENT, // 【新增】系统公告 (如用户上线/下线)

        // 【新增】用户信息相关
        PROFILE_REQUEST,        // 请求用户信息
        PROFILE_RESPONSE,       // 返回用户信息
        PROFILE_UPDATE,         // 更新用户信息
        PROFILE_UPDATE_SUCCESS, // 更新成功
        PROFILE_UPDATE_FAIL,    // 更新失败

        // 【新增】好友系统相关
        FRIEND_REQUEST,         // 好友请求
        FRIEND_ACCEPT,          // 接受好友请求
        FRIEND_REJECT,          // 拒绝好友请求
        FRIEND_DELETE,          // 删除好友
        FRIEND_LIST_REQUEST,    // 请求好友列表
        FRIEND_LIST_RESPONSE,   // 返回好友列表
        FRIEND_REMARK_UPDATE,   // 更新好友备注

        // 【新增】在线用户相关
        ONLINE_USERS_REQUEST,   // 请求在线用户列表
        ONLINE_USERS_RESPONSE   // 返回在线用户列表
    }

    // 【兼容性构造函数】为旧的群聊消息提供便捷创建
    @Deprecated
    public Message(String sender, String content, MessageType messageType) {
        this(sender, "ALL", content, messageType);
    }

    // 【主构造函数】新的构造函数，包含接收者
    public Message(String sender, String receiver, String content, MessageType messageType) {
        this.sender = sender;
        this.receiver = receiver;
        this.content = content;
        this.messageType = messageType;
        this.timestamp = System.currentTimeMillis();
    }

    public String getSender() { return sender; }
    public String getReceiver() { return receiver; }
    public String getContent() { return content; }
    public long getTimestamp() { return timestamp; }
    public MessageType getMessageType() { return messageType; }

    @Override
    public String toString() {
        return sender + "|||" + receiver + "|||" + content + "|||" + messageType + "|||" + timestamp;
    }

    public static Message fromString(String str) {
        if (str == null || str.isEmpty()) return null;
        String[] parts = str.split("\\|\\|\\|");
        if (parts.length < 5) return null;

        String sender = parts[0];
        String receiver = parts[1];
        String content = parts[2];
        MessageType messageType = MessageType.valueOf(parts[3]);
        long timestamp = Long.parseLong(parts[4]);

        Message msg = new Message(sender, receiver, content, messageType);
        // 使用反射设置timestamp，保持原始时间
        try {
            java.lang.reflect.Field field = Message.class.getDeclaredField("timestamp");
            field.setAccessible(true);
            field.set(msg, timestamp);
        } catch (Exception e) {
            // 如果失败，使用默认的当前时间
        }

        return msg;
    }
}