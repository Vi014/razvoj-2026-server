package com.example.lmsserver.klase;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class Fajl
{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(name = "originalno_ime", nullable = false)
    private String originalnoIme;

    @NotBlank
    @Column(name = "storage_key", nullable = false, unique = true, length = 100)
    private String storageKey;   // UUID, ime fajla u skladištu

    @Column(nullable = false)
    private long velicina;

    @Column(nullable = false, length = 64)
    private String sha256;
}
