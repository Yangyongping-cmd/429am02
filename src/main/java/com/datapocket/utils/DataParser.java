package com.datapocket.utils;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import java.util.stream.Collectors;

public class DataParser {
    
    public static class CSVData {
        private List<String> headers;
        private List<List<String>> rows;
        private String filePath;

        public CSVData(String filePath) {
            this.filePath = filePath;
            this.headers = new ArrayList<>();
            this.rows = new ArrayList<>();
        }

        public List<String> getHeaders() { return headers; }
        public List<List<String>> getRows() { return rows; }
        public String getFilePath() { return filePath; }
        public int getRowCount() { return rows.size(); }
        public int getColumnCount() { return headers.isEmpty() ? 0 : headers.size(); }
        
        public String getFileName() {
            File file = new File(filePath);
            return file.getName();
        }
    }

    public static class TextData {
        private List<String> lines;
        private String filePath;
        private int wordCount;
        private int charCount;

        public TextData(String filePath) {
            this.filePath = filePath;
            this.lines = new ArrayList<>();
        }

        public List<String> getLines() { return lines; }
        public String getFilePath() { return filePath; }
        public int getLineCount() { return lines.size(); }
        public int getWordCount() { return wordCount; }
        public int getCharCount() { return charCount; }
        
        public void calculateStats() {
            wordCount = 0;
            charCount = 0;
            for (String line : lines) {
                charCount += line.length();
                String[] words = line.split("\\s+");
                for (String word : words) {
                    if (!word.trim().isEmpty()) {
                        wordCount++;
                    }
                }
            }
        }
        
        public String getFileName() {
            File file = new File(filePath);
            return file.getName();
        }
    }

    public static class StatisticsResult {
        private String columnName;
        private int rowCount;
        private int uniqueCount;
        private int nullCount;
        private double minValue;
        private double maxValue;
        private double sum;
        private double average;
        private Map<String, Integer> valueCounts;
        private boolean isNumeric;

        public StatisticsResult() {
            this.valueCounts = new LinkedHashMap<>();
            this.isNumeric = true;
            this.minValue = Double.MAX_VALUE;
            this.maxValue = Double.MIN_VALUE;
            this.sum = 0;
        }

        public void setColumnName(String columnName) { this.columnName = columnName; }
        public String getColumnName() { return columnName; }
        public int getRowCount() { return rowCount; }
        public void setRowCount(int rowCount) { this.rowCount = rowCount; }
        public int getUniqueCount() { return uniqueCount; }
        public void setUniqueCount(int uniqueCount) { this.uniqueCount = uniqueCount; }
        public int getNullCount() { return nullCount; }
        public void setNullCount(int nullCount) { this.nullCount = nullCount; }
        public double getMinValue() { return minValue; }
        public void setMinValue(double minValue) { this.minValue = minValue; }
        public double getMaxValue() { return maxValue; }
        public void setMaxValue(double maxValue) { this.maxValue = maxValue; }
        public double getSum() { return sum; }
        public void setSum(double sum) { this.sum = sum; }
        public double getAverage() { return average; }
        public void setAverage(double average) { this.average = average; }
        public Map<String, Integer> getValueCounts() { return valueCounts; }
        public boolean isNumeric() { return isNumeric; }
        public void setNumeric(boolean numeric) { isNumeric = numeric; }
    }

    public static CSVData readCSV(String filePath) throws IOException {
        return readCSV(filePath, ',');
    }

    public static CSVData readCSV(String filePath, char delimiter) throws IOException {
        CSVData data = new CSVData(filePath);
        List<String> lines = Files.readAllLines(Paths.get(filePath), StandardCharsets.UTF_8);
        
        if (lines.isEmpty()) {
            return data;
        }

        String firstLine = lines.get(0).trim();
        if (firstLine.startsWith("\uFEFF")) {
            firstLine = firstLine.substring(1);
        }

        data.headers = parseCSVLine(firstLine, delimiter);

        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (!line.isEmpty()) {
                List<String> row = parseCSVLine(line, delimiter);
                while (row.size() < data.headers.size()) {
                    row.add("");
                }
                data.rows.add(row);
            }
        }

