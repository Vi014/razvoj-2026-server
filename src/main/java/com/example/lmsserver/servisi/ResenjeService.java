package com.example.lmsserver.servisi;

import com.example.lmsserver.exceptions.BadRequestException;
import com.example.lmsserver.exceptions.ConflictException;
import com.example.lmsserver.exceptions.ResourceNotFoundException;
import com.example.lmsserver.klase.Fajl;
import com.example.lmsserver.klase.Resenje;
import com.example.lmsserver.klase.StudentTermin;
import com.example.lmsserver.klase.Zadatak;
import com.example.lmsserver.kontroleri.request.PoeniRequest;
import com.example.lmsserver.kontroleri.response.PoeniResponse;
import com.example.lmsserver.kontroleri.response.ResenjeResponse;
import com.example.lmsserver.repozitorijumi.ResenjeRepository;
import com.example.lmsserver.repozitorijumi.StudentTerminRepository;
import com.example.lmsserver.repozitorijumi.ZadatakRepository;
import com.example.lmsserver.servisi.fajlovi.FajlService;
import com.example.lmsserver.util.Konverteri;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
public class ResenjeService
{
    private final ResenjeRepository resenjeRepository;
    private final ZadatakRepository zadatakRepository;
    private final StudentTerminRepository studentTerminRepository;
    private final PristupService pristupService;
    private final FajlService fajlService;

    @Transactional
    public ResenjeResponse predajResenje(Long zadatakId, MultipartFile file)
    {
        Zadatak zadatak = zadatakRepository.findById(zadatakId)
                .orElseThrow(() -> new ResourceNotFoundException("Zadatak sa id " + zadatakId + " ne postoji."));

        StudentTermin st = studentTerminRepository.findByTerminIdAndStudentId(
                zadatak.getTermin().getId(), pristupService.ulogovaniId());
        if (st == null) throw new ResourceNotFoundException("Niste prijavljeni na ovaj termin.");

        Resenje resenje = new Resenje();
        resenje.setZadatak(zadatak);
        resenje.setStudentTermin(st);
        resenje.setFajl(fajlService.sacuvaj(file));
        return Konverteri.getInstance().ResenjeToResenjeResponse(resenjeRepository.save(resenje));
    }

    @Transactional
    public ResenjeResponse azurirajResenje(Long resenjeId, MultipartFile file)
    {
        Resenje resenje = nadji(resenjeId);
        if (!resenje.getStudentTermin().getStudent().getId().equals(pristupService.ulogovaniId()))
            throw new ResourceNotFoundException("Resenje sa id " + resenjeId + " ne postoji.");

        Fajl stari = resenje.getFajl();
        resenje.setFajl(fajlService.sacuvaj(file));
        resenjeRepository.saveAndFlush(resenje);
        if (stari != null) fajlService.obrisi(stari);
        return Konverteri.getInstance().ResenjeToResenjeResponse(resenje);
    }

    @Transactional
    public ResponseEntity<Resource> preuzmi(Long resenjeId)
    {
        Resenje resenje = nadji(resenjeId);
        Fajl fajl = resenje.getFajl();
        if (fajl == null) throw new ResourceNotFoundException("Resenje nema fajl.");

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(fajl.getOriginalnoIme(), StandardCharsets.UTF_8).build().toString())
                .body(fajlService.ucitaj(fajl));
    }

    private Resenje nadji(Long id)
    {
        return resenjeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Resenje sa id " + id + " ne postoji."));
    }

    @Transactional
    public ResenjeResponse upisiPoene(Long resenjeId, PoeniRequest request)
    {
        Resenje resenje = resenjeRepository.findById(resenjeId)
                .orElseThrow(() -> new ResourceNotFoundException("Resenje sa id " + resenjeId + " ne postoji."));

        // TODO (kada se uvede autentifikacija): prijavljeni predavac mora da drzi predmet provere (ADMIN sme sve)

        if (resenje.getStudentTermin().getPredaja() == null)
        {
            throw new ConflictException("Resenje jos nije predato, pa se ne moze ocenjivati.");
        }

        resenje.setPoeni(request.getPoeni());
        try
        {
            resenje.validiraj();  // poeni <= max poena zadatka, zadatak pripada terminu prijave...
        }
        catch (IllegalStateException e)
        {
            // izuzetak ponistava transakciju, pa se izmenjeni poeni nikada ne upisuju u bazu
            throw new BadRequestException(e.getMessage());
        }
        return Konverteri.getInstance().ResenjeToResenjeResponse(resenjeRepository.save(resenje));
    }

    @Transactional
    public PoeniResponse getPoeni(Long resenjeId)
    {
        Resenje resenje = resenjeRepository.findById(resenjeId)
                .orElseThrow(() -> new ResourceNotFoundException("Resenje sa id " + resenjeId + " ne postoji."));
        return new PoeniResponse(resenje.getPoeni());
    }

    @Transactional
    public ResenjeResponse getResenjeById(Long resenjeId)
    {
        return Konverteri.getInstance().ResenjeToResenjeResponse(resenjeRepository.findById(resenjeId).orElseThrow(() -> new ResourceNotFoundException("Resenje sa id " + resenjeId + " ne postoji.")));
    }
}
