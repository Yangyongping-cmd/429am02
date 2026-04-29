package com.datapocket.utils;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import javax.crypto.*;
import javax.crypto.spec.*;
import java.io.*;
import java.lang.reflect.Type;
import java.nio.file.*;
import java.security.*;
import java.security.spec.*;
import java.util.*;
import java.util.zip.*;

public class LocalStorage {
    private static final String STORAGE_DIR = System.getProperty("user.home") + File.separator + ".datapocket";
    private static final String ENCRYPTION_KEY_FILE = STORAGE_DIR + File.separator + ".key";
    private static final String MASTER_PASSWORD_HASH_FILE = STORAGE_DIR + File.separator + ".master";
    private static final String SALT_FILE = STORAGE_DIR + File.separator + ".salt";
    
    private static final String PASSWORD_FILE = STORAGE_DIR + File.separator + "passwords.dat";
    private static final String NOTES_FILE = STORAGE_DIR + File.separator + "notes.dat";
    private static final String CLIPBOARD_FILE = STORAGE_DIR + File.separator + "clipboard.dat";
    
    private static SecretKey secretKey;
    private static boolean isAuthenticated = false;
    private static final Gson gson = new GsonBuilder()
            .setPrettyPrinting()
            .create();
    
    private static final int PBKDF2_ITERATIONS = 65536;
    private static final int KEY_LENGTH = 256;
    private static final String PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final String AES_CIPHER = "AES/CBC/PKCS5Padding";
    
    private static final SecureRandom secureRandom = new SecureRandom();

    public static class PasswordEntry implements Serializable {
        private String id;
        private String title;
        private String username;
        private String password;
        private String url;
        private String notes;
        private String category;
        private long createdAt;
        private long updatedAt;

        public PasswordEntry() {
            this.id = UUID.randomUUID().toString();
            this.createdAt = System.currentTimeMillis();
            this.updatedAt = this.createdAt;
            this.category = "默认";
        }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public long getCreatedAt() { return createdAt; }
        public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
        public long getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
    }

    public static class NoteEntry implements Serializable {
        private String id;
        private String title;
        private String content;
        private String color;
        private boolean pinned;
        private long createdAt;
        private long updatedAt;

        public NoteEntry() {
            this.id = UUID.randomUUID().toString();
            this.createdAt = System.currentTimeMillis();
            this.updatedAt = this.createdAt;
            this.pinned = false;
            this.color = "WHITE";
        }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public String getColor() { return color; }
        public void setColor(String color) { this.color = color; }
        public boolean isPinned() { return pinned; }
        public void setPinned(boolean pinned) { this.pinned = pinned; }
        public long getCreatedAt() { return createdAt; }
        public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
        public long getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
    }

    public static class ClipboardEntry implements Serializable {
        private String id;
        private String content;
        private String type;
        private long createdAt;
        private int useCount;

        public ClipboardEntry() {
            this.id = UUID.randomUUID().toString();
            this.createdAt = System.currentTimeMillis();
            this.useCount = 0;
        }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public long getCreatedAt() { return createdAt; }
        public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
        public int getUseCount() { return useCount; }
        public void setUseCount(int useCount) { this.useCount = useCount; }
        public void incrementUseCount() { this.useCount++; }
    }

    public static class PasswordStrengthResult {
        private int score;
        private String level;
        private String message;
        private List<String> suggestions;

        public PasswordStrengthResult() {
            this.score = 0;
            this.level = "未知";
            this.message = "";
            this.suggestions = new ArrayList<>();
        }

        public int getScore() { return score; }
        public void setScore(int score) { this.score = score; }
        public String getLevel() { return level; }
        public void setLevel(String level) { this.level = level; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public List<String> getSuggestions() { return suggestions; }
        public void addSuggestion(String suggestion) { this.suggestions.add(suggestion); }
    }

    private LocalStorage() {}

    public static boolean isMasterPasswordSet() {
        File hashFile = new File(MASTER_PASSWORD_HASH_FILE);
        return hashFile.exists();
    }

    public static boolean isAuthenticated() {
        return isAuthenticated;
    }

    public static boolean setupMasterPassword(String password) throws Exception {
        if (isMasterPasswordSet()) {
            throw new IllegalStateException("主密码已存在");
        }
        
        initializeStorage();
        
        byte[] salt = generateSalt();
        String hash = hashPassword(password, salt);
        
        Files.write(Paths.get(SALT_FILE), salt);
        Files.write(Paths.get(MASTER_PASSWORD_HASH_FILE), hash.getBytes("UTF-8"));
        
        secretKey = deriveKeyFromPassword(password, salt);
        saveKeyEncrypted(secretKey, password);
        
        isAuthenticated = true;
        return true;
    }

