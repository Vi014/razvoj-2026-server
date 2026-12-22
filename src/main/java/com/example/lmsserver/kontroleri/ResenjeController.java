package com.example.lmsserver.kontroleri;

import com.example.lmsserver.kontroleri.request.PoeniRequest;
import com.example.lmsserver.kontroleri.response.PoeniResponse;
import com.example.lmsserver.kontroleri.response.ResenjeResponse;
import com.example.lmsserver.servisi.ResenjeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
@RequestMapping(path = "/api/resenje")
public class ResenjeController
{
    final ResenjeService resenjeService;

    @PostMapping(path = "/predaj", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('STUDENT') and @pristupService.studentPolazeZadatak(#zadatakId)")
    public ResenjeResponse predajResenje(@RequestParam Long zadatakId, @RequestParam("file") MultipartFile file)
    {
        return resenjeService.predajResenje(zadatakId, file);
    }

    @PostMapping(path = "/azuriraj", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('STUDENT') and @pristupService.studentPolazeResenje(#resenjeId)")
    public ResenjeResponse azurirajResenje(@RequestParam Long resenjeId, @RequestParam("file") MultipartFile file)
    {
        return resenjeService.azurirajResenje(resenjeId, file);
    }

    @GetMapping(path = "/{resenjeId}/fajl")
    @PreAuthorize("@pristupService.studentuPripadaResenje(#resenjeId) or @pristupService.jePredavacZaResenje(#resenjeId)")
    public ResponseEntity<Resource> preuzmi(@PathVariable Long resenjeId)
    {
        return resenjeService.preuzmi(resenjeId);
    }

    @PutMapping(path = "/{resenjeId}/poeni")
    @PreAuthorize("hasRole('PREDAVAC') and @pristupService.jePredavacZaResenje(#resenjeId)")
    public ResenjeResponse upisiPoene(@PathVariable Long resenjeId, @RequestBody @Valid PoeniRequest poeniRequest)
    {
        return resenjeService.upisiPoene(resenjeId, poeniRequest);
    }

    @GetMapping(path = "/{resenjeId}/getPoeni")
    @PreAuthorize("@pristupService.jePredavacZaResenje(#resenjeId) or @pristupService.studentuPripadaResenje(#resenjeId)")
    public PoeniResponse getPoeni(@PathVariable Long resenjeId)
    {
        return resenjeService.getPoeni(resenjeId);
    }

    @GetMapping(path = "/get/{resenjeId}")
    @PreAuthorize("hasRole('PREDAVAC') and @pristupService.jePredavacZaResenje(#resenjeId)")
    public ResenjeResponse getResenjeById(@PathVariable Long resenjeId)
    {
        return resenjeService.getResenjeById(resenjeId);
    }
}
