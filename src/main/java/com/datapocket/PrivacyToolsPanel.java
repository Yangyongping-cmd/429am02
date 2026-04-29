package com.datapocket;

import com.datapocket.utils.LocalStorage;
import com.datapocket.utils.LocalStorage.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public class PrivacyToolsPanel extends JPanel {
    private JTabbedPane tabbedPane;
    private JLabel statusLabel;

    public PrivacyToolsPanel() {
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(10, 10, 10, 10));
        
        initComponents();
    }

    private void initComponents() {
        tabbedPane = new JTabbedPane();
        
        JPanel passwordPanel = createPasswordPanel();
        JPanel notesPanel = createNotesPanel();
        JPanel clipboardPanel = createClipboardPanel();
        
        tabbedPane.addTab("密码备忘录", new ImageIcon(), passwordPanel, "管理您的密码");
        tabbedPane.addTab("临时便签", new ImageIcon(), notesPanel, "快速记录便签");
        tabbedPane.addTab("剪贴板记录", new ImageIcon(), clipboardPanel, "查看剪贴板历史");
        
        add(tabbedPane, BorderLayout.CENTER);

        statusLabel = new JLabel("就绪 - 所有数据仅本地保存，保护您的隐私");
        statusLabel.setBorder(new EmptyBorder(5, 10, 5, 10));
        add(statusLabel, BorderLayout.SOUTH);
    }

    private JPanel createPasswordPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        
        JPanel toolbarPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        toolbarPanel.setBorder(BorderFactory.createEtchedBorder());

        JButton addBtn = new JButton("新增密码");
        addBtn.addActionListener(e -> showPasswordDialog(null));
        toolbarPanel.add(addBtn);

        JButton editBtn = new JButton("编辑密码");
        editBtn.addActionListener(e -> editSelectedPassword());
        toolbarPanel.add(editBtn);

        JButton deleteBtn = new JButton("删除密码");
        deleteBtn.addActionListener(e -> deleteSelectedPassword());
        toolbarPanel.add(deleteBtn);

        JButton copyUserBtn = new JButton("复制用户名");
        copyUserBtn.addActionListener(e -> copySelectedUsername());
        toolbarPanel.add(copyUserBtn);

        JButton copyPassBtn = new JButton("复制密码");
        copyPassBtn.addActionListener(e -> copySelectedPassword());
        toolbarPanel.add(copyPassBtn);

        toolbarPanel.add(new JSeparator(SwingConstants.VERTICAL));

        JButton backupBtn = new JButton("备份数据");
        backupBtn.addActionListener(e -> backupData());
        toolbarPanel.add(backupBtn);

        JButton restoreBtn = new JButton("恢复数据");
        restoreBtn.addActionListener(e -> restoreData());
        toolbarPanel.add(restoreBtn);

        JButton changePassBtn = new JButton("修改主密码");
        changePassBtn.addActionListener(e -> changeMasterPassword());
        toolbarPanel.add(changePassBtn);

        toolbarPanel.add(new JLabel("搜索:"));
        JTextField searchField = new JTextField(15);
        searchField.setName("passwordSearchField");
        toolbarPanel.add(searchField);

        panel.add(toolbarPanel, BorderLayout.NORTH);

        String[] columns = {"标题", "用户名", "网址", "备注", "创建时间", "更新时间"};
        DefaultTableModel passwordTableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        
        JTable passwordTable = new JTable(passwordTableModel);
        passwordTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        passwordTable.setName("passwordTable");
        
        JScrollPane scrollPane = new JScrollPane(passwordTable);
        panel.add(scrollPane, BorderLayout.CENTER);

        JPanel generatorPanel = new JPanel(new BorderLayout());
        generatorPanel.setBorder(BorderFactory.createTitledBorder("密码生成器"));

        JPanel genConfigPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        
        genConfigPanel.add(new JLabel("长度:"));
        JSpinner lengthSpinner = new JSpinner(new SpinnerNumberModel(16, 4, 64, 1));
        lengthSpinner.setName("lengthSpinner");
        genConfigPanel.add(lengthSpinner);

        JCheckBox upperCheck = new JCheckBox("大写字母", true);
        JCheckBox lowerCheck = new JCheckBox("小写字母", true);
        JCheckBox numberCheck = new JCheckBox("数字", true);
        JCheckBox symbolCheck = new JCheckBox("特殊符号", false);
        upperCheck.setName("upperCheck");
        lowerCheck.setName("lowerCheck");
        numberCheck.setName("numberCheck");
        symbolCheck.setName("symbolCheck");
        
        genConfigPanel.add(upperCheck);
        genConfigPanel.add(lowerCheck);
        genConfigPanel.add(numberCheck);
        genConfigPanel.add(symbolCheck);

        JButton generateBtn = new JButton("生成密码");
        genConfigPanel.add(generateBtn);

        JButton copyGenBtn = new JButton("复制");
        genConfigPanel.add(copyGenBtn);

        generatorPanel.add(genConfigPanel, BorderLayout.NORTH);

        JTextField generatedField = new JTextField();
        generatedField.setFont(new Font("Consolas", Font.PLAIN, 16));
        generatedField.setEditable(false);
        generatedField.setName("generatedField");
        generatedField.setHorizontalAlignment(JTextField.CENTER);
        generatorPanel.add(generatedField, BorderLayout.CENTER);

        panel.add(generatorPanel, BorderLayout.SOUTH);

        loadPasswords(passwordTableModel);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                filterPasswords(passwordTableModel, searchField.getText());
            }
            @Override
            public void removeUpdate(DocumentEvent e) {
                filterPasswords(passwordTableModel, searchField.getText());
            }
            @Override
            public void changedUpdate(DocumentEvent e) {
                filterPasswords(passwordTableModel, searchField.getText());
            }
        });

        generateBtn.addActionListener(e -> {
            int length = (int) lengthSpinner.getValue();
            boolean upper = upperCheck.isSelected();
            boolean lower = lowerCheck.isSelected();
            boolean number = numberCheck.isSelected();
            boolean symbol = symbolCheck.isSelected();
            
            String password = LocalStorage.generatePassword(length, upper, lower, number, symbol);
            generatedField.setText(password);
        });

        copyGenBtn.addActionListener(e -> {
            String password = generatedField.getText();
            if (!password.isEmpty()) {
                LocalStorage.copyToClipboard(password);
                statusLabel.setText("已复制生成的密码到剪贴板");
            }
        });

        return panel;
    }

    private void showPasswordDialog(PasswordEntry existingEntry) {
        JDialog dialog = new JDialog((JFrame) SwingUtilities.getWindowAncestor(this), 
            existingEntry == null ? "新增密码" : "编辑密码", true);
        dialog.setSize(500, 450);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());

        JPanel contentPanel = new JPanel(new GridBagLayout());
        contentPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.gridheight = 1;
        gbc.weighty = 0;

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        contentPanel.add(new JLabel("标题*:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        JTextField titleField = new JTextField();
        if (existingEntry != null) titleField.setText(existingEntry.getTitle());
        contentPanel.add(titleField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0;
        contentPanel.add(new JLabel("用户名*:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        JTextField userField = new JTextField();
        if (existingEntry != null) userField.setText(existingEntry.getUsername());
        contentPanel.add(userField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.weightx = 0;
        contentPanel.add(new JLabel("密码*:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        JPanel passPanel = new JPanel(new BorderLayout(5, 0));
        JPasswordField passField = new JPasswordField();
        if (existingEntry != null) passField.setText(existingEntry.getPassword());
        passPanel.add(passField, BorderLayout.CENTER);
        
        JToggleButton showPassBtn = new JToggleButton("显示");
        showPassBtn.addActionListener(e -> {
            if (showPassBtn.isSelected()) {
                passField.setEchoChar((char) 0);
                showPassBtn.setText("隐藏");
            } else {
                passField.setEchoChar('●');
                showPassBtn.setText("显示");
            }
        });
        passPanel.add(showPassBtn, BorderLayout.EAST);
        contentPanel.add(passPanel, gbc);

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.weightx = 0;
        contentPanel.add(new JLabel("密码强度:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        JLabel strengthLabel = new JLabel("未检测");
        strengthLabel.setFont(new Font("微软雅黑", Font.BOLD, 12));
        contentPanel.add(strengthLabel, gbc);

        passField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateStrength();
            }
            @Override
            public void removeUpdate(DocumentEvent e) {
                updateStrength();
            }
            @Override
            public void changedUpdate(DocumentEvent e) {
                updateStrength();
            }
            
            private void updateStrength() {
                String password = new String(passField.getPassword());
                if (password.isEmpty()) {
                    strengthLabel.setText("未检测");
                    strengthLabel.setForeground(Color.GRAY);
                } else {
                    LocalStorage.PasswordStrengthResult result = LocalStorage.checkPasswordStrength(password);
                    String levelText = result.getLevel();
                    int score = result.getScore();
                    
                    String displayText = levelText + " (" + score + "/10)";
                    if (!result.getSuggestions().isEmpty()) {
                        displayText += " - " + result.getMessage();
                    }
                    
                    strengthLabel.setText(displayText);
                    
                    if (score <= 2) {
                        strengthLabel.setForeground(Color.RED);
                    } else if (score <= 4) {
                        strengthLabel.setForeground(Color.ORANGE);
                    } else if (score <= 6) {
                        strengthLabel.setForeground(new Color(255, 165, 0));
                    } else if (score <= 8) {
                        strengthLabel.setForeground(new Color(34, 139, 34));
                    } else {
                        strengthLabel.setForeground(new Color(0, 128, 0));
                    }
                }
            }
        });

        if (existingEntry != null && existingEntry.getPassword() != null && !existingEntry.getPassword().isEmpty()) {
            String password = existingEntry.getPassword();
            LocalStorage.PasswordStrengthResult result = LocalStorage.checkPasswordStrength(password);
            strengthLabel.setText(result.getLevel() + " (" + result.getScore() + "/10)");
            int score = result.getScore();
            if (score <= 2) {
                strengthLabel.setForeground(Color.RED);
            } else if (score <= 4) {
                strengthLabel.setForeground(Color.ORANGE);
            } else if (score <= 6) {
                strengthLabel.setForeground(new Color(255, 165, 0));
            } else if (score <= 8) {
                strengthLabel.setForeground(new Color(34, 139, 34));
            } else {
                strengthLabel.setForeground(new Color(0, 128, 0));
            }
        }

        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.weightx = 0;
        contentPanel.add(new JLabel("网址:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        JTextField urlField = new JTextField();
        if (existingEntry != null) urlField.setText(existingEntry.getUrl());
        contentPanel.add(urlField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.weightx = 0;
        contentPanel.add(new JLabel("备注:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.gridheight = 2;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1.0;
        JTextArea notesArea = new JTextArea(3, 20);
        notesArea.setLineWrap(true);
        notesArea.setWrapStyleWord(true);
        if (existingEntry != null) notesArea.setText(existingEntry.getNotes());
        JScrollPane notesScroll = new JScrollPane(notesArea);
        contentPanel.add(notesScroll, gbc);

        dialog.add(contentPanel, BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        JButton saveBtn = new JButton("保存");
        JButton cancelBtn = new JButton("取消");
        
        saveBtn.addActionListener(e -> {
            String title = titleField.getText().trim();
            String username = userField.getText().trim();
            String password = new String(passField.getPassword());
            
            if (title.isEmpty() || username.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "请填写必填字段（标题、用户名、密码）", 
                    "提示", JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            try {
                PasswordEntry entry;
                if (existingEntry == null) {
                    entry = new PasswordEntry();
                    entry.setTitle(title);
                    entry.setUsername(username);
                    entry.setPassword(password);
                    entry.setUrl(urlField.getText().trim());
                    entry.setNotes(notesArea.getText().trim());
                    LocalStorage.addPassword(entry);
                } else {
                    entry = existingEntry;
                    entry.setTitle(title);
                    entry.setUsername(username);
                    entry.setPassword(password);
                    entry.setUrl(urlField.getText().trim());
                    entry.setNotes(notesArea.getText().trim());
                    LocalStorage.updatePassword(entry);
                }
                
                refreshPasswordTable();
                dialog.dispose();
                statusLabel.setText(existingEntry == null ? "密码已添加" : "密码已更新");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, "保存失败: " + ex.getMessage(), 
                    "错误", JOptionPane.ERROR_MESSAGE);
            }
        });
        
        cancelBtn.addActionListener(e -> dialog.dispose());
        
        btnPanel.add(saveBtn);
        btnPanel.add(cancelBtn);
        dialog.add(btnPanel, BorderLayout.SOUTH);

        dialog.setVisible(true);
    }

    private void editSelectedPassword() {
        JTable passwordTable = findPasswordTable();
        if (passwordTable == null) return;
        
        int row = passwordTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "请先选择要编辑的密码", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        List<PasswordEntry> passwords = LocalStorage.loadPasswords();
        String searchText = getPasswordSearchText();
        
        if (!searchText.isEmpty()) {
            passwords = passwords.stream()
                .filter(p -> p.getTitle().toLowerCase().contains(searchText.toLowerCase())
                    || p.getUsername().toLowerCase().contains(searchText.toLowerCase())
                    || (p.getUrl() != null && p.getUrl().toLowerCase().contains(searchText.toLowerCase())))
                .collect(java.util.stream.Collectors.toList());
        }
        
        if (row < passwords.size()) {
            showPasswordDialog(passwords.get(row));
        }
    }

    private void deleteSelectedPassword() {
        JTable passwordTable = findPasswordTable();
        if (passwordTable == null) return;
        
        int row = passwordTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "请先选择要删除的密码", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        List<PasswordEntry> passwords = LocalStorage.loadPasswords();
        String searchText = getPasswordSearchText();
        
        if (!searchText.isEmpty()) {
            passwords = passwords.stream()
                .filter(p -> p.getTitle().toLowerCase().contains(searchText.toLowerCase())
                    || p.getUsername().toLowerCase().contains(searchText.toLowerCase())
                    || (p.getUrl() != null && p.getUrl().toLowerCase().contains(searchText.toLowerCase())))
                .collect(java.util.stream.Collectors.toList());
        }
        
        if (row < passwords.size()) {
            PasswordEntry entry = passwords.get(row);
            int result = JOptionPane.showConfirmDialog(this, 
                "确定要删除密码: " + entry.getTitle() + "?", "确认删除", 
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            
            if (result == JOptionPane.YES_OPTION) {
                try {
                    LocalStorage.deletePassword(entry.getId());
                    refreshPasswordTable();
                    statusLabel.setText("密码已删除");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "删除失败: " + ex.getMessage(), 
                        "错误", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }

    private void copySelectedUsername() {
        copySelectedField(0, "用户名");
    }

    private void copySelectedPassword() {
        copySelectedField(1, "密码");
    }

    private void copySelectedField(int fieldIndex, String fieldName) {
        JTable passwordTable = findPasswordTable();
        if (passwordTable == null) return;
        
        int row = passwordTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "请先选择密码记录", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        List<PasswordEntry> passwords = LocalStorage.loadPasswords();
        String searchText = getPasswordSearchText();
        
        if (!searchText.isEmpty()) {
            passwords = passwords.stream()
                .filter(p -> p.getTitle().toLowerCase().contains(searchText.toLowerCase())
                    || p.getUsername().toLowerCase().contains(searchText.toLowerCase())
                    || (p.getUrl() != null && p.getUrl().toLowerCase().contains(searchText.toLowerCase())))
                .collect(java.util.stream.Collectors.toList());
        }
        
        if (row < passwords.size()) {
            PasswordEntry entry = passwords.get(row);
            String value = fieldIndex == 0 ? entry.getUsername() : entry.getPassword();
            LocalStorage.copyToClipboard(value);
            statusLabel.setText("已复制" + fieldName + "到剪贴板");
        }
    }

    private JTable findPasswordTable() {
        for (int i = 0; i < tabbedPane.getTabCount(); i++) {
            Component comp = tabbedPane.getComponentAt(i);
            if (comp instanceof JPanel) {
                JTable table = (JTable) findComponentByName((JPanel) comp, "passwordTable");
                if (table != null) return table;
            }
        }
        return null;
    }

    private String getPasswordSearchText() {
        for (int i = 0; i < tabbedPane.getTabCount(); i++) {
            Component comp = tabbedPane.getComponentAt(i);
            if (comp instanceof JPanel) {
                JTextField field = (JTextField) findComponentByName((JPanel) comp, "passwordSearchField");
                if (field != null) return field.getText();
            }
        }
        return "";
    }

    private void loadPasswords(DefaultTableModel model) {
        List<PasswordEntry> passwords = LocalStorage.loadPasswords();
        model.setRowCount(0);
        
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        for (PasswordEntry entry : passwords) {
            model.addRow(new Object[]{
                entry.getTitle(),
                entry.getUsername(),
                entry.getUrl() == null ? "" : entry.getUrl(),
                entry.getNotes() == null ? "" : (entry.getNotes().length() > 20 ? entry.getNotes().substring(0, 20) + "..." : entry.getNotes()),
                sdf.format(new Date(entry.getCreatedAt())),
                sdf.format(new Date(entry.getUpdatedAt()))
            });
        }
    }

    private void filterPasswords(DefaultTableModel model, String keyword) {
        List<PasswordEntry> passwords = LocalStorage.loadPasswords();
        model.setRowCount(0);
        
        String search = keyword.toLowerCase();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        
        for (PasswordEntry entry : passwords) {
            if (search.isEmpty() 
                || entry.getTitle().toLowerCase().contains(search)
                || entry.getUsername().toLowerCase().contains(search)
                || (entry.getUrl() != null && entry.getUrl().toLowerCase().contains(search))
                || (entry.getNotes() != null && entry.getNotes().toLowerCase().contains(search))) {
                
                model.addRow(new Object[]{
                    entry.getTitle(),
                    entry.getUsername(),
                    entry.getUrl() == null ? "" : entry.getUrl(),
                    entry.getNotes() == null ? "" : (entry.getNotes().length() > 20 ? entry.getNotes().substring(0, 20) + "..." : entry.getNotes()),
                    sdf.format(new Date(entry.getCreatedAt())),
                    sdf.format(new Date(entry.getUpdatedAt()))
                });
            }
        }
    }

    private void refreshPasswordTable() {
        JTable table = findPasswordTable();
        if (table != null) {
            DefaultTableModel model = (DefaultTableModel) table.getModel();
            String searchText = getPasswordSearchText();
            if (searchText.isEmpty()) {
                loadPasswords(model);
            } else {
                filterPasswords(model, searchText);
            }
        }
    }

    private JPanel createNotesPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        
        JPanel toolbarPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        toolbarPanel.setBorder(BorderFactory.createEtchedBorder());

        JButton newBtn = new JButton("新建便签");
        newBtn.addActionListener(e -> createNewNote());
        toolbarPanel.add(newBtn);

        JButton saveBtn = new JButton("保存");
        saveBtn.addActionListener(e -> saveCurrentNote());
        toolbarPanel.add(saveBtn);

        JButton deleteBtn = new JButton("删除");
        deleteBtn.addActionListener(e -> deleteCurrentNote());
        toolbarPanel.add(deleteBtn);

        toolbarPanel.add(new JLabel("颜色:"));
        String[] colors = {"白色", "黄色", "蓝色", "绿色", "粉色"};
        JComboBox<String> colorComboBox = new JComboBox<>(colors);
        colorComboBox.setName("noteColorComboBox");
        colorComboBox.addActionListener(e -> changeNoteColor());
        toolbarPanel.add(colorComboBox);

        panel.add(toolbarPanel, BorderLayout.NORTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        
        JPanel listPanel = new JPanel(new BorderLayout());
        listPanel.setBorder(BorderFactory.createTitledBorder("便签列表"));
        
        DefaultListModel<String> noteListModel = new DefaultListModel<>();
        JList<String> noteList = new JList<>(noteListModel);
        noteList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        noteList.setName("noteList");
        noteList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int index = noteList.getSelectedIndex();
                if (index >= 0) {
                    showNoteDetail(index);
                }
            }
        });
        
        JScrollPane listScroll = new JScrollPane(noteList);
        listPanel.add(listScroll, BorderLayout.CENTER);
        
        splitPane.setLeftComponent(listPanel);

        JPanel detailPanel = new JPanel(new BorderLayout());
        detailPanel.setBorder(BorderFactory.createTitledBorder("便签内容"));
        
        JTextField titleField = new JTextField();
        titleField.setFont(new Font("Microsoft YaHei", Font.BOLD, 16));
        titleField.setName("noteTitleField");
        titleField.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        
        JTextArea contentArea = new JTextArea();
        contentArea.setFont(new Font("Microsoft YaHei", Font.PLAIN, 14));
        contentArea.setLineWrap(true);
        contentArea.setWrapStyleWord(true);
        contentArea.setName("noteContentArea");
        JScrollPane contentScroll = new JScrollPane(contentArea);
        
        detailPanel.add(titleField, BorderLayout.NORTH);
        detailPanel.add(contentScroll, BorderLayout.CENTER);
        
        splitPane.setRightComponent(detailPanel);
        splitPane.setDividerLocation(200);
        
        panel.add(splitPane, BorderLayout.CENTER);

        loadNotes();

        return panel;
    }

    private String currentNoteId = null;

    private void loadNotes() {
        JList<String> noteList = findNoteList();
        if (noteList == null) return;
        
        DefaultListModel<String> model = (DefaultListModel<String>) noteList.getModel();
        model.clear();
        
        List<NoteEntry> notes = LocalStorage.loadNotes();
        notes.sort((a, b) -> {
            if (a.isPinned() != b.isPinned()) {
                return b.isPinned() ? 1 : -1;
            }
            return Long.compare(b.getUpdatedAt(), a.getUpdatedAt());
        });
        
        for (NoteEntry note : notes) {
            String title = note.getTitle();
            if (title == null || title.isEmpty()) {
                title = note.getContent();
                if (title == null || title.isEmpty()) {
                    title = "无标题";
                } else if (title.length() > 30) {
                    title = title.substring(0, 30) + "...";
                }
            }
            String prefix = note.isPinned() ? "📌 " : "";
            model.addElement(prefix + title);
        }
    }

    private void createNewNote() {
        JTextField titleField = (JTextField) findComponentByName(this, "noteTitleField");
        JTextArea contentArea = (JTextArea) findComponentByName(this, "noteContentArea");
        
        if (titleField != null && contentArea != null) {
            titleField.setText("");
            contentArea.setText("");
            currentNoteId = null;
            
            JList<String> noteList = findNoteList();
            if (noteList != null) {
                noteList.clearSelection();
            }
        }
    }

    private void saveCurrentNote() {
        JTextField titleField = (JTextField) findComponentByName(this, "noteTitleField");
        JTextArea contentArea = (JTextArea) findComponentByName(this, "noteContentArea");
        
        if (titleField == null || contentArea == null) return;
        
        String title = titleField.getText().trim();
        String content = contentArea.getText().trim();
        
        if (title.isEmpty() && content.isEmpty()) {
            JOptionPane.showMessageDialog(this, "标题和内容不能同时为空", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        try {
            NoteEntry note;
            if (currentNoteId == null) {
                note = new NoteEntry();
                note.setTitle(title);
                note.setContent(content);
                LocalStorage.addNote(note);
                currentNoteId = note.getId();
            } else {
                List<NoteEntry> notes = LocalStorage.loadNotes();
                note = notes.stream()
                    .filter(n -> n.getId().equals(currentNoteId))
                    .findFirst()
                    .orElse(new NoteEntry());
                note.setTitle(title);
                note.setContent(content);
                LocalStorage.updateNote(note);
            }
            
            loadNotes();
            statusLabel.setText("便签已保存");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "保存失败: " + ex.getMessage(), 
                "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteCurrentNote() {
        if (currentNoteId == null) {
            JOptionPane.showMessageDialog(this, "请先选择要删除的便签", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        int result = JOptionPane.showConfirmDialog(this, 
            "确定要删除此便签？", "确认删除", 
            JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        
        if (result == JOptionPane.YES_OPTION) {
            try {
                LocalStorage.deleteNote(currentNoteId);
                createNewNote();
                loadNotes();
                statusLabel.setText("便签已删除");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "删除失败: " + ex.getMessage(), 
                    "错误", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void changeNoteColor() {
        JComboBox<String> colorBox = (JComboBox<String>) findComponentByName(this, "noteColorComboBox");
        if (colorBox == null || currentNoteId == null) return;
        
        String[] colorMap = {"WHITE", "YELLOW", "BLUE", "GREEN", "PINK"};
        int index = colorBox.getSelectedIndex();
        if (index >= 0 && index < colorMap.length) {
            String color = colorMap[index];
            List<NoteEntry> notes = LocalStorage.loadNotes();
            for (NoteEntry note : notes) {
                if (note.getId().equals(currentNoteId)) {
                    note.setColor(color);
                    try {
                        LocalStorage.updateNote(note);
                        statusLabel.setText("颜色已更新");
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                    break;
                }
            }
        }
    }

    private void showNoteDetail(int index) {
        List<NoteEntry> notes = LocalStorage.loadNotes();
        notes.sort((a, b) -> {
            if (a.isPinned() != b.isPinned()) {
                return b.isPinned() ? 1 : -1;
            }
            return Long.compare(b.getUpdatedAt(), a.getUpdatedAt());
        });
        
        if (index >= 0 && index < notes.size()) {
            NoteEntry note = notes.get(index);
            currentNoteId = note.getId();
            
            JTextField titleField = (JTextField) findComponentByName(this, "noteTitleField");
            JTextArea contentArea = (JTextArea) findComponentByName(this, "noteContentArea");
            JComboBox<String> colorBox = (JComboBox<String>) findComponentByName(this, "noteColorComboBox");
            
            if (titleField != null) titleField.setText(note.getTitle() == null ? "" : note.getTitle());
            if (contentArea != null) contentArea.setText(note.getContent() == null ? "" : note.getContent());
            
            if (colorBox != null) {
                String[] colorMap = {"WHITE", "YELLOW", "BLUE", "GREEN", "PINK"};
                for (int i = 0; i < colorMap.length; i++) {
                    if (colorMap[i].equals(note.getColor())) {
                        colorBox.setSelectedIndex(i);
                        break;
                    }
                }
            }
        }
    }

    private JList<String> findNoteList() {
        return (JList<String>) findComponentByName(this, "noteList");
    }

    private JPanel createClipboardPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        
        JPanel toolbarPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        toolbarPanel.setBorder(BorderFactory.createEtchedBorder());

        JButton refreshBtn = new JButton("刷新");
        refreshBtn.addActionListener(e -> loadClipboardHistory());
        toolbarPanel.add(refreshBtn);

        JButton captureBtn = new JButton("捕获剪贴板");
        captureBtn.addActionListener(e -> captureClipboard());
        toolbarPanel.add(captureBtn);

        JButton copyBtn = new JButton("复制到剪贴板");
        copyBtn.addActionListener(e -> copySelectedClipboard());
        toolbarPanel.add(copyBtn);

        JButton deleteBtn = new JButton("删除");
        deleteBtn.addActionListener(e -> deleteSelectedClipboard());
        toolbarPanel.add(deleteBtn);

        JButton clearBtn = new JButton("清空历史");
        clearBtn.addActionListener(e -> clearClipboardHistory());
        toolbarPanel.add(clearBtn);

        panel.add(toolbarPanel, BorderLayout.NORTH);

        DefaultListModel<String> clipboardListModel = new DefaultListModel<>();
        JList<String> clipboardList = new JList<>(clipboardListModel);
        clipboardList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        clipboardList.setName("clipboardList");
        clipboardList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showClipboardDetail();
            }
        });
        
        JScrollPane listScroll = new JScrollPane(clipboardList);
        listScroll.setBorder(BorderFactory.createTitledBorder("历史记录"));

        JTextArea detailArea = new JTextArea();
        detailArea.setEditable(false);
        detailArea.setFont(new Font("Microsoft YaHei", Font.PLAIN, 14));
        detailArea.setName("clipboardDetailArea");
        detailArea.setLineWrap(true);
        detailArea.setWrapStyleWord(true);
        JScrollPane detailScroll = new JScrollPane(detailArea);
        detailScroll.setBorder(BorderFactory.createTitledBorder("内容预览"));

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        splitPane.setTopComponent(listScroll);
        splitPane.setBottomComponent(detailScroll);
        splitPane.setDividerLocation(300);
        
        panel.add(splitPane, BorderLayout.CENTER);

        loadClipboardHistory();

        return panel;
    }

    private void loadClipboardHistory() {
        JList<String> clipboardList = findClipboardList();
        if (clipboardList == null) return;
        
        DefaultListModel<String> model = (DefaultListModel<String>) clipboardList.getModel();
        model.clear();
        
        List<ClipboardEntry> entries = LocalStorage.loadClipboardHistory();
        
        SimpleDateFormat sdf = new SimpleDateFormat("MM-dd HH:mm");
        for (int i = 0; i < entries.size(); i++) {
            ClipboardEntry entry = entries.get(i);
            String content = entry.getContent();
            if (content == null) content = "";
            
            String preview = content.replaceAll("\\s+", " ");
            if (preview.length() > 50) {
                preview = preview.substring(0, 50) + "...";
            }
            
            String time = sdf.format(new Date(entry.getCreatedAt()));
            String count = entry.getUseCount() > 0 ? " (使用" + entry.getUseCount() + "次)" : "";
            
            model.addElement("[" + time + "] " + preview + count);
        }
    }

    private void captureClipboard() {
        String content = LocalStorage.getFromClipboard();
        if (content == null || content.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "剪贴板当前为空", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        
        try {
            ClipboardEntry entry = new ClipboardEntry();
            entry.setContent(content);
            entry.setType("text");
            LocalStorage.addClipboardEntry(entry);
            
            loadClipboardHistory();
            statusLabel.setText("已捕获剪贴板内容");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "捕获失败: " + ex.getMessage(), 
                "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void copySelectedClipboard() {
        JList<String> clipboardList = findClipboardList();
        if (clipboardList == null) return;
        
        int index = clipboardList.getSelectedIndex();
        if (index < 0) {
            JOptionPane.showMessageDialog(this, "请先选择要复制的记录", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        List<ClipboardEntry> entries = LocalStorage.loadClipboardHistory();
        if (index < entries.size()) {
            ClipboardEntry entry = entries.get(index);
            LocalStorage.copyToClipboard(entry.getContent());
            
            try {
                entry.incrementUseCount();
                LocalStorage.saveClipboardHistory(entries);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
            
            statusLabel.setText("已复制到剪贴板");
        }
    }

    private void deleteSelectedClipboard() {
        JList<String> clipboardList = findClipboardList();
        if (clipboardList == null) return;
        
        int index = clipboardList.getSelectedIndex();
        if (index < 0) {
            JOptionPane.showMessageDialog(this, "请先选择要删除的记录", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        List<ClipboardEntry> entries = LocalStorage.loadClipboardHistory();
        if (index < entries.size()) {
            ClipboardEntry entry = entries.get(index);
            
            int result = JOptionPane.showConfirmDialog(this, 
                "确定要删除此记录？", "确认删除", 
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            
            if (result == JOptionPane.YES_OPTION) {
                try {
                    LocalStorage.deleteClipboardEntry(entry.getId());
                    loadClipboardHistory();
                    clearClipboardDetail();
                    statusLabel.setText("记录已删除");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "删除失败: " + ex.getMessage(), 
                        "错误", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }

    private void clearClipboardHistory() {
        int result = JOptionPane.showConfirmDialog(this, 
            "确定要清空所有剪贴板历史记录？此操作不可撤销。", "确认清空", 
            JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        
        if (result == JOptionPane.YES_OPTION) {
            try {
                LocalStorage.clearClipboardHistory();
                loadClipboardHistory();
                clearClipboardDetail();
                statusLabel.setText("剪贴板历史已清空");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "清空失败: " + ex.getMessage(), 
                    "错误", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showClipboardDetail() {
        JList<String> clipboardList = findClipboardList();
        JTextArea detailArea = (JTextArea) findComponentByName(this, "clipboardDetailArea");
        
        if (clipboardList == null || detailArea == null) return;
        
        int index = clipboardList.getSelectedIndex();
        if (index < 0) {
            detailArea.setText("");
            return;
        }
        
        List<ClipboardEntry> entries = LocalStorage.loadClipboardHistory();
        if (index < entries.size()) {
            ClipboardEntry entry = entries.get(index);
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            
            StringBuilder sb = new StringBuilder();
            sb.append("=== 记录信息 ===\n");
            sb.append("创建时间: ").append(sdf.format(new Date(entry.getCreatedAt()))).append("\n");
            sb.append("使用次数: ").append(entry.getUseCount()).append("\n");
            sb.append("内容类型: ").append(entry.getType() == null ? "text" : entry.getType()).append("\n");
            sb.append("\n=== 内容预览 ===\n\n");
            sb.append(entry.getContent());
            
            detailArea.setText(sb.toString());
            detailArea.setCaretPosition(0);
        }
    }

    private void clearClipboardDetail() {
        JTextArea detailArea = (JTextArea) findComponentByName(this, "clipboardDetailArea");
        if (detailArea != null) {
            detailArea.setText("");
        }
    }

    private JList<String> findClipboardList() {
        return (JList<String>) findComponentByName(this, "clipboardList");
    }

    private Component findComponentByName(Container container, String name) {
        for (Component comp : container.getComponents()) {
            if (name.equals(comp.getName())) {
                return comp;
            }
            if (comp instanceof Container) {
                Component found = findComponentByName((Container) comp, name);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
    
    private void backupData() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        chooser.setDialogTitle("选择备份保存位置");
        chooser.setSelectedFile(new File("datapocket_backup_" + System.currentTimeMillis() + ".zip"));
        
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            String savePath = chooser.getSelectedFile().getAbsolutePath();
            if (!savePath.toLowerCase().endsWith(".zip")) {
                savePath += ".zip";
            }
            
            try {
                LocalStorage.backupData(savePath);
                JOptionPane.showMessageDialog(this, "备份成功！\n保存位置: " + savePath, 
                    "成功", JOptionPane.INFORMATION_MESSAGE);
                statusLabel.setText("数据已备份: " + savePath);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "备份失败: " + ex.getMessage(), 
                    "错误", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void restoreData() {
        int option = JOptionPane.showConfirmDialog(this, 
            "恢复数据将覆盖当前所有数据，是否继续？\n\n建议先备份当前数据。",
            "确认恢复",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE);
        
        if (option != JOptionPane.YES_OPTION) {
            return;
        }
        
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        chooser.setDialogTitle("选择备份文件");
        chooser.setFileFilter(new javax.swing.filechooser.FileFilter() {
            @Override
            public boolean accept(File f) {
                if (f.isDirectory()) return true;
                return f.getName().toLowerCase().endsWith(".zip");
            }
            @Override
            public String getDescription() {
                return "备份文件 (*.zip)";
            }
        });
        
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            String backupPath = chooser.getSelectedFile().getAbsolutePath();
            
            try {
                LocalStorage.restoreData(backupPath);
                JOptionPane.showMessageDialog(this, "恢复成功！\n请重新启动程序。", 
                    "成功", JOptionPane.INFORMATION_MESSAGE);
                statusLabel.setText("数据已恢复，请重新启动程序");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "恢复失败: " + ex.getMessage(), 
                    "错误", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void changeMasterPassword() {
        JPanel panel = new JPanel(new GridLayout(4, 2, 10, 10));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));
        
        JPasswordField oldPassField = new JPasswordField();
        JPasswordField newPassField = new JPasswordField();
        JPasswordField confirmPassField = new JPasswordField();
        
        panel.add(new JLabel("当前密码:"));
        panel.add(oldPassField);
        panel.add(new JLabel("新密码:"));
        panel.add(newPassField);
        panel.add(new JLabel("确认新密码:"));
        panel.add(confirmPassField);
        
        int result = JOptionPane.showConfirmDialog(this, panel, "修改主密码", 
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        
        if (result == JOptionPane.OK_OPTION) {
            String oldPass = new String(oldPassField.getPassword());
            String newPass = new String(newPassField.getPassword());
            String confirmPass = new String(confirmPassField.getPassword());
            
            if (oldPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
                JOptionPane.showMessageDialog(this, "请填写所有字段", "提示", JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            if (newPass.length() < 6) {
                JOptionPane.showMessageDialog(this, "新密码长度至少6位", "提示", JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            if (!newPass.equals(confirmPass)) {
                JOptionPane.showMessageDialog(this, "两次输入的新密码不一致", "提示", JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            try {
                boolean success = LocalStorage.changeMasterPassword(oldPass, newPass);
                if (success) {
                    JOptionPane.showMessageDialog(this, "主密码修改成功！", "成功", JOptionPane.INFORMATION_MESSAGE);
                    statusLabel.setText("主密码已修改");
                } else {
                    JOptionPane.showMessageDialog(this, "当前密码错误", "错误", JOptionPane.ERROR_MESSAGE);
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "修改失败: " + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}