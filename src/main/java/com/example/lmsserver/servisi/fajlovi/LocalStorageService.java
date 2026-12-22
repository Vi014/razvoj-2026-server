package com.example.lmsserver.servisi.fajlovi;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;
import org.springframework.util.FileSystemUtils;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Service
public class LocalStorageService implements StorageService
{
    private final Path root;

    public LocalStorageService(@Value("${app.storage.root:./storage}") String root)
    {
        this.root = Path.of(root).toAbsolutePath().normalize();
    }

    @Override
    public String store(InputStream data, long size)
    {
        String key = UUID.randomUUID().toString();
        try
        {
            Files.createDirectories(root);
            Files.copy(data, root.resolve(key));
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
        return key;
    }


    @Override
    public FileSystemResource load(String key)
    {
        return new FileSystemResource(root.resolve(key));
    }

    @Override
    public void delete(String key)
    {
        try
        {
            Files.deleteIfExists(root.resolve(key));
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void deleteAll()
    {
        try
        {
            FileSystemUtils.deleteRecursively(root);
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }
}
