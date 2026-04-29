package com.datapocket;

import com.datapocket.utils.DataParser;
import com.datapocket.utils.DataParser.CSVData;
import com.datapocket.utils.DataParser.ExcelSheetInfo;
import com.datapocket.utils.DataParser.StatisticsResult;
import com.datapocket.utils.DataParser.TextData;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;

public class DataParserPanel extends JPanel {
    private CSVData currentCSVData;
    private TextData currentTextData;
    private JTabbedPane tabbedPane;
    private JLabel statusLabel;
    
    private JTable csvTable;
    private DefaultTableModel csvTableModel;
    private JTextArea textArea;

    public DataParserPanel() {
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(10, 10, 10, 10));
        
        initComponents();
    }

    private void initComponents() {
        JPanel toolbarPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        toolbarPanel.setBorder(BorderFactory.createEtchedBorder());

        JButton openFileBtn = new JButton("打开文件");
        openFileBtn.addActionListener(e -> openFile());
        toolbarPanel.add(openFileBtn);

        JButton refreshBtn = new JButton("刷新");
        refreshBtn.addActionListener(e -> refreshData());
        toolbarPanel.add(refreshBtn);

        add(toolbarPanel, BorderLayout.NORTH);

        tabbedPane = new JTabbedPane();
        
        JPanel dataViewPanel = createDataViewPanel();
        JPanel filterPanel = createFilterPanel();
        JPanel statsPanel = createStatsPanel();
        JPanel extractPanel = createExtractPanel();
        JPanel exportPanel = createExportPanel();
        
        tabbedPane.addTab("数据浏览", dataViewPanel);
        tabbedPane.addTab("数据筛选", filterPanel);
        tabbedPane.addTab("数据统计", statsPanel);
        tabbedPane.addTab("内容提取", extractPanel);
        tabbedPane.addTab("导出数据", exportPanel);
        
        add(tabbedPane, BorderLayout.CENTER);

        statusLabel = new JLabel("就绪 - 请打开CSV或文本文件");
        statusLabel.setBorder(new EmptyBorder(5, 10, 5, 10));
        add(statusLabel, BorderLayout.SOUTH);
    }

    private JPanel createDataViewPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        
        JPanel infoPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 5));
        infoPanel.setBorder(BorderFactory.createTitledBorder("文件信息"));
        infoPanel.add(new JLabel("文件名: -"));
        infoPanel.add(new JLabel("行数: 0"));
        infoPanel.add(new JLabel("列数: 0"));
        infoPanel.setName("infoPanel");
        panel.add(infoPanel, BorderLayout.NORTH);

        csvTableModel = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        csvTable = new JTable(csvTableModel);
        JScrollPane csvScrollPane = new JScrollPane(csvTable);
        
        textArea = new JTextArea();
        textArea.setEditable(false);
        textArea.setFont(new Font("Microsoft YaHei", Font.PLAIN, 14));
        JScrollPane textScrollPane = new JScrollPane(textArea);

        JPanel cardPanel = new JPanel(new CardLayout());
        cardPanel.add(csvScrollPane, "CSV");
        cardPanel.add(textScrollPane, "TEXT");
        cardPanel.setName("cardPanel");
        
        panel.add(cardPanel, BorderLayout.CENTER);
        
        return panel;
    }

    private JPanel createFilterPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        
        JPanel filterConfigPanel = new JPanel(new GridBagLayout());
        filterConfigPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createEtchedBorder(), "筛选条件", TitledBorder.LEFT, TitledBorder.TOP));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);

        gbc.gridx = 0;
        gbc.gridy = 0;
        filterConfigPanel.add(new JLabel("选择列:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        JComboBox<String> columnComboBox = new JComboBox<>();
        columnComboBox.setName("columnComboBox");
        filterConfigPanel.add(columnComboBox, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        filterConfigPanel.add(new JLabel("筛选类型:"), gbc);

        gbc.gridx = 1;
        JComboBox<String> filterTypeComboBox = new JComboBox<>(new String[]{
            "文本包含", "数值比较"
        });
        filterTypeComboBox.setName("filterTypeComboBox");
        filterConfigPanel.add(filterTypeComboBox, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        filterConfigPanel.add(new JLabel("关键词/值:"), gbc);

        gbc.gridx = 1;
        JTextField keywordField = new JTextField();
        keywordField.setName("keywordField");
        filterConfigPanel.add(keywordField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 3;
        filterConfigPanel.add(new JLabel("比较操作符:"), gbc);

        gbc.gridx = 1;
        JComboBox<String> operatorComboBox = new JComboBox<>(new String[]{
            "等于", "不等于", "大于", "大于等于", "小于", "小于等于"
        });
        operatorComboBox.setName("operatorComboBox");
        filterConfigPanel.add(operatorComboBox, gbc);

        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.gridwidth = 2;
        JPanel optionsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        JCheckBox caseSensitiveCheck = new JCheckBox("区分大小写");
        JCheckBox exactMatchCheck = new JCheckBox("完全匹配");
        optionsPanel.add(caseSensitiveCheck);
        optionsPanel.add(exactMatchCheck);
        caseSensitiveCheck.setName("caseSensitiveCheck");
        exactMatchCheck.setName("exactMatchCheck");
        filterConfigPanel.add(optionsPanel, gbc);

        panel.add(filterConfigPanel, BorderLayout.NORTH);

        JPanel filterBtnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton applyFilterBtn = new JButton("应用筛选");
        filterBtnPanel.add(applyFilterBtn);
        panel.add(filterBtnPanel, BorderLayout.SOUTH);

        DefaultTableModel filterResultModel = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable filterResultTable = new JTable(filterResultModel);
        filterResultTable.setName("filterResultTable");
        JScrollPane filterResultScrollPane = new JScrollPane(filterResultTable);
        panel.add(filterResultScrollPane, BorderLayout.CENTER);

        applyFilterBtn.addActionListener(e -> {
            if (currentCSVData == null) {
                JOptionPane.showMessageDialog(this, "请先打开CSV文件", "提示", JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            int columnIndex = columnComboBox.getSelectedIndex();
            if (columnIndex < 0) {
                JOptionPane.showMessageDialog(this, "请选择列", "提示", JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            String filterType = (String) filterTypeComboBox.getSelectedItem();
            List<List<String>> result;
            
            if ("文本包含".equals(filterType)) {
                String keyword = keywordField.getText();
                if (keyword.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "请输入关键词", "提示", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                
                boolean caseSensitive = caseSensitiveCheck.isSelected();
                boolean exactMatch = exactMatchCheck.isSelected();
                
                result = DataParser.filterByColumn(
                    currentCSVData, columnIndex, keyword, caseSensitive, exactMatch);
            } else {
                String valueStr = keywordField.getText();
                if (valueStr.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "请输入数值", "提示", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                
                try {
                    double value = Double.parseDouble(valueStr);
                    String operator = (String) operatorComboBox.getSelectedItem();
                    
                    result = DataParser.filterByCondition(
                        currentCSVData, columnIndex, operator, value);
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this, "请输入有效的数值", "错误", JOptionPane.ERROR_MESSAGE);
                    return;
                }
            }
            
            filterResultModel.setRowCount(0);
            filterResultModel.setColumnIdentifiers(currentCSVData.getHeaders().toArray());
            
            for (List<String> row : result) {
                filterResultModel.addRow(row.toArray());
            }
            
            statusLabel.setText("筛选完成 - 找到 " + result.size() + " 条记录");
        });
        
        return panel;
    }

    private JPanel createStatsPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        
        JPanel statsConfigPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        statsConfigPanel.setBorder(BorderFactory.createTitledBorder("统计设置"));
        
        statsConfigPanel.add(new JLabel("选择列:"));
        JComboBox<String> statsColumnComboBox = new JComboBox<>();
        statsColumnComboBox.setName("statsColumnComboBox");
        statsConfigPanel.add(statsColumnComboBox);
        
        JButton calculateStatsBtn = new JButton("计算统计");
        statsConfigPanel.add(calculateStatsBtn);
        
        panel.add(statsConfigPanel, BorderLayout.NORTH);

        JPanel statsResultPanel = new JPanel(new BorderLayout());
        statsResultPanel.setBorder(BorderFactory.createTitledBorder("统计结果"));
        
        JTextArea statsTextArea = new JTextArea();
        statsTextArea.setEditable(false);
        statsTextArea.setFont(new Font("Microsoft YaHei", Font.PLAIN, 14));
        statsTextArea.setName("statsTextArea");
        JScrollPane statsScrollPane = new JScrollPane(statsTextArea);
        statsResultPanel.add(statsScrollPane, BorderLayout.CENTER);
        
        panel.add(statsResultPanel, BorderLayout.CENTER);

        calculateStatsBtn.addActionListener(e -> {
            if (currentCSVData == null) {
                JOptionPane.showMessageDialog(this, "请先打开CSV文件", "提示", JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            int columnIndex = statsColumnComboBox.getSelectedIndex();
            if (columnIndex < 0) {
                JOptionPane.showMessageDialog(this, "请选择列", "提示", JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            StatisticsResult result = DataParser.calculateStatistics(currentCSVData, columnIndex);
            
            StringBuilder sb = new StringBuilder();
            sb.append("=== 列: ").append(result.getColumnName()).append(" ===\n\n");
            sb.append("总行数: ").append(result.getRowCount()).append("\n");
            sb.append("唯一值数: ").append(result.getUniqueCount()).append("\n");
            sb.append("空值数: ").append(result.getNullCount()).append("\n\n");
            
            if (result.isNumeric() && result.getRowCount() - result.getNullCount() > 0) {
                sb.append("=== 数值统计 ===\n");
                sb.append(String.format("最小值: %.4f\n", result.getMinValue()));
                sb.append(String.format("最大值: %.4f\n", result.getMaxValue()));
                sb.append(String.format("总和: %.4f\n", result.getSum()));
                sb.append(String.format("平均值: %.4f\n", result.getAverage()));
                sb.append("\n");
            }
            
            if (!result.getValueCounts().isEmpty()) {
                sb.append("=== 前10个高频值 ===\n");
                for (Map.Entry<String, Integer> entry : result.getValueCounts().entrySet()) {
                    sb.append(String.format("%s: %d 次\n", 
                        entry.getKey().length() > 50 ? entry.getKey().substring(0, 50) + "..." : entry.getKey(),
                        entry.getValue()));
                }
            }
            
            statsTextArea.setText(sb.toString());
            statusLabel.setText("统计计算完成");
        });
        
        return panel;
    }

    private JPanel createExtractPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        
        JPanel extractConfigPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        extractConfigPanel.setBorder(BorderFactory.createTitledBorder("提取设置"));
        
        extractConfigPanel.add(new JLabel("提取类型:"));
        JComboBox<String> extractTypeComboBox = new JComboBox<>(new String[]{
            "自定义正则", "邮箱地址", "手机号码", "网址链接"
        });
        extractTypeComboBox.setName("extractTypeComboBox");
        extractConfigPanel.add(extractTypeComboBox);
        
        JLabel regexLabel = new JLabel("正则表达式:");
        extractConfigPanel.add(regexLabel);
        
        JTextField regexField = new JTextField(20);
        regexField.setName("regexField");
        extractConfigPanel.add(regexField);
        
        JButton extractBtn = new JButton("开始提取");
        extractConfigPanel.add(extractBtn);
        
        JButton copyResultBtn = new JButton("复制结果");
        extractConfigPanel.add(copyResultBtn);
        
        panel.add(extractConfigPanel, BorderLayout.NORTH);

        JPanel extractResultPanel = new JPanel(new BorderLayout());
        extractResultPanel.setBorder(BorderFactory.createTitledBorder("提取结果"));
        
        JTextArea extractTextArea = new JTextArea();
        extractTextArea.setEditable(false);
        extractTextArea.setFont(new Font("Microsoft YaHei", Font.PLAIN, 14));
        extractTextArea.setName("extractTextArea");
        JScrollPane extractScrollPane = new JScrollPane(extractTextArea);
        extractResultPanel.add(extractScrollPane, BorderLayout.CENTER);
        
        panel.add(extractResultPanel, BorderLayout.CENTER);

        extractTypeComboBox.addActionListener(e -> {
            String type = (String) extractTypeComboBox.getSelectedItem();
            if ("自定义正则".equals(type)) {
                regexLabel.setVisible(true);
                regexField.setVisible(true);
                regexField.setEnabled(true);
            } else {
                regexLabel.setVisible(false);
                regexField.setVisible(false);
            }
        });

        extractBtn.addActionListener(e -> {
            if (currentTextData == null) {
                JOptionPane.showMessageDialog(this, "请先打开文本文件", "提示", JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            String type = (String) extractTypeComboBox.getSelectedItem();
            List<String> results;
            
            if ("自定义正则".equals(type)) {
                String regex = regexField.getText();
                if (regex.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "请输入正则表达式", "提示", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                results = DataParser.extractByRegex(currentTextData, regex);
            } else if ("邮箱地址".equals(type)) {
                results = DataParser.extractEmails(currentTextData);
            } else if ("手机号码".equals(type)) {
                results = DataParser.extractPhoneNumbers(currentTextData);
            } else {
                results = DataParser.extractURLs(currentTextData);
            }
            
            StringBuilder sb = new StringBuilder();
            sb.append("共提取到 ").append(results.size()).append(" 个结果:\n\n");
            for (int i = 0; i < results.size(); i++) {
                sb.append(i + 1).append(". ").append(results.get(i)).append("\n");
            }
            
            extractTextArea.setText(sb.toString());
            statusLabel.setText("提取完成 - 找到 " + results.size() + " 个结果");
        });

        copyResultBtn.addActionListener(e -> {
            String text = extractTextArea.getText();
            if (!text.isEmpty()) {
                java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
                    new java.awt.datatransfer.StringSelection(text), null);
                statusLabel.setText("已复制到剪贴板");
            }
        });
        
        return panel;
    }

    private JPanel createExportPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        
        JPanel exportConfigPanel = new JPanel(new GridBagLayout());
        exportConfigPanel.setBorder(BorderFactory.createTitledBorder("导出设置"));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);

        gbc.gridx = 0;
        gbc.gridy = 0;
        exportConfigPanel.add(new JLabel("导出格式:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        JComboBox<String> formatComboBox = new JComboBox<>(new String[]{
            "CSV文件", "Excel文件", "文本文件"
        });
        formatComboBox.setName("formatComboBox");
        exportConfigPanel.add(formatComboBox, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        exportConfigPanel.add(new JLabel("保存位置:"), gbc);

        gbc.gridx = 1;
        JTextField savePathField = new JTextField();
        savePathField.setName("savePathField");
        savePathField.setEditable(false);
        exportConfigPanel.add(savePathField, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0;
        JButton browseBtn = new JButton("浏览");
        browseBtn.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
            chooser.setDialogTitle("选择保存位置");
            
            String format = (String) formatComboBox.getSelectedItem();
            String extension = getExtensionFromFormat(format);
            chooser.setSelectedFile(new File("export" + extension));
            
            if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                String path = chooser.getSelectedFile().getAbsolutePath();
                if (!path.toLowerCase().endsWith(extension)) {
                    path += extension;
                }
                savePathField.setText(path);
            }
        });
        exportConfigPanel.add(browseBtn, gbc);

        panel.add(exportConfigPanel, BorderLayout.NORTH);

        JPanel exportBtnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton exportBtn = new JButton("开始导出");
        exportBtn.addActionListener(e -> {
            String savePath = savePathField.getText();
            if (savePath.isEmpty()) {
                JOptionPane.showMessageDialog(this, "请选择保存位置", "提示", JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            String format = (String) formatComboBox.getSelectedItem();
            
            try {
                if ("CSV文件".equals(format)) {
                    if (currentCSVData == null) {
                        JOptionPane.showMessageDialog(this, "没有可导出的表格数据", "提示", JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                    DataParser.exportToCSV(
                        currentCSVData.getHeaders(), 
                        currentCSVData.getRows(), 
                        savePath);
                } else if ("Excel文件".equals(format)) {
                    if (currentCSVData == null) {
                        JOptionPane.showMessageDialog(this, "没有可导出的表格数据", "提示", JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                    DataParser.exportToExcel(
                        currentCSVData.getHeaders(), 
                        currentCSVData.getRows(), 
                        savePath);
                } else {
                    if (currentTextData == null) {
                        JOptionPane.showMessageDialog(this, "没有可导出的文本数据", "提示", JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                    DataParser.exportToText(currentTextData.getLines(), savePath);
                }
                
                JOptionPane.showMessageDialog(this, "导出成功！\n保存位置: " + savePath, 
                    "成功", JOptionPane.INFORMATION_MESSAGE);
                statusLabel.setText("导出完成: " + savePath);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "导出失败: " + ex.getMessage(), 
                    "错误", JOptionPane.ERROR_MESSAGE);
            }
        });
        exportBtnPanel.add(exportBtn);
        panel.add(exportBtnPanel, BorderLayout.SOUTH);

        JPanel previewPanel = new JPanel(new BorderLayout());
        previewPanel.setBorder(BorderFactory.createTitledBorder("数据预览"));
        
        JTextArea previewTextArea = new JTextArea();
        previewTextArea.setEditable(false);
        previewTextArea.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
        previewTextArea.setName("previewTextArea");
        JScrollPane previewScrollPane = new JScrollPane(previewTextArea);
        previewPanel.add(previewScrollPane, BorderLayout.CENTER);
        
        panel.add(previewPanel, BorderLayout.CENTER);
        
        return panel;
    }

    private void openFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        chooser.setDialogTitle("选择数据文件");
        chooser.setFileFilter(new javax.swing.filechooser.FileFilter() {
            @Override
            public boolean accept(File f) {
                if (f.isDirectory()) return true;
                String name = f.getName().toLowerCase();
                return name.endsWith(".csv") || name.endsWith(".txt") || name.endsWith(".log")
                    || name.endsWith(".xlsx") || name.endsWith(".xls");
            }
            @Override
            public String getDescription() {
                return "数据文件 (*.csv, *.txt, *.log, *.xlsx, *.xls)";
            }
        });

        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            String filePath = chooser.getSelectedFile().getAbsolutePath();
            
            String fileName = new File(filePath).getName().toLowerCase();
            boolean isExcel = fileName.endsWith(".xlsx") || fileName.endsWith(".xls");
            
            if (isExcel) {
                loadExcelWithSheetSelection(filePath);
            } else {
                loadFile(filePath);
            }
        }
    }
    
    private void loadExcelWithSheetSelection(String filePath) {
        try {
            List<ExcelSheetInfo> sheets = DataParser.getExcelSheetNames(filePath);
            
            if (sheets.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Excel文件中没有工作表", "提示", JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            if (sheets.size() == 1) {
                loadExcelFile(filePath, 0);
            } else {
                String[] sheetNames = new String[sheets.size()];
                for (int i = 0; i < sheets.size(); i++) {
                    ExcelSheetInfo info = sheets.get(i);
                    sheetNames[i] = info.getSheetName() + " (" + info.getRowCount() + " 行, " + info.getColumnCount() + " 列)";
                }
                
                String selected = (String) JOptionPane.showInputDialog(
                    this,
                    "选择要加载的工作表:",
                    "选择工作表",
                    JOptionPane.PLAIN_MESSAGE,
                    null,
                    sheetNames,
                    sheetNames[0]
                );
                
                if (selected != null) {
                    for (int i = 0; i < sheets.size(); i++) {
                        if (selected.startsWith(sheets.get(i).getSheetName())) {
                            loadExcelFile(filePath, i);
                            break;
                        }
                    }
                }
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "读取Excel文件失败: " + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void loadExcelFile(String filePath, int sheetIndex) {
        statusLabel.setText("正在加载Excel文件...");
        
        SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                currentCSVData = DataParser.readExcel(filePath, sheetIndex);
                currentTextData = null;
                return null;
            }
            
            @Override
            protected void done() {
                try {
                    get();
                    updateUIAfterLoad();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DataParserPanel.this, 
                        "加载Excel文件失败: " + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
                    statusLabel.setText("加载失败");
                }
            }
        };
        worker.execute();
    }

    private void loadFile(String filePath) {
        statusLabel.setText("正在加载文件...");
        
        String fileName = new File(filePath).getName().toLowerCase();
        boolean isCSV = fileName.endsWith(".csv");
        
        SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                if (isCSV) {
                    char delimiter = DataParser.detectDelimiter(filePath);
                    currentCSVData = DataParser.readCSV(filePath, delimiter);
                    currentTextData = null;
                } else {
                    currentTextData = DataParser.readText(filePath);
                    currentCSVData = null;
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    updateUIAfterLoad();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DataParserPanel.this, 
                        "加载文件失败: " + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
                    statusLabel.setText("加载失败");
                }
            }
        };
        worker.execute();
    }

    private void updateUIAfterLoad() {
        JPanel dataViewPanel = (JPanel) tabbedPane.getComponentAt(0);
        
        JPanel infoPanel = (JPanel) dataViewPanel.getComponent(0);
        JPanel cardPanel = (JPanel) dataViewPanel.getComponent(1);
        CardLayout cardLayout = (CardLayout) cardPanel.getLayout();

        if (currentCSVData != null) {
            for (Component comp : infoPanel.getComponents()) {
                if (comp instanceof JLabel) {
                    JLabel label = (JLabel) comp;
                    if (label.getText().startsWith("文件名:")) {
                        label.setText("文件名: " + currentCSVData.getFileName());
                    } else if (label.getText().startsWith("行数:")) {
                        label.setText("行数: " + currentCSVData.getRowCount());
                    } else if (label.getText().startsWith("列数:")) {
                        label.setText("列数: " + currentCSVData.getColumnCount());
                    }
                }
            }

            csvTableModel.setRowCount(0);
            csvTableModel.setColumnIdentifiers(currentCSVData.getHeaders().toArray());
            
            int displayLimit = Math.min(1000, currentCSVData.getRowCount());
            for (int i = 0; i < displayLimit; i++) {
                csvTableModel.addRow(currentCSVData.getRows().get(i).toArray());
            }

            cardLayout.show(cardPanel, "CSV");
            
            updateComboBoxes(currentCSVData.getHeaders());
            
            statusLabel.setText("已加载: " + currentCSVData.getFileName() + 
                " (" + currentCSVData.getRowCount() + " 行, " + currentCSVData.getColumnCount() + " 列)");
            
        } else if (currentTextData != null) {
            for (Component comp : infoPanel.getComponents()) {
                if (comp instanceof JLabel) {
                    JLabel label = (JLabel) comp;
                    if (label.getText().startsWith("文件名:")) {
                        label.setText("文件名: " + currentTextData.getFileName());
                    } else if (label.getText().startsWith("行数:")) {
                        label.setText("行数: " + currentTextData.getLineCount());
                    } else if (label.getText().startsWith("列数:")) {
                        label.setText("字数: " + currentTextData.getWordCount() + 
                            ", 字符数: " + currentTextData.getCharCount());
                    }
                }
            }

            textArea.setText(String.join("\n", currentTextData.getLines()));
            textArea.setCaretPosition(0);
            
            cardLayout.show(cardPanel, "TEXT");
            
            clearComboBoxes();
            
            statusLabel.setText("已加载: " + currentTextData.getFileName() + 
                " (" + currentTextData.getLineCount() + " 行, " + currentTextData.getWordCount() + " 字)");
        }
    }

    private void updateComboBoxes(List<String> headers) {
        JPanel filterPanel = (JPanel) tabbedPane.getComponentAt(1);
        JComboBox<String> columnComboBox = (JComboBox<String>) findComponentByName(filterPanel, "columnComboBox");
        if (columnComboBox != null) {
            columnComboBox.removeAllItems();
            for (String header : headers) {
                columnComboBox.addItem(header);
            }
        }
        
        JPanel statsPanel = (JPanel) tabbedPane.getComponentAt(2);
        JComboBox<String> statsColumnComboBox = (JComboBox<String>) findComponentByName(statsPanel, "statsColumnComboBox");
        if (statsColumnComboBox != null) {
            statsColumnComboBox.removeAllItems();
            for (String header : headers) {
                statsColumnComboBox.addItem(header);
            }
        }
    }

    private void clearComboBoxes() {
        JPanel filterPanel = (JPanel) tabbedPane.getComponentAt(1);
        JComboBox<String> columnComboBox = (JComboBox<String>) findComponentByName(filterPanel, "columnComboBox");
        if (columnComboBox != null) {
            columnComboBox.removeAllItems();
        }
        
        JPanel statsPanel = (JPanel) tabbedPane.getComponentAt(2);
        JComboBox<String> statsColumnComboBox = (JComboBox<String>) findComponentByName(statsPanel, "statsColumnComboBox");
        if (statsColumnComboBox != null) {
            statsColumnComboBox.removeAllItems();
        }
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

    private void refreshData() {
        if (currentCSVData != null) {
            String filePath = currentCSVData.getFilePath();
            String fileName = new File(filePath).getName().toLowerCase();
            boolean isExcel = fileName.endsWith(".xlsx") || fileName.endsWith(".xls");
            
            if (isExcel) {
                loadExcelWithSheetSelection(filePath);
            } else {
                loadFile(filePath);
            }
        } else if (currentTextData != null) {
            loadFile(currentTextData.getFilePath());
        } else {
            JOptionPane.showMessageDialog(this, "没有已加载的文件", "提示", JOptionPane.WARNING_MESSAGE);
        }
    }
    
    private String getExtensionFromFormat(String format) {
        if ("CSV文件".equals(format)) {
            return ".csv";
        } else if ("Excel文件".equals(format)) {
            return ".xlsx";
        } else {
            return ".txt";
        }
    }
}
