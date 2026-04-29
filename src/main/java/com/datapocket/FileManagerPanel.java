package com.datapocket;

import com.datapocket.utils.FileManager;
import com.datapocket.utils.FileManager.DuplicateFileGroup;
import com.datapocket.utils.FileManager.FileInfo;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.util.List;

public class FileManagerPanel extends JPanel {
    private String currentDirectory;
    private List<FileInfo> currentFiles;
    private JTable fileTable;
    private DefaultTableModel tableModel;
    private JComboBox<String> typeComboBox;
    private JComboBox<String> extensionComboBox;
    private JTextField searchField;
    private JLabel statusLabel;
    private JTabbedPane tabbedPane;

    public FileManagerPanel() {
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(10, 10, 10, 10));
        
        initComponents();
    }

    private void initComponents() {
        JPanel toolbarPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        toolbarPanel.setBorder(BorderFactory.createEtchedBorder());

        JButton selectDirBtn = new JButton("选择目录");
        selectDirBtn.addActionListener(e -> selectDirectory());
        toolbarPanel.add(selectDirBtn);

        JButton refreshBtn = new JButton("刷新");
        refreshBtn.addActionListener(e -> refreshDirectory());
        toolbarPanel.add(refreshBtn);

        toolbarPanel.add(new JLabel("类型筛选:"));
        typeComboBox = new JComboBox<>(new String[]{
            "所有类型", "图片", "视频", "音频", "文档", "压缩包", "代码文件", "可执行文件", "其他"
        });
        typeComboBox.addActionListener(e -> applyFilters());
        toolbarPanel.add(typeComboBox);

        toolbarPanel.add(new JLabel("后缀筛选:"));
        extensionComboBox = new JComboBox<>(new String[]{"所有"});
        extensionComboBox.addActionListener(e -> applyFilters());
        toolbarPanel.add(extensionComboBox);

        toolbarPanel.add(new JLabel("搜索:"));
        searchField = new JTextField(15);
        searchField.addActionListener(e -> applyFilters());
        toolbarPanel.add(searchField);

        add(toolbarPanel, BorderLayout.NORTH);

        tabbedPane = new JTabbedPane();
        
        JPanel fileBrowsePanel = createFileBrowsePanel();
        JPanel duplicatePanel = createDuplicatePanel();
        JPanel compressPanel = createCompressPanel();
        
        tabbedPane.addTab("文件浏览", fileBrowsePanel);
        tabbedPane.addTab("重复文件检测", duplicatePanel);
        tabbedPane.addTab("压缩/解压", compressPanel);
        
        add(tabbedPane, BorderLayout.CENTER);

        statusLabel = new JLabel("就绪 - 请选择目录开始");
        statusLabel.setBorder(new EmptyBorder(5, 10, 5, 10));
        add(statusLabel, BorderLayout.SOUTH);
    }

    private JPanel createFileBrowsePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        
        tableModel = new DefaultTableModel(
            new Object[]{"文件名", "类型", "大小", "路径"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        
        fileTable = new JTable(tableModel);
        fileTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        fileTable.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        
        JScrollPane scrollPane = new JScrollPane(fileTable);
        panel.add(scrollPane, BorderLayout.CENTER);

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        actionPanel.setBorder(BorderFactory.createTitledBorder("操作"));

        JButton openBtn = new JButton("打开文件");
        openBtn.addActionListener(e -> openSelectedFile());
        actionPanel.add(openBtn);

        JButton openDirBtn = new JButton("打开所在目录");
        openDirBtn.addActionListener(e -> openSelectedDirectory());
        actionPanel.add(openDirBtn);

        JButton deleteBtn = new JButton("删除文件");
        deleteBtn.addActionListener(e -> deleteSelectedFile());
        actionPanel.add(deleteBtn);

        panel.add(actionPanel, BorderLayout.SOUTH);
        
        return panel;
    }

    private JPanel createDuplicatePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        
        JButton scanBtn = new JButton("扫描重复文件");
        scanBtn.addActionListener(e -> scanDuplicates());
        topPanel.add(scanBtn);

        panel.add(topPanel, BorderLayout.NORTH);

        DefaultTableModel dupModel = new DefaultTableModel(
            new Object[]{"文件组", "文件名", "大小", "路径"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        
        JTable dupTable = new JTable(dupModel);
        JScrollPane dupScrollPane = new JScrollPane(dupTable);
        panel.add(dupScrollPane, BorderLayout.CENTER);

        JPanel dupActionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        
        JButton openDupDirBtn = new JButton("打开所在目录");
        openDupDirBtn.addActionListener(e -> {
            int row = dupTable.getSelectedRow();
            if (row >= 0) {
                String path = (String) dupModel.getValueAt(row, 3);
                openContainingDirectory(path);
            }
        });
        dupActionPanel.add(openDupDirBtn);

        panel.add(dupActionPanel, BorderLayout.SOUTH);

        scanBtn.addActionListener(e -> {
            SwingWorker<List<DuplicateFileGroup>, Void> worker = new SwingWorker<List<DuplicateFileGroup>, Void>() {
                @Override
                protected List<DuplicateFileGroup> doInBackground() throws Exception {
                    if (currentDirectory == null || currentDirectory.isEmpty()) {
                        throw new Exception("请先选择目录");
                    }
                    return FileManager.findDuplicateFiles(currentDirectory);
                }

                @Override
                protected void done() {
                    try {
                        List<DuplicateFileGroup> duplicates = get();
                        dupModel.setRowCount(0);
                        
                        for (int i = 0; i < duplicates.size(); i++) {
                            DuplicateFileGroup group = duplicates.get(i);
                            for (FileInfo file : group.getFiles()) {
                                dupModel.addRow(new Object[]{
                                    "组 " + (i + 1) + " (共" + group.getCount() + "个)",
                                    file.getName(),
                                    file.getSizeFormatted(),
                                    file.getPath()
                                });
                            }
                        }
                        
                        statusLabel.setText("扫描完成 - 找到 " + duplicates.size() + " 组重复文件");
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(FileManagerPanel.this, 
                            "扫描失败: " + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };
            worker.execute();
        });
        
        return panel;
    }

    private JPanel createCompressPanel() {
        JPanel panel = new JPanel(new GridLayout(2, 1, 10, 10));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel compressPanel = new JPanel(new BorderLayout());
        compressPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createEtchedBorder(), "压缩文件", TitledBorder.LEFT, TitledBorder.TOP));

        JPanel compressContent = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        compressContent.add(new JLabel("源文件:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        JTextField sourceCompressField = new JTextField();
        sourceCompressField.setEditable(false);
        compressContent.add(sourceCompressField, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0;
        JButton browseCompressBtn = new JButton("浏览");
        browseCompressBtn.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser(currentDirectory);
            chooser.setFileSelectionMode(JFileChooser.FILES_AND_DIRECTORIES);
            chooser.setMultiSelectionEnabled(true);
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                File[] files = chooser.getSelectedFiles();
                StringBuilder sb = new StringBuilder();
                for (File f : files) {
                    sb.append(f.getAbsolutePath()).append(";");
                }
                sourceCompressField.setText(sb.toString());
            }
        });
        compressContent.add(browseCompressBtn, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        compressContent.add(new JLabel("保存位置:"), gbc);

        gbc.gridx = 1;
        JTextField destCompressField = new JTextField();
        destCompressField.setEditable(false);
        compressContent.add(destCompressField, gbc);

        gbc.gridx = 2;
        JButton saveCompressBtn = new JButton("保存");
        saveCompressBtn.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser(currentDirectory);
            chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
            chooser.setDialogTitle("保存压缩文件");
            chooser.setSelectedFile(new File("archive.zip"));
            if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                String path = chooser.getSelectedFile().getAbsolutePath();
                if (!path.toLowerCase().endsWith(".zip")) {
                    path += ".zip";
                }
                destCompressField.setText(path);
            }
        });
        compressContent.add(saveCompressBtn, gbc);

        compressPanel.add(compressContent, BorderLayout.CENTER);

        JPanel compressBtnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton compressBtn = new JButton("开始压缩");
        compressBtn.addActionListener(e -> {
            String sources = sourceCompressField.getText();
            String dest = destCompressField.getText();
            
            if (sources.isEmpty() || dest.isEmpty()) {
                JOptionPane.showMessageDialog(this, "请选择源文件和保存位置", "提示", JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            List<String> sourcePaths = java.util.Arrays.asList(sources.split(";"));
            sourcePaths.removeIf(String::isEmpty);
            
            SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() throws Exception {
                    FileManager.compressToZip(sourcePaths, dest);
                    return null;
                }

                @Override
                protected void done() {
                    try {
                        get();
                        JOptionPane.showMessageDialog(FileManagerPanel.this, "压缩完成！", "成功", JOptionPane.INFORMATION_MESSAGE);
                        statusLabel.setText("压缩完成: " + dest);
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(FileManagerPanel.this, 
                            "压缩失败: " + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };
            worker.execute();
        });
        compressBtnPanel.add(compressBtn);
        compressPanel.add(compressBtnPanel, BorderLayout.SOUTH);

        JPanel extractPanel = new JPanel(new BorderLayout());
        extractPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createEtchedBorder(), "解压文件", TitledBorder.LEFT, TitledBorder.TOP));

        JPanel extractContent = new JPanel(new GridBagLayout());

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        extractContent.add(new JLabel("压缩文件:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        JTextField sourceExtractField = new JTextField();
        sourceExtractField.setEditable(false);
        extractContent.add(sourceExtractField, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0;
        JButton browseExtractBtn = new JButton("浏览");
        browseExtractBtn.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser(currentDirectory);
            chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
            chooser.setFileFilter(new javax.swing.filechooser.FileFilter() {
                @Override
                public boolean accept(File f) {
                    return f.isDirectory() || f.getName().toLowerCase().endsWith(".zip");
                }
                @Override
                public String getDescription() {
                    return "ZIP压缩文件 (*.zip)";
                }
            });
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                sourceExtractField.setText(chooser.getSelectedFile().getAbsolutePath());
            }
        });
        extractContent.add(browseExtractBtn, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        extractContent.add(new JLabel("解压到:"), gbc);

        gbc.gridx = 1;
        JTextField destExtractField = new JTextField();
        destExtractField.setEditable(false);
        extractContent.add(destExtractField, gbc);

        gbc.gridx = 2;
        JButton browseDestExtractBtn = new JButton("浏览");
        browseDestExtractBtn.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser(currentDirectory);
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                destExtractField.setText(chooser.getSelectedFile().getAbsolutePath());
            }
        });
        extractContent.add(browseDestExtractBtn, gbc);

        extractPanel.add(extractContent, BorderLayout.CENTER);

        JPanel extractBtnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton extractBtn = new JButton("开始解压");
        extractBtn.addActionListener(e -> {
            String source = sourceExtractField.getText();
            String dest = destExtractField.getText();
            
            if (source.isEmpty() || dest.isEmpty()) {
                JOptionPane.showMessageDialog(this, "请选择压缩文件和解压目录", "提示", JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() throws Exception {
                    FileManager.extractZip(source, dest);
                    return null;
                }

                @Override
                protected void done() {
                    try {
                        get();
                        JOptionPane.showMessageDialog(FileManagerPanel.this, "解压完成！", "成功", JOptionPane.INFORMATION_MESSAGE);
                        statusLabel.setText("解压完成到: " + dest);
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(FileManagerPanel.this, 
                            "解压失败: " + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };
            worker.execute();
        });
        extractBtnPanel.add(extractBtn);
        extractPanel.add(extractBtnPanel, BorderLayout.SOUTH);

        panel.add(compressPanel);
        panel.add(extractPanel);

        return panel;
    }

    private void selectDirectory() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setDialogTitle("选择文件夹");
        
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            currentDirectory = chooser.getSelectedFile().getAbsolutePath();
            loadFiles();
        }
    }

    private void refreshDirectory() {
        if (currentDirectory != null && !currentDirectory.isEmpty()) {
            loadFiles();
        } else {
            JOptionPane.showMessageDialog(this, "请先选择目录", "提示", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void loadFiles() {
        statusLabel.setText("正在加载文件...");
        
        SwingWorker<List<FileInfo>, Void> worker = new SwingWorker<List<FileInfo>, Void>() {
            @Override
            protected List<FileInfo> doInBackground() throws Exception {
                return FileManager.traverseDirectory(currentDirectory);
            }

            @Override
            protected void done() {
                try {
                    currentFiles = get();
                    updateExtensionComboBox();
                    applyFilters();
                    statusLabel.setText("已加载 " + currentFiles.size() + " 个文件 - " + currentDirectory);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(FileManagerPanel.this, 
                        "加载文件失败: " + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
                    statusLabel.setText("加载失败");
                }
            }
        };
        worker.execute();
    }

    private void updateExtensionComboBox() {
        java.util.Set<String> extensions = new java.util.HashSet<>();
        for (FileInfo file : currentFiles) {
            if (!file.getExtension().isEmpty()) {
                extensions.add(file.getExtension().toLowerCase());
            }
        }
        
        extensionComboBox.removeAllItems();
        extensionComboBox.addItem("所有");
        for (String ext : extensions) {
            extensionComboBox.addItem(ext);
        }
    }

    private void applyFilters() {
        if (currentFiles == null) return;
        
        String typeFilter = (String) typeComboBox.getSelectedItem();
        String extFilter = (String) extensionComboBox.getSelectedItem();
        String searchText = searchField.getText().toLowerCase();
        
        tableModel.setRowCount(0);
        int count = 0;
        
        for (FileInfo file : currentFiles) {
            boolean typeMatch = "所有类型".equals(typeFilter) || file.getType().equals(typeFilter);
            boolean extMatch = "所有".equals(extFilter) || extFilter == null || 
                file.getExtension().equalsIgnoreCase(extFilter);
            boolean searchMatch = searchText.isEmpty() || 
                file.getName().toLowerCase().contains(searchText);
            
            if (typeMatch && extMatch && searchMatch) {
                tableModel.addRow(new Object[]{
                    file.getName(),
                    file.getType(),
                    file.getSizeFormatted(),
                    file.getPath()
                });
                count++;
            }
        }
        
        statusLabel.setText("显示 " + count + " 个文件");
    }

    private void openSelectedFile() {
        int row = fileTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "请先选择文件", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        String path = (String) tableModel.getValueAt(row, 3);
        try {
            Desktop.getDesktop().open(new File(path));
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "无法打开文件: " + ex.getMessage(), 
                "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openSelectedDirectory() {
        int row = fileTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "请先选择文件", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        String path = (String) tableModel.getValueAt(row, 3);
        openContainingDirectory(path);
    }

    private void openContainingDirectory(String path) {
        try {
            File file = new File(path);
            if (file.exists()) {
                if (file.isDirectory()) {
                    Desktop.getDesktop().open(file);
                } else {
                    Desktop.getDesktop().open(file.getParentFile());
                }
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "无法打开目录: " + ex.getMessage(), 
                "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteSelectedFile() {
        int row = fileTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "请先选择文件", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        String path = (String) tableModel.getValueAt(row, 3);
        String name = (String) tableModel.getValueAt(row, 0);
        
        int result = JOptionPane.showConfirmDialog(this, 
            "确定要删除文件: " + name + "?", "确认删除", 
            JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        
        if (result == JOptionPane.YES_OPTION) {
            try {
                FileManager.deleteFile(path);
                refreshDirectory();
                statusLabel.setText("已删除: " + name);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "删除失败: " + ex.getMessage(), 
                    "错误", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void scanDuplicates() {
        if (currentDirectory == null || currentDirectory.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请先选择目录", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        int currentIndex = tabbedPane.indexOfTab("重复文件检测");
        if (currentIndex >= 0) {
            tabbedPane.setSelectedIndex(currentIndex);
        }
    }
}
