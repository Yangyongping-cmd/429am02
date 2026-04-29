package com.datapocket;

import com.datapocket.utils.LocalStorage;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class DataPocketApp {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        SwingUtilities.invokeLater(() -> {
            showLoginDialog();
        });
    }

    private static void showLoginDialog() {
        JFrame loginFrame = new JFrame("DataPocket - 登录");
        loginFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        loginFrame.setSize(400, 300);
        loginFrame.setLocationRelativeTo(null);
        loginFrame.setResizable(false);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel headerPanel = new JPanel();
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));
        
        JLabel titleLabel = new JLabel("DataPocket");
        titleLabel.setFont(new Font("微软雅黑", Font.BOLD, 24));
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JLabel subtitleLabel = new JLabel("随身数据助手");
        subtitleLabel.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        subtitleLabel.setForeground(Color.GRAY);
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        headerPanel.add(titleLabel);
        headerPanel.add(Box.createVerticalStrut(5));
        headerPanel.add(subtitleLabel);
        
        mainPanel.add(headerPanel, BorderLayout.NORTH);

        boolean isFirstTime = !LocalStorage.isMasterPasswordSet();
        
        JPanel contentPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);

        JPasswordField passwordField = new JPasswordField(20);
        passwordField.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        
        JPasswordField confirmPasswordField = new JPasswordField(20);
        confirmPasswordField.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        
        JLabel statusLabel = new JLabel(" ");
        statusLabel.setForeground(Color.RED);
        statusLabel.setFont(new Font("微软雅黑", Font.PLAIN, 11));

        gbc.gridx = 0;
        gbc.gridy = 0;
        if (isFirstTime) {
            contentPanel.add(new JLabel("设置主密码:"), gbc);
        } else {
            contentPanel.add(new JLabel("输入主密码:"), gbc);
        }

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        contentPanel.add(passwordField, gbc);

        if (isFirstTime) {
            gbc.gridx = 0;
            gbc.gridy = 1;
            contentPanel.add(new JLabel("确认密码:"), gbc);

            gbc.gridx = 1;
            contentPanel.add(confirmPasswordField, gbc);
        }

        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        contentPanel.add(statusLabel, gbc);

        mainPanel.add(contentPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        
        JButton okButton = new JButton(isFirstTime ? "设置" : "登录");
        okButton.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        okButton.setPreferredSize(new Dimension(100, 35));
        
        JButton cancelButton = new JButton("退出");
        cancelButton.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        cancelButton.setPreferredSize(new Dimension(100, 35));

        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);

        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        loginFrame.add(mainPanel);

        ActionListener loginAction = new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String password = new String(passwordField.getPassword());
                
                if (isFirstTime) {
                    String confirmPassword = new String(confirmPasswordField.getPassword());
                    
                    if (password.isEmpty()) {
                        statusLabel.setText("密码不能为空");
                        return;
                    }
                    
                    if (password.length() < 6) {
                        statusLabel.setText("密码长度至少6位");
                        return;
                    }
                    
                    if (!password.equals(confirmPassword)) {
                        statusLabel.setText("两次输入的密码不一致");
                        return;
                    }
                    
                    try {
                        LocalStorage.setupMasterPassword(password);
                        loginFrame.dispose();
                        launchMainFrame();
                    } catch (Exception ex) {
                        statusLabel.setText("设置密码失败: " + ex.getMessage());
                        ex.printStackTrace();
                    }
                } else {
                    if (password.isEmpty()) {
                        statusLabel.setText("请输入密码");
                        return;
                    }
                    
                    try {
                        if (LocalStorage.verifyMasterPassword(password)) {
                            loginFrame.dispose();
                            launchMainFrame();
                        } else {
                            statusLabel.setText("密码错误，请重试");
                            passwordField.setText("");
                            passwordField.requestFocus();
                        }
                    } catch (Exception ex) {
                        statusLabel.setText("验证失败: " + ex.getMessage());
                        ex.printStackTrace();
                    }
                }
            }
        };

        okButton.addActionListener(loginAction);
        cancelButton.addActionListener(e -> System.exit(0));
        
        passwordField.addActionListener(loginAction);
        if (isFirstTime) {
            confirmPasswordField.addActionListener(loginAction);
        }

        loginFrame.setVisible(true);
        passwordField.requestFocus();
    }

    private static void launchMainFrame() {
        MainFrame mainFrame = new MainFrame();
        mainFrame.setVisible(true);
    }
}
