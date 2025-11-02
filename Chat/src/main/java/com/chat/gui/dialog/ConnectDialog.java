package com.chat.gui.dialog;

import com.chat.gui.ClientFrame;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class ConnectDialog extends JDialog {
    private final JTextField ipField;
    private final JTextField nameField;
    private boolean isConfirmed = false;

    public ConnectDialog(ClientFrame parent) {
        super(parent, "连接服务端", true);
        setSize(300, 200);
        setLocationRelativeTo(parent);

        ipField = new JTextField("192.168.1.18"); // 示例IP，可修改
        nameField = new JTextField("用户" + (int) (Math.random() * 1000));

        JPanel panel = new JPanel(new GridLayout(3, 2, 5, 5));
        panel.add(new JLabel("服务端IP："));
        panel.add(ipField);
        panel.add(new JLabel("用户名："));
        panel.add(nameField);

        JButton confirmBtn = new JButton("连接");
        JButton cancelBtn = new JButton("取消");

        JPanel btnPanel = new JPanel();
        btnPanel.add(confirmBtn);
        btnPanel.add(cancelBtn);

        add(panel, BorderLayout.CENTER);
        add(btnPanel, BorderLayout.SOUTH);

        confirmBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                isConfirmed = true;
                dispose();
            }
        });

        cancelBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });
    }

    public boolean showDialog() {
        setVisible(true);
        return isConfirmed;
    }

    public String getServerIp() {
        return ipField.getText();
    }

    public String getUsername() {
        return nameField.getText();
    }
}