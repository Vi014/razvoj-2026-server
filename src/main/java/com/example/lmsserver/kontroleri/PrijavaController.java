package com.example.lmsserver.kontroleri;

import com.example.lmsserver.kontroleri.request.PrijavaRequest;
import com.example.lmsserver.kontroleri.response.PrijavaResponse;
import com.example.lmsserver.servisi.PrijavaService;
import com.example.lmsserver.servisi.PristupService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(path = "/api/prijava")
public class PrijavaController
{
    final PrijavaService prijavaService;
    final PristupService pristupService;

    @GetMapping("/ja")
    @PreAuthorize("hasRole('STUDENT')")
    public PrijavaService.ImeStudenta ja()
    {
        return prijavaService.imeStudenta(pristupService.ulogovaniId());
    }

    @PostMapping("/provera")
    @PreAuthorize("hasRole('STUDENT')")
    public PrijavaService.Provera provera(@RequestBody @Valid PrijavaService.PodaciZaUlazak podaci)
    {
        return prijavaService.proveriUlazak(pristupService.ulogovaniId(), podaci);
    }

    @PostMapping(path = "/add")
    @PreAuthorize("hasRole('STUDENT') and @pristupService.jeSvojId(#prijavaRequest.studentId)")
    @ResponseStatus(HttpStatus.CREATED)
    public PrijavaResponse prijaviStudenta(@RequestBody @Valid PrijavaRequest prijavaRequest)
    {
        return prijavaService.prijavi(prijavaRequest);
    }

    @PutMapping("/remove")
    @PreAuthorize("hasRole('STUDENT') and @pristupService.jeSvojId(#request.studentId)")
    public PrijavaResponse odjaviStudenta(@RequestBody @Valid PrijavaRequest request)
    {
        return prijavaService.odjavi(request);
    }
}
