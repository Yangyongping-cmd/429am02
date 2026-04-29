package com.datapocket.utils;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.io.*;
import java.lang.reflect.Type;
import java.nio.file.*;
import java.util.*;

public class LocalStorage {
    private static final String STORAGE_DIR = System.getProperty("user.home") + File.separator + ".datapocket";
    private static final String ENCRYPTION_KEY_FILE = STORAGE_DIR + File.separator + ".key";
    
    private static final String PASSWORD_FILE = STORAGE_DIR + File.separator + "passwords.dat";
    private static final String NOTES_FILE = STORAGE_DIR + File.separator + "notes.dat";
    private static final String CLIPBOARD_FILE = STORAGE_DIR + File.separator + "clipboard.dat";
    
    private static SecretKey secretKey;
    private static final Gson gson = new GsonBuilder()
            .setPrettyPrinting()
            .create();

    public static class PasswordEntry implements Serializable {
        private String id;
        private String title;
        private String username;
        private String password;
        private String url;
        private String notes;
        private long createdAt;
        private long updatedAt;

        public PasswordEntry() {
            this.id = UUID.randomUUID().toString();
            this.createdAt = System.currentTimeMillis();
            this.updatedAt = this.createdAt;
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

    private LocalStorage() {}

    static {
        try {
            initializeStorage();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void initializeStorage() throws Exception {
        File storageDir = new File(STORAGE_DIR);
        if (!storageDir.exists()) {
            storageDir.mkdirs();
            storageDir.setReadable(true, true);
            storageDir.setWritable(true, true);
        }

        File keyFile = new File(ENCRYPTION_KEY_FILE);
        if (keyFile.exists()) {
            byte[] keyBytes = Files.readAllBytes(keyFile.toPath());
            secretKey = new SecretKeySpec(keyBytes, "AES");
        } else {
            KeyGenerator keyGen = KeyGenerator.getInstance("AES");
            keyGen.init(256);
            secretKey = keyGen.generateKey();
            Files.write(keyFile.toPath(), secretKey.getEncoded());
            keyFile.setReadable(true, true);
            keyFile.setWritable(true, true);
        }
    }

    private static String encrypt(String data) throws Exception {
        if (data == null) return null;
        Cipher cipher = Cipher.getInstance("AES");
        cipher.init(Cipher.ENCRYPT_MODE, secretKey);
        byte[] encrypted = cipher.doFinal(data.getBytes("UTF-8"));
        return Base64.getEncoder().encodeToString(encrypted);
    }

    private static String decrypt(String encryptedData) throws Exception {
        if (encryptedData == null) return null;
        Cipher cipher = Cipher.getInstance("AES");
        cipher.init(Cipher.DECRYPT_MODE, secretKey);
        byte[] decrypted = cipher.doFinal(Base64.getDecoder().decode(encryptedData));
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

    public static List<PasswordEntry> loadPasswords() {
        try {
            Type type = new TypeToken<List<PasswordEntry>>(){}.getType();
            return loadData(PASSWORD_FILE, type);
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public static void savePasswords(List<PasswordEntry> passwords) throws Exception {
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
            Type type = new TypeToken<List<NoteEntry>>(){}.getType();
            return loadData(NOTES_FILE, type);
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    public static void saveNotes(List<NoteEntry> notes) throws Exception {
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
        
        Random random = new Random();
        StringBuilder password = new StringBuilder();
        for (int i = 0; i < length; i++) {
            password.append(chars.charAt(random.nextInt(chars.length())));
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
}
