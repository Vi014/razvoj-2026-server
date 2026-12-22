package com.example.lmsserver.kontroleri;


import com.example.lmsserver.kontroleri.request.ZadatakRequest;
import com.example.lmsserver.kontroleri.response.ZadatakResponse;
import com.example.lmsserver.servisi.PristupService;
import com.example.lmsserver.servisi.ZadatakService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
@RequestMapping(path = "/api/zadatak")
public class ZadatakController {
    final ZadatakService zadatakService;
    final PristupService pristupService;

    @PostMapping(path = "/add", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('PREDAVAC') and @pristupService.jePredavacZaTermin(#zadatakRequest.terminId)")
    @ResponseStatus(HttpStatus.CREATED)
    public ZadatakResponse addNewZadatak(@RequestPart("zadatak") @Valid ZadatakRequest zadatakRequest,
                                         @RequestPart("file") MultipartFile file)
    {
        return zadatakService.save(zadatakRequest, file);
    }

    @GetMapping(path = "{id}")
    @PreAuthorize("hasRole('PREDAVAC') or @pristupService.studentPolazeZadatak(#id)")
    public ZadatakResponse getZadatakById(@PathVariable long id)
    {
        return zadatakService.getZadatakId(id);
    }

    @GetMapping(path = "{id}/fajl")
    @PreAuthorize("(hasRole('PREDAVAC') and @pristupService.jePredavacZaZadatak(#id)) "
            + "or @pristupService.studentPolazeZadatak(#id)")
    public ResponseEntity<Resource> preuzmi(@PathVariable Long id)
    {
        return zadatakService.preuzmi(id);
    }

    @PutMapping(path = "update/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('PREDAVAC') and @pristupService.jePredavacZaZadatak(#id) "
            + "and @pristupService.jePredavacZaTermin(#request.terminId)")
    public ZadatakResponse updateZadatak(@PathVariable Long id,
                                         @RequestPart("zadatak") @Valid ZadatakRequest request,
                                         @RequestPart(value = "file", required = false) MultipartFile file)
    {
        return zadatakService.update(id, request, file);
    }

    @DeleteMapping("delete/{id}")
    @PreAuthorize("hasRole('PREDAVAC') and @pristupService.jePredavacZaZadatak(#id)")
    // @PreAuthorize("hasRole('PREDAVAC')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteZadatak(@PathVariable Long id)
    {
        zadatakService.delete(id);
    }

}
