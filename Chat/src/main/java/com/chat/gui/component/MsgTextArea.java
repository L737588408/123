package com.chat.gui.component;

import javax.swing.*;
import java.awt.*;

public class MsgTextArea extends JTextArea {
    public MsgTextArea() {
        setEditable(false);
        setLineWrap(true);
        setFont(new Font("微软雅黑", Font.PLAIN, 14));
    }

    public void addMessage(String message) {
        append(message + "\n");
        setCaretPosition(getDocument().getLength()); // 滚动到底部
    }
}