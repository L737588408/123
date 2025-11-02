package com.chat.gui.controller;

/**
 * 用于封装登录/注册信息的简单数据结构
 * 该类从 LoginController 中分离出来，以解决类找不到的编译问题。
 */
public class LoginData {
    public final String username;
    public final String password;

    public LoginData(String username, String password) {
        this.username = username;
        this.password = password;
    }
}