package com.chat.gui.component;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class InputPanel extends JPanel {
    private final JTextField inputField;
    private final JButton sendBtn;
    private OnSendClickListener listener;

    public InputPanel() {
        super(new BorderLayout(5, 5));
        inputField = new JTextField();
        sendBtn = new JButton("发送");

        add(inputField, BorderLayout.CENTER);
        add(sendBtn, BorderLayout.EAST);

        sendBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (listener != null) {
                    listener.onSend(inputField.getText());
                    inputField.setText("");
                }
            }
        });

        // 支持回车发送
        inputField.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                sendBtn.doClick();
            }
        });
    }

    public void setInputEnabled(boolean enabled) {
        inputField.setEditable(enabled);
        sendBtn.setEnabled(enabled);
    }

    public void setOnSendClickListener(OnSendClickListener listener) {
        this.listener = listener;
    }

    public interface OnSendClickListener {
        void onSend(String content);
    }
}