package com.datapocket;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class MainFrame extends JFrame {
    private CardLayout cardLayout;
    private JPanel contentPanel;
    private JPanel navigationPanel;
    
    private FileManagerPanel fileManagerPanel;
    private DataParserPanel dataParserPanel;
    private PrivacyToolsPanel privacyToolsPanel;

    public MainFrame() {
        setTitle("DataPocket - 随身数据助手");
        setSize(1000, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(true);
        
        initComponents();
    }

    private void initComponents() {
        JPanel mainPanel = new JPanel(new BorderLayout());
        
        navigationPanel = createNavigationPanel();
        mainPanel.add(navigationPanel, BorderLayout.WEST);
        
        contentPanel = new JPanel(new CardLayout());
        cardLayout = (CardLayout) contentPanel.getLayout();
        
        fileManagerPanel = new FileManagerPanel();
        dataParserPanel = new DataParserPanel();
        privacyToolsPanel = new PrivacyToolsPanel();
        
        contentPanel.add(fileManagerPanel, "FILE_MANAGER");
        contentPanel.add(dataParserPanel, "DATA_PARSER");
        contentPanel.add(privacyToolsPanel, "PRIVACY_TOOLS");
        
        mainPanel.add(contentPanel, BorderLayout.CENTER);
        
        add(mainPanel);
    }

    private JPanel createNavigationPanel() {
        JPanel navPanel = new JPanel();
        navPanel.setLayout(new BoxLayout(navPanel, BoxLayout.Y_AXIS));
        navPanel.setBorder(new EmptyBorder(20, 10, 20, 10));
        navPanel.setBackground(new Color(45, 55, 72));
        
        JLabel titleLabel = new JLabel("DataPocket");
        titleLabel.setFont(new Font("Microsoft YaHei", Font.BOLD, 20));
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        navPanel.add(titleLabel);
        
        JLabel subtitleLabel = new JLabel("随身数据助手");
        subtitleLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        subtitleLabel.setForeground(new Color(160, 174, 192));
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        navPanel.add(subtitleLabel);
        
        navPanel.add(Box.createVerticalStrut(30));
        
        JButton fileBtn = createNavButton("文件管理", "FILE_MANAGER");
        JButton dataBtn = createNavButton("数据解析", "DATA_PARSER");
        JButton privacyBtn = createNavButton("隐私工具", "PRIVACY_TOOLS");
        
        navPanel.add(fileBtn);
        navPanel.add(Box.createVerticalStrut(10));
        navPanel.add(dataBtn);
        navPanel.add(Box.createVerticalStrut(10));
        navPanel.add(privacyBtn);
        
        navPanel.add(Box.createVerticalGlue());
        
        JLabel statusLabel = new JLabel("本地运行 | 隐私保护");
        statusLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 10));
        statusLabel.setForeground(new Color(160, 174, 192));
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        navPanel.add(statusLabel);
        
        return navPanel;
    }

    private JButton createNavButton(String text, String cardName) {
        JButton button = new JButton(text);
        button.setFont(new Font("Microsoft YaHei", Font.PLAIN, 14));
        button.setForeground(Color.WHITE);
        button.setBackground(new Color(74, 85, 104));
        button.setBorder(new EmptyBorder(12, 20, 12, 20));
        button.setAlignmentX(Component.CENTER_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, button.getPreferredSize().height));
        button.setFocusPainted(false);
        
        button.addActionListener(e -> cardLayout.show(contentPanel, cardName));
        
        return button;
    }
}
