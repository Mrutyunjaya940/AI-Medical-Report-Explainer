package com.mediexplain.backend.service;

import com.mediexplain.backend.entity.ReportFile;
import com.mediexplain.backend.exception.StorageUnavailableException;
import com.mediexplain.backend.repository.ReportFileRepository;
import java.io.IOException;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
@RequiredArgsConstructor
public class FileStore {
    private final ReportFileRepository files;

    @Value("${mediexplain.storage:${user.home}/.mediexplain/reports}")
    private Path root;

    public static String digest(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    public void save(ReportFile file, byte[] bytes) {
        var key = UUID.randomUUID().toString();
        var path = root.resolve(key);
        try {
            Files.createDirectories(root);
            Files.createFile(path);
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCompletion(int status) {
                    if (status == STATUS_ROLLED_BACK) delete(key);
                }
            });
            Files.write(path, bytes);
        } catch (IOException e) { throw new StorageUnavailableException(e); }
        file.setStorageKey(key);
        file.setByteSize((long) bytes.length);
        file.setSha256(digest(bytes));
        files.save(file);
    }

    public byte[] read(ReportFile file) {
        try {
            var path = path(file.getStorageKey());
            if (Files.size(path) != file.getByteSize()) throw new StorageUnavailableException();
            var data = Files.readAllBytes(path);
            if (!file.getSha256().equals(digest(data))) throw new StorageUnavailableException();
            return data;
        } catch (IOException e) { throw new StorageUnavailableException(e); }
    }

    private Path path(String key) {
        var path = root.resolve(UUID.fromString(key).toString());
        if (Files.isSymbolicLink(path)) throw new StorageUnavailableException();
        return path;
    }

    public void delete(String key) {
        try { Files.deleteIfExists(path(key)); }
        catch (IOException e) { throw new StorageUnavailableException(e); }
    }
}
