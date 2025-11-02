package com.chat;

import com.chat.core.ServerCore;

public class ServerMain {
    public static void main(String[] args) {
        ServerCore server = new ServerCore(8888);
        server.start();
    }
}