    public static boolean verifyMasterPassword(String password) throws Exception {
        if (!isMasterPasswordSet()) {
            throw new IllegalStateException("主密码未设置");
        }
        
        initializeStorage();
        
        byte[] salt = Files.readAllBytes(Paths.get(SALT_FILE));
        String storedHash = new String(Files.readAllBytes(Paths.get(MASTER_PASSWORD_HASH_FILE)), "UTF-8");
        String inputHash = hashPassword(password, salt);
        
        if (storedHash.equals(inputHash)) {
            secretKey = deriveKeyFromPassword(password, salt);
            isAuthenticated = true;
            return true;
        }
        
        return false;
    }

    public static boolean changeMasterPassword(String oldPassword, String newPassword) throws Exception {
        if (!verifyMasterPassword(oldPassword)) {
            return false;
        }
        
        List<PasswordEntry> passwords = loadPasswords();
        List<NoteEntry> notes = loadNotes();
        List<ClipboardEntry> clipboard = loadClipboardHistory();
        
        byte[] salt = generateSalt();
        String hash = hashPassword(newPassword, salt);
        
        Files.write(Paths.get(SALT_FILE), salt);
        Files.write(Paths.get(MASTER_PASSWORD_HASH_FILE), hash.getBytes("UTF-8"));
        
        secretKey = deriveKeyFromPassword(newPassword, salt);
        saveKeyEncrypted(secretKey, newPassword);
        
        savePasswords(passwords);
        saveNotes(notes);
        saveClipboardHistory(clipboard);
        
        return true;
    }

    public static void logout() {
        isAuthenticated = false;
        secretKey = null;
    }

    private static byte[] generateSalt() {
        byte[] salt = new byte[16];
        secureRandom.nextBytes(salt);
        return salt;
    }

