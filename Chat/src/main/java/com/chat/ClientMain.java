package com.chat;

import com.chat.core.ClientCore;

public class ClientMain {
    public static void main(String[] args) {
        // 【正确】实例化 ClientCore，只传入 serverIp 和 port
        ClientCore clientCore = new ClientCore("localhost", 8888);

        // 为了演示，生成一个随机的用户名和密码
        String username = "用户" + (int)(Math.random() * 1000);
        String password = "123456"; // 密码可以根据需要修改或动态生成

        System.out.println("尝试使用用户名: " + username + " 登录...");

        // 【正确】调用 login 方法进行认证，而不是 connect
        boolean connectionInitiated = clientCore.login(username, password);

        if (connectionInitiated) {
            System.out.println("连接请求已发送，等待服务器响应...");
            // 注意：实际结果会通过 OnMessageListener 异步返回
            // 在这个简单的main方法中，我们只是发起了请求
        } else {
            System.err.println("无法发起连接，请检查服务器是否运行。");
        }

        // 由于这是一个简单的main方法，程序会立刻退出。
        // 在真实应用中（如JavaFX），程序会保持运行以接收消息。
        // 为了让这个main方法等待一会儿，我们可以加一个简单的sleep
        try {
            Thread.sleep(5000); // 等待5秒钟，看控制台输出
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        System.out.println("客户端演示结束。");
    }
}