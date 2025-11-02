package com.chat;

import com.chat.gui.WeChatClientFrame;
import javafx.application.Application;

public class WeChatClientMain {
    public static void main(String[] args) {
        // JavaFX 8兼容的启动方式
        Application.launch(WeChatClientFrame.class, args);
    }
}