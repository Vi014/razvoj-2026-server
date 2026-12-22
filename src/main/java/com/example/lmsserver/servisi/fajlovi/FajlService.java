package com.example.lmsserver.servisi.fajlovi;

import com.example.lmsserver.exceptions.BadRequestException;
import com.example.lmsserver.klase.Fajl;
import com.example.lmsserver.repozitorijumi.FajlRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class FajlService
{
    private final StorageService storageService;
    private final FajlRepository fajlRepository;

    public Fajl sacuvaj(String originalnoIme, byte[] sadrzaj)
    {
        Fajl f = new Fajl();
        f.setOriginalnoIme(originalnoIme);
        f.setStorageKey(storageService.store(new ByteArrayInputStream(sadrzaj), sadrzaj.length));
        f.setVelicina(sadrzaj.length);
        f.setSha256(sha256(sadrzaj));
        return fajlRepository.save(f);
    }

    private String sha256(byte[] sadrzaj)
    {
        try
        {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(sadrzaj));
        }
        catch (NoSuchAlgorithmException e)
        {
            throw new IllegalStateException(e);
        }
    }

    public Fajl sacuvaj(MultipartFile file)
    {
        if (file.isEmpty()) throw new BadRequestException("Fajl je prazan.");
        String ime = StringUtils.getFilename(StringUtils.cleanPath(Objects.requireNonNullElse(file.getOriginalFilename(), "resenje")));
        try
        {
            return sacuvaj(ime, file.getBytes());
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }

    public Resource ucitaj(Fajl fajl)
    {
        return storageService.load(fajl.getStorageKey());
    }

    public void obrisi(Fajl fajl)
    {
        String key = fajl.getStorageKey();
        fajlRepository.delete(fajl);
        // sa diska brišemo tek kada transakcija uspe
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization()
        {
            @Override
            public void afterCommit()
            {
                storageService.delete(key);
            }
        });
    }
}
