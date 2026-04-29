package com.datapocket.utils;

import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;
import java.util.zip.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class FileManager {
    
    public static class FileInfo {
        private String name;
        private String path;
        private long size;
        private String type;
        private String extension;

        public FileInfo(String name, String path, long size, String type, String extension) {
            this.name = name;
            this.path = path;
            this.size = size;
            this.type = type;
            this.extension = extension;
        }

        public String getName() { return name; }
        public String getPath() { return path; }
        public long getSize() { return size; }
        public String getType() { return type; }
        public String getExtension() { return extension; }
        
        public String getSizeFormatted() {
            if (size < 1024) return size + " B";
            else if (size < 1024 * 1024) return String.format("%.2f KB", size / 1024.0);
            else if (size < 1024 * 1024 * 1024) return String.format("%.2f MB", size / (1024.0 * 1024.0));
            else return String.format("%.2f GB", size / (1024.0 * 1024.0 * 1024.0));
        }
    }

    public static class DuplicateFileGroup {
        private String hash;
        private List<FileInfo> files;

        public DuplicateFileGroup(String hash) {
            this.hash = hash;
            this.files = new ArrayList<>();
        }

        public String getHash() { return hash; }
        public List<FileInfo> getFiles() { return files; }
        public void addFile(FileInfo file) { files.add(file); }
        public int getCount() { return files.size(); }
    }

    public static List<FileInfo> traverseDirectory(String directoryPath) throws IOException {
        List<FileInfo> files = new ArrayList<>();
        Path dir = Paths.get(directoryPath);
        
        if (!Files.exists(dir) || !Files.isDirectory(dir)) {
            throw new FileNotFoundException("目录不存在: " + directoryPath);
        }

        Files.walkFileTree(dir, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                String name = file.getFileName().toString();
                String path = file.toAbsolutePath().toString();
                long size = attrs.size();
                String extension = getExtension(name);
                String type = getFileType(extension);
                
                files.add(new FileInfo(name, path, size, type, extension));
                return FileVisitResult.CONTINUE;
            }
        });
        
        return files;
    }

    public static List<FileInfo> filterByType(List<FileInfo> files, String type) {
        List<FileInfo> filtered = new ArrayList<>();
        for (FileInfo file : files) {
            if (type.equals("所有类型") || file.getType().equals(type)) {
                filtered.add(file);
            }
        }
        return filtered;
    }

    public static List<FileInfo> filterByExtension(List<FileInfo> files, String extension) {
        List<FileInfo> filtered = new ArrayList<>();
        for (FileInfo file : files) {
            if (extension.equals("所有") || file.getExtension().equalsIgnoreCase(extension)) {
                filtered.add(file);
            }
        }
        return filtered;
    }

    public static List<DuplicateFileGroup> findDuplicateFiles(String directoryPath) throws IOException {
        List<FileInfo> allFiles = traverseDirectory(directoryPath);
        Map<String, DuplicateFileGroup> hashMap = new HashMap<>();
        
        for (FileInfo file : allFiles) {
            try {
                String hash = calculateFileHash(file.getPath());
                if (!hashMap.containsKey(hash)) {
                    hashMap.put(hash, new DuplicateFileGroup(hash));
                }
                hashMap.get(hash).addFile(file);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        
        List<DuplicateFileGroup> duplicates = new ArrayList<>();
        for (DuplicateFileGroup group : hashMap.values()) {
            if (group.getCount() > 1) {
                duplicates.add(group);
            }
        }
        
        return duplicates;
    }

    public static void compressToZip(List<String> sourcePaths, String zipFilePath) throws IOException {
        try (FileOutputStream fos = new FileOutputStream(zipFilePath);
             ZipOutputStream zos = new ZipOutputStream(fos)) {
            
            for (String sourcePath : sourcePaths) {
                File sourceFile = new File(sourcePath);
                addToZip(sourceFile, sourceFile.getName(), zos);
            }
        }
    }

    private static void addToZip(File file, String entryName, ZipOutputStream zos) throws IOException {
        if (file.isDirectory()) {
            for (File child : file.listFiles()) {
                addToZip(child, entryName + "/" + child.getName(), zos);
            }
        } else {
            try (FileInputStream fis = new FileInputStream(file)) {
                ZipEntry zipEntry = new ZipEntry(entryName);
                zos.putNextEntry(zipEntry);
                
                byte[] buffer = new byte[1024];
                int length;
                while ((length = fis.read(buffer)) > 0) {
                    zos.write(buffer, 0, length);
                }
                
                zos.closeEntry();
            }
        }
    }

    public static void extractZip(String zipFilePath, String extractDirectory) throws IOException {
        File destDir = new File(extractDirectory);
        if (!destDir.exists()) {
            destDir.mkdirs();
        }
        
        try (ZipInputStream zis = new ZipInputStream(new FileInputStream(zipFilePath))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                File newFile = new File(extractDirectory + File.separator + entry.getName());
                
                if (entry.isDirectory()) {
                    newFile.mkdirs();
                } else {
                    new File(newFile.getParent()).mkdirs();
                    try (FileOutputStream fos = new FileOutputStream(newFile)) {
                        byte[] buffer = new byte[1024];
                        int length;
                        while ((length = zis.read(buffer)) > 0) {
                            fos.write(buffer, 0, length);
                        }
                    }
                }
                zis.closeEntry();
            }
        }
    }

    private static String getExtension(String fileName) {
        int lastDot = fileName.lastIndexOf('.');
        if (lastDot > 0 && lastDot < fileName.length() - 1) {
            return fileName.substring(lastDot + 1).toLowerCase();
        }
        return "";
    }

    private static String getFileType(String extension) {
        switch (extension.toLowerCase()) {
            case "jpg": case "jpeg": case "png": case "gif": case "bmp": case "webp":
                return "图片";
            case "mp4": case "avi": case "mkv": case "mov": case "wmv": case "flv":
                return "视频";
            case "mp3": case "wav": case "flac": case "aac": case "ogg":
                return "音频";
            case "doc": case "docx": case "pdf": case "txt": case "xls": case "xlsx":
            case "ppt": case "pptx": case "csv": case "rtf":
                return "文档";
            case "zip": case "rar": case "7z": case "tar": case "gz":
                return "压缩包";
            case "exe": case "msi": case "app": case "dmg":
                return "可执行文件";
            case "java": case "py": case "js": case "html": case "css": case "c": case "cpp":
            case "h": case "cs": case "php": case "rb": case "go": case "rs": case "ts":
                return "代码文件";
            default:
                return "其他";
        }
    }

    private static String calculateFileHash(String filePath) throws IOException, NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("MD5");
        try (FileInputStream fis = new FileInputStream(filePath)) {
            byte[] byteArray = new byte[1024];
            int bytesCount = 0;
            while ((bytesCount = fis.read(byteArray)) != -1) {
                digest.update(byteArray, 0, bytesCount);
            }
        }
        byte[] bytes = digest.digest();
        StringBuilder sb = new StringBuilder();
        for (byte aByte : bytes) {
            sb.append(Integer.toString((aByte & 0xff) + 0x100, 16).substring(1));
        }
        return sb.toString();
    }

    public static void deleteFile(String filePath) throws IOException {
        Files.deleteIfExists(Paths.get(filePath));
    }

    public static void moveFile(String sourcePath, String destPath) throws IOException {
        Files.move(Paths.get(sourcePath), Paths.get(destPath), StandardCopyOption.REPLACE_EXISTING);
    }

    public static void copyFile(String sourcePath, String destPath) throws IOException {
        Files.copy(Paths.get(sourcePath), Paths.get(destPath), StandardCopyOption.REPLACE_EXISTING);
    }
}