    private static String hashPassword(String password, byte[] salt) throws Exception {
        KeySpec spec = new PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH);
        SecretKeyFactory factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM);
        byte[] hash = factory.generateSecret(spec).getEncoded();
        return Base64.getEncoder().encodeToString(hash);
    }

    private static SecretKey deriveKeyFromPassword(String password, byte[] salt) throws Exception {
        KeySpec spec = new PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH);
        SecretKeyFactory factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM);
        byte[] keyBytes = factory.generateSecret(spec).getEncoded();
        return new SecretKeySpec(keyBytes, "AES");
    }

    private static void saveKeyEncrypted(SecretKey key, String password) throws Exception {
        byte[] keyBytes = key.getEncoded();
        String encoded = Base64.getEncoder().encodeToString(keyBytes);
        Files.write(Paths.get(ENCRYPTION_KEY_FILE), encoded.getBytes("UTF-8"));
    }

    private static void initializeStorage() throws Exception {
        File storageDir = new File(STORAGE_DIR);
        if (!storageDir.exists()) {
            storageDir.mkdirs();
            storageDir.setReadable(true, true);
            storageDir.setWritable(true, true);
        }
    }

    private static byte[] generateIV() {
        byte[] iv = new byte[16];
        secureRandom.nextBytes(iv);
        return iv;
    }

    private static String encrypt(String data) throws Exception {
        if (data == null) return null;
        if (!isAuthenticated) {
            throw new IllegalStateException("未认证，请先输入主密码");
        }
        
        byte[] iv = generateIV();
        IvParameterSpec ivSpec = new IvParameterSpec(iv);
        
        Cipher cipher = Cipher.getInstance(AES_CIPHER);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, ivSpec);
        byte[] encrypted = cipher.doFinal(data.getBytes("UTF-8"));
        
        byte[] combined = new byte[iv.length + encrypted.length];
        System.arraycopy(iv, 0, combined, 0, iv.length);
        System.arraycopy(encrypted, 0, combined, iv.length, encrypted.length);
        
        return Base64.getEncoder().encodeToString(combined);
    }

    private static String decrypt(String encryptedData) throws Exception {
        if (encryptedData == null) return null;
        if (!isAuthenticated) {
            throw new IllegalStateException("未认证，请先输入主密码");
        }
        
        byte[] combined = Base64.getDecoder().decode(encryptedData);
        
        byte[] iv = new byte[16];
        System.arraycopy(combined, 0, iv, 0, iv.length);
        IvParameterSpec ivSpec = new IvParameterSpec(iv);
        
        byte[] encrypted = new byte[combined.length - iv.length];
        System.arraycopy(combined, iv.length, encrypted, 0, encrypted.length);
        
        Cipher cipher = Cipher.getInstance(AES_CIPHER);
        cipher.init(Cipher.DECRYPT_MODE, secretKey, ivSpec);
        byte[] decrypted = cipher.doFinal(encrypted);
        
        return new String(decrypted, "UTF-8");
    }

    private static <T> void saveData(String filePath, List<T> dataList, Type type) throws Exception {
        String json = gson.toJson(dataList);
        String encrypted = encrypt(json);
        Files.write(Paths.get(filePath), encrypted.getBytes("UTF-8"));
    }

    private static <T> List<T> loadData(String filePath, Type type) throws Exception {
        File file = new File(filePath);
        if (!file.exists()) {
            return new ArrayList<>();
        }
        
        byte[] bytes = Files.readAllBytes(Paths.get(filePath));
        String encrypted = new String(bytes, "UTF-8");
        String json = decrypt(encrypted);
        
        return gson.fromJson(json, type);
    }

    public static boolean backupData(String backupPath) throws Exception {
        File sourceDir = new File(STORAGE_DIR);
        if (!sourceDir.exists()) {
            return false;
        }
        
        File backupFile = new File(backupPath);
        if (backupFile.exists()) {
            backupFile.delete();
        }
        
        try (FileOutputStream fos = new FileOutputStream(backupFile);
             ZipOutputStream zos = new ZipOutputStream(fos)) {
            
            File[] files = sourceDir.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isFile()) {
                        addToZip(file, file.getName(), zos);
                    }
                }
            }
        }
        
        return true;
    }

    public static boolean restoreData(String backupPath) throws Exception {
        File backupFile = new File(backupPath);
        if (!backupFile.exists()) {
            return false;
        }
        
        File destDir = new File(STORAGE_DIR);
        if (!destDir.exists()) {
            destDir.mkdirs();
        }
        
        try (ZipInputStream zis = new ZipInputStream(new FileInputStream(backupFile))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                File newFile = new File(STORAGE_DIR + File.separator + entry.getName());
                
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
        
        isAuthenticated = false;
        secretKey = null;
        
        return true;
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

    public static PasswordStrengthResult checkPasswordStrength(String password) {
        PasswordStrengthResult result = new PasswordStrengthResult();
        int score = 0;
        
        if (password == null || password.isEmpty()) {
            result.setLevel("空");
            result.setMessage("密码不能为空");
            result.addSuggestion("请输入密码");
            return result;
        }
        
        int length = password.length();
        
        if (length >= 8) score += 1;
        else result.addSuggestion("密码长度至少8个字符");
        
        if (length >= 12) score += 1;
        if (length >= 16) score += 1;
        
        if (password.matches(".*[a-z].*")) score += 1;
        else result.addSuggestion("添加小写字母");
        
        if (password.matches(".*[A-Z].*")) score += 1;
        else result.addSuggestion("添加大写字母");
        
        if (password.matches(".*\\d.*")) score += 1;
        else result.addSuggestion("添加数字");
        
        if (password.matches(".*[!@#$%^&*()_+\\-=\\[\\]{}|;:,.<>?].*")) score += 1;
        else result.addSuggestion("添加特殊字符 (!@#$%^&*等)");
        
        if (password.matches(".*(.)\\1{2,}.*")) {
            score -= 1;
            result.addSuggestion("避免连续重复的字符");
        }
        
        String[] commonPatterns = {"123", "abc", "qwerty", "password", "admin", "111", "000"};
        for (String pattern : commonPatterns) {
            if (password.toLowerCase().contains(pattern)) {
                score -= 1;
                result.addSuggestion("避免常见模式如 \"123\", \"abc\" 等");
                break;
            }
        }
        
        result.setScore(Math.max(0, Math.min(score, 10)));
        
        if (result.getScore() <= 2) {
            result.setLevel("很弱");
            result.setMessage("此密码安全性极低，容易被破解");
        } else if (result.getScore() <= 4) {
            result.setLevel("弱");
            result.setMessage("此密码安全性不足，建议加强");
        } else if (result.getScore() <= 6) {
            result.setLevel("中等");
            result.setMessage("此密码安全性一般，可以进一步增强");
        } else if (result.getScore() <= 8) {
            result.setLevel("强");
            result.setMessage("此密码安全性良好");
        } else {
            result.setLevel("很强");
            result.setMessage("此密码安全性非常高");
        }
        
        return result;
    }

    public static List<PasswordEntry> loadPasswords() {
        try {
            if (!isAuthenticated) {
                return new ArrayList<>();
            }
            Type type = new TypeToken<List<PasswordEntry>>(){}.getType();
            return loadData(PASSWORD_FILE, type);
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public static void savePasswords(List<PasswordEntry> passwords) throws Exception {
        if (!isAuthenticated) {
            throw new IllegalStateException("未认证，请先输入主密码");
        }
        Type type = new TypeToken<List<PasswordEntry>>(){}.getType();
        saveData(PASSWORD_FILE, passwords, type);
    }

    public static void addPassword(PasswordEntry entry) throws Exception {
        List<PasswordEntry> passwords = loadPasswords();
        passwords.add(entry);
        savePasswords(passwords);
    }

    public static void updatePassword(PasswordEntry entry) throws Exception {
        List<PasswordEntry> passwords = loadPasswords();
        for (int i = 0; i < passwords.size(); i++) {
            if (passwords.get(i).getId().equals(entry.getId())) {
                entry.setUpdatedAt(System.currentTimeMillis());
                passwords.set(i, entry);
                break;
            }
        }
        savePasswords(passwords);
    }

    public static void deletePassword(String id) throws Exception {
        List<PasswordEntry> passwords = loadPasswords();
        passwords.removeIf(p -> p.getId().equals(id));
        savePasswords(passwords);
    }

    public static List<NoteEntry> loadNotes() {
        try {
            if (!isAuthenticated) {
                return new ArrayList<>();
            }
            Type type = new TypeToken<List<NoteEntry>>(){}.getType();
            return loadData(NOTES_FILE, type);
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public static void saveNotes(List<NoteEntry> notes) throws Exception {
        if (!isAuthenticated) {
            throw new IllegalStateException("未认证，请先输入主密码");
        }
        Type type = new TypeToken<List<NoteEntry>>(){}.getType();
        saveData(NOTES_FILE, notes, type);
    }

    public static void addNote(NoteEntry entry) throws Exception {
        List<NoteEntry> notes = loadNotes();
        notes.add(entry);
        saveNotes(notes);
    }

    public static void updateNote(NoteEntry entry) throws Exception {
        List<NoteEntry> notes = loadNotes();
        for (int i = 0; i < notes.size(); i++) {
            if (notes.get(i).getId().equals(entry.getId())) {
                entry.setUpdatedAt(System.currentTimeMillis());
                notes.set(i, entry);
                break;
            }
        }
        saveNotes(notes);
    }

    public static void deleteNote(String id) throws Exception {
        List<NoteEntry> notes = loadNotes();
        notes.removeIf(n -> n.getId().equals(id));
        saveNotes(notes);
    }

    public static List<ClipboardEntry> loadClipboardHistory() {
        try {
            if (!isAuthenticated) {
                return new ArrayList<>();
            }
            Type type = new TypeToken<List<ClipboardEntry>>(){}.getType();
            List<ClipboardEntry> entries = loadData(CLIPBOARD_FILE, type);
            entries.sort((a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
            return entries;
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public static void saveClipboardHistory(List<ClipboardEntry> entries) throws Exception {
        while (entries.size() > 100) {
            entries.remove(entries.size() - 1);
        }
        Type type = new TypeToken<List<ClipboardEntry>>(){}.getType();
        saveData(CLIPBOARD_FILE, entries, type);
    }

    public static void addClipboardEntry(ClipboardEntry entry) throws Exception {
        List<ClipboardEntry> entries = loadClipboardHistory();
        
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).getContent().equals(entry.getContent())) {
                ClipboardEntry existing = entries.get(i);
                existing.setCreatedAt(System.currentTimeMillis());
                existing.incrementUseCount();
                saveClipboardHistory(entries);
                return;
            }
        }
        
        entries.add(0, entry);
        saveClipboardHistory(entries);
    }

    public static void deleteClipboardEntry(String id) throws Exception {
        List<ClipboardEntry> entries = loadClipboardHistory();
        entries.removeIf(e -> e.getId().equals(id));
        saveClipboardHistory(entries);
    }

    public static void clearClipboardHistory() throws Exception {
        saveClipboardHistory(new ArrayList<>());
    }

    public static String generatePassword(int length, boolean includeUppercase, 
            boolean includeLowercase, boolean includeNumbers, boolean includeSymbols) {
        StringBuilder chars = new StringBuilder();
        if (includeLowercase) chars.append("abcdefghijklmnopqrstuvwxyz");
        if (includeUppercase) chars.append("ABCDEFGHIJKLMNOPQRSTUVWXYZ");
        if (includeNumbers) chars.append("0123456789");
        if (includeSymbols) chars.append("!@#$%^&*()_+-=[]{}|;:,.<>?");
        
        if (chars.length() == 0) return "";
        
        StringBuilder password = new StringBuilder();
        for (int i = 0; i < length; i++) {
            password.append(chars.charAt(secureRandom.nextInt(chars.length())));
        }
        
        return password.toString();
    }

    public static void copyToClipboard(String text) {
        try {
            java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
                new java.awt.datatransfer.StringSelection(text), null);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static String getFromClipboard() {
        try {
            java.awt.datatransfer.Transferable contents = 
                java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().getContents(null);
            if (contents != null && contents.isDataFlavorSupported(java.awt.datatransfer.DataFlavor.stringFlavor)) {
                return (String) contents.getTransferData(java.awt.datatransfer.DataFlavor.stringFlavor);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public static String getStorageDirectory() {
        return STORAGE_DIR;
    }
}
