package com.example.lmsserver.servisi.fajlovi;

import org.springframework.core.io.FileSystemResource;

import java.io.InputStream;

public interface StorageService
{
    String store(InputStream data, long size);
    FileSystemResource load(String key);
    void delete(String key);
    void deleteAll();
}
