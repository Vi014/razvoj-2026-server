package com.example.lmsserver.servisi;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.example.lmsserver.exceptions.ConflictException;
import com.example.lmsserver.exceptions.ResourceNotFoundException;
import com.example.lmsserver.klase.ProveraZnanja;
import com.example.lmsserver.klase.Student;
import com.example.lmsserver.klase.StudentTermin;
import com.example.lmsserver.klase.Termin;
import com.example.lmsserver.klase.enumi.StatusPolaganja;
import com.example.lmsserver.kontroleri.request.PrijavaRequest;
import com.example.lmsserver.kontroleri.response.PrijavaResponse;
import com.example.lmsserver.repozitorijumi.StudentPredmetRepository;
import com.example.lmsserver.repozitorijumi.StudentRepository;
import com.example.lmsserver.repozitorijumi.StudentTerminRepository;
import com.example.lmsserver.repozitorijumi.TerminRepository;
import com.example.lmsserver.util.Konverteri;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class PrijavaService
{
    private final StudentTerminRepository studentTerminRepository;
    private final TerminRepository terminRepository;
    private final StudentRepository studentRepository;
    private final StudentPredmetRepository studentPredmetRepository;

    public record PodaciZaUlazak(@NotNull Long terminId, @NotBlank String ime, @NotBlank String prezime,
                                 @NotBlank String brojIndeksa, String grupa) {}
    public record Provera(boolean dozvoljen, String poruka) {}
    public record ImeStudenta(String ime, String prezime) {}

    @Transactional
    public ImeStudenta imeStudenta(Long studentId)
    {
        Student s = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student ne postoji."));
        return new ImeStudenta(s.getIme(), s.getPrezime());
    }

    @Transactional
    public Provera proveriUlazak(Long studentId, PodaciZaUlazak p)
    {
        Student s = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student ne postoji."));
        if (!isto(s.getIme(), p.ime()) || !isto(s.getPrezime(), p.prezime())
                || !isto(s.getBrojIndeksa(), p.brojIndeksa()))
            return odbij("Ime, prezime ili broj indeksa se ne poklapaju sa ulogovanim studentom.");
        String grupa = s.getGrupa() == null ? "" : s.getGrupa().getOznaka();
        if (!isto(grupa, p.grupa() == null ? "" : p.grupa()))
            return odbij("Uneta grupa se ne poklapa sa vašom grupom.");

        Termin termin = terminRepository.findById(p.terminId()).orElse(null);
        LocalDateTime sada = LocalDateTime.now();
        if (termin == null || sada.isBefore(termin.getPocetak()) || sada.isAfter(termin.getKraj()))
            return odbij("Izabrani termin ne postoji ili trenutno nije u toku.");

        StudentTermin st = studentTerminRepository.findByTerminIdAndStudentId(termin.getId(), studentId);
        if (st == null || st.getStatus() == StatusPolaganja.NIJE_PRIJAVLJEN)
            return odbij("Niste prijavljeni za ovaj termin.");
        if (st.getStatus() == StatusPolaganja.PREDAO)
            return odbij("Već ste predali rad za ovaj termin.");
        if (st.getStatus() == StatusPolaganja.NIJE_IZASAO)
            return odbij("Evidentirano je da niste izašli na ovaj termin.");
        return new Provera(true, null);
    }

    private static boolean isto(String izBaze, String uneto)
    {
        return izBaze != null && izBaze.trim().equalsIgnoreCase(uneto.trim());
    }

    private static Provera odbij(String poruka)
    {
        return new Provera(false, poruka);
    }

    @Transactional
    public PrijavaResponse prijavi(PrijavaRequest request)
    {
        Termin termin = terminRepository.findById(request.getTerminId())
                .orElseThrow(() -> new ResourceNotFoundException("Termin sa id " + request.getTerminId() + " ne postoji."));
        Student student = studentRepository.findById(request.getStudentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student sa id " + request.getStudentId() + " ne postoji."));


        if (!termin.getPocetak().isAfter(LocalDateTime.now()))
        {
            throw new ConflictException("Prijava nije moguca jer je termin vec poceo.");
        }

        ProveraZnanja provera = termin.getProvera();

        // student mora da slusa predmet provere
        if (!studentPredmetRepository.slusaPredmet(student.getId(), provera.getPredmet().getId()))
        {
            throw new ConflictException("Student ne slusa predmet " + provera.getPredmet().getSifra() + ".");
        }

        // ex-tudu: ovo izmeniti u proveru da li je status prijave NIJE_PRIJAVLJEN (ako je bilo sta drugo onda se okida izuzetak)
        if (studentTerminRepository.findByTerminIdAndStudentId(termin.getId(), student.getId()).getStatus() != StatusPolaganja.NIJE_PRIJAVLJEN)
        {
            throw new ConflictException("Student je vec prijavljen na ovaj termin.");
        }

        // ex-tudu: za ovo mora da postoji izuzetak terimna za koji se prijavljujemo (inc postaje nemoguce prijaviti se)
        if (studentTerminRepository.existsPrijavaZaProveru(student.getId(), provera.getId(), termin.getId()))
        {
            throw new ConflictException("Student je vec prijavljen na drugi termin iste provere.");
        }

        if(studentTerminRepository.existsByTerminIdAndStudentId(termin.getId(), student.getId()))
        {
            studentTerminRepository.updateStatusPrijavljen(termin.getId(), student.getId());
            return Konverteri.getInstance().StudentTerminToPrijavaResponse(studentTerminRepository.findByTerminIdAndStudentId(termin.getId(), student.getId()));
        }
        else
        {
            throw new ConflictException("Student ne polaze predmet u ovom terminu.");
            /* StudentTermin prijava = new StudentTermin();
            prijava.setTermin(termin);
            prijava.setStudent(student);  // status je PRIJAVLJEN po podrazumevanoj vrednosti
            return Konverteri.getInstance().StudentTerminToPrijavaResponse(studentTerminRepository.save(prijava));*/
        }
    }

    @Transactional
    public PrijavaResponse odjavi(PrijavaRequest request)
    {
        Termin termin = terminRepository.findById(request.getTerminId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Termin sa id " + request.getTerminId() + " ne postoji."
                ));

        StudentTermin prijava = studentTerminRepository.findByTerminIdAndStudentId(termin.getId(),request.getStudentId());

        // Termin mora biti u budućnosti
        if (!termin.getPocetak().isAfter(LocalDateTime.now()))
        {
            throw new ConflictException("Odjava nije moguća jer je termin već počeo.");
        }

        // Student mora trenutno biti prijavljen
        if (prijava.getStatus() != StatusPolaganja.PRIJAVLJEN)
        {
            throw new ConflictException("Student nije prijavljen na ovaj termin.");
        }

        // Student ne sme već započeti polaganje
        if (prijava.getUlazak() != null)
        {
            throw new ConflictException("Odjava nije moguća jer je student već započeo polaganje.");
        }

        prijava.setStatus(StatusPolaganja.NIJE_PRIJAVLJEN);

        return Konverteri.getInstance().StudentTerminToPrijavaResponse(studentTerminRepository.save(prijava));
    }
}