        return data;
    }

    private static List<String> parseCSVLine(String line, char delimiter) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == delimiter && !inQuotes) {
                result.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        
        result.add(current.toString().trim());
        return result;
    }

    public static TextData readText(String filePath) throws IOException {
        TextData data = new TextData(filePath);
        List<String> lines = Files.readAllLines(Paths.get(filePath), StandardCharsets.UTF_8);
        
        for (String line : lines) {
            if (line.startsWith("\uFEFF")) {
                line = line.substring(1);
            }
            data.getLines().add(line);
        }
        
        data.calculateStats();
        return data;
    }

    public static List<List<String>> filterByColumn(CSVData data, int columnIndex, 
            String keyword, boolean caseSensitive, boolean exactMatch) {
        List<List<String>> result = new ArrayList<>();
        
        if (columnIndex < 0 || columnIndex >= data.getColumnCount()) {
            return result;
        }
        
        String searchKeyword = caseSensitive ? keyword : keyword.toLowerCase();
        
        for (List<String> row : data.getRows()) {
            if (columnIndex < row.size()) {
                String cellValue = row.get(columnIndex);
                String compareValue = caseSensitive ? cellValue : cellValue.toLowerCase();
                
                boolean match;
                if (exactMatch) {
                    match = compareValue.equals(searchKeyword);
                } else {
                    match = compareValue.contains(searchKeyword);
                }
                
                if (match) {
                    result.add(new ArrayList<>(row));
                }
            }
        }
        
        return result;
    }

    public static List<List<String>> filterByCondition(CSVData data, int columnIndex, 
            String operator, double value) {
        List<List<String>> result = new ArrayList<>();
        
        if (columnIndex < 0 || columnIndex >= data.getColumnCount()) {
            return result;
        }
        
        for (List<String> row : data.getRows()) {
            if (columnIndex < row.size()) {
                try {
                    double cellValue = Double.parseDouble(row.get(columnIndex).trim());
                    boolean match = false;
                    
                    switch (operator) {
                        case "等于":
                            match = Math.abs(cellValue - value) < 0.0001;
                            break;
                        case "不等于":
                            match = Math.abs(cellValue - value) >= 0.0001;
                            break;
                        case "大于":
                            match = cellValue > value;
                            break;
                        case "大于等于":
                            match = cellValue >= value;
                            break;
                        case "小于":
                            match = cellValue < value;
                            break;
                        case "小于等于":
                            match = cellValue <= value;
                            break;
                    }
                    
                    if (match) {
                        result.add(new ArrayList<>(row));
                    }
                } catch (NumberFormatException e) {
                }
            }
        }
        
        return result;
    }

    public static StatisticsResult calculateStatistics(CSVData data, int columnIndex) {
        StatisticsResult result = new StatisticsResult();
        
        if (columnIndex < 0 || columnIndex >= data.getColumnCount()) {
            return result;
        }
        
        result.setColumnName(data.getHeaders().get(columnIndex));
        result.setRowCount(data.getRowCount());
        
        Set<String> uniqueValues = new HashSet<>();
        int numericCount = 0;
        
        for (List<String> row : data.getRows()) {
            if (columnIndex >= row.size()) {
                result.setNullCount(result.getNullCount() + 1);
                continue;
            }
            
            String value = row.get(columnIndex).trim();
            if (value.isEmpty()) {
                result.setNullCount(result.getNullCount() + 1);
                continue;
            }
            
            uniqueValues.add(value);
            result.getValueCounts().merge(value, 1, Integer::sum);
            
            try {
                double numValue = Double.parseDouble(value);
                result.setSum(result.getSum() + numValue);
                result.setMinValue(Math.min(result.getMinValue(), numValue));
                result.setMaxValue(Math.max(result.getMaxValue(), numValue));
                numericCount++;
            } catch (NumberFormatException e) {
                result.setNumeric(false);
            }
        }
        
        result.setUniqueCount(uniqueValues.size());
        
        if (result.isNumeric() && numericCount > 0) {
            result.setAverage(result.getSum() / numericCount);
        }
        
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(result.getValueCounts().entrySet());
        sorted.sort((a, b) -> b.getValue().compareTo(a.getValue()));
        
        LinkedHashMap<String, Integer> sortedMap = new LinkedHashMap<>();
        int count = 0;
        for (Map.Entry<String, Integer> entry : sorted) {
            if (count < 10) {
                sortedMap.put(entry.getKey(), entry.getValue());
                count++;
            } else {
                break;
            }
        }
        result.getValueCounts().clear();
        result.getValueCounts().putAll(sortedMap);
        
        return result;
    }

    public static List<String> extractByRegex(TextData data, String regex) {
        List<String> results = new ArrayList<>();
        Pattern pattern = Pattern.compile(regex);
        
        for (String line : data.getLines()) {
            Matcher matcher = pattern.matcher(line);
            while (matcher.find()) {
                results.add(matcher.group());
            }
        }
        
        return results;
    }

    public static List<String> extractEmails(TextData data) {
        return extractByRegex(data, "[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");
    }

    public static List<String> extractPhoneNumbers(TextData data) {
        List<String> results = new ArrayList<>();
        
        results.addAll(extractByRegex(data, "1[3-9]\\d{9}"));
        results.addAll(extractByRegex(data, "\\d{3,4}-\\d{7,8}"));
        
        return results;
    }

    public static List<String> extractURLs(TextData data) {
        return extractByRegex(data, "https?://[\\w./%?&=#-]+");
    }

    public static void exportToCSV(List<String> headers, List<List<String>> rows, 
            String filePath) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(
                Paths.get(filePath), StandardCharsets.UTF_8)) {
            
            writer.write('\uFEFF');
            
            if (headers != null && !headers.isEmpty()) {
                writer.write(formatCSVLine(headers));
                writer.newLine();
            }
            
            for (List<String> row : rows) {
                writer.write(formatCSVLine(row));
                writer.newLine();
            }
        }
    }

    public static void exportToText(List<String> lines, String filePath) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(
                Paths.get(filePath), StandardCharsets.UTF_8)) {
            
            writer.write('\uFEFF');
            
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        }
    }

    private static String formatCSVLine(List<String> values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            
            String value = values.get(i);
            if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
                sb.append('"');
                sb.append(value.replace("\"", "\"\""));
                sb.append('"');
            } else {
                sb.append(value);
            }
        }
        return sb.toString();
    }

    public static char detectDelimiter(String filePath) throws IOException {
        List<String> lines = Files.readAllLines(Paths.get(filePath), StandardCharsets.UTF_8);
        
        if (lines.isEmpty()) {
            return ',';
        }
        
        String firstLine = lines.get(0);
        
        char[] delimiters = {',', '\t', ';', '|'};
        int[] counts = new int[delimiters.length];
        
        for (int i = 0; i < delimiters.length; i++) {
            counts[i] = countOccurrences(firstLine, delimiters[i]);
        }
        
        int maxIndex = 0;
        int maxCount = 0;
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] > maxCount) {
                maxCount = counts[i];
                maxIndex = i;
            }
        }
        
        return maxCount > 0 ? delimiters[maxIndex] : ',';
    }

    private static int countOccurrences(String str, char c) {
        int count = 0;
        for (int i = 0; i < str.length(); i++) {
            if (str.charAt(i) == c) {
                count++;
            }
        }
        return count;
    }
}
