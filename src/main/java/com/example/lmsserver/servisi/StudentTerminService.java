package com.example.lmsserver.servisi;

import com.example.lmsserver.klase.Student;
import com.example.lmsserver.klase.StudentTermin;
import com.example.lmsserver.klase.Termin;
import com.example.lmsserver.klase.enumi.StatusPolaganja;
import com.example.lmsserver.repozitorijumi.StudentRepository;
import com.example.lmsserver.repozitorijumi.StudentTerminRepository;
import com.example.lmsserver.repozitorijumi.TerminRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StudentTerminService {
    private final StudentTerminRepository studentTerminRepository;
    private final StudentRepository studentRepository;
    private final TerminRepository terminRepository;
    private final com.example.lmsserver.repozitorijumi.StudentPredmetRepository studentPredmetRepository;

    /** Vraca indekse koji nisu dodati (ne postoje ili student ne slusa predmet). */
    @Transactional
    public List<String> prijaviPoIndeksu(Long terminId, List<String> indeksi) {
        Termin termin = terminRepository.findById(terminId).orElseThrow();
        Long predmetId = termin.getProvera().getPredmet().getId();
        List<String> odbijeni = new java.util.ArrayList<>();
        for (String indeks : indeksi) {
            Student student = studentRepository.findByBrojIndeksa(indeks.trim()).orElse(null);
            if (student == null || !studentPredmetRepository.slusaPredmet(student.getId(), predmetId)) {
                odbijeni.add(indeks);
                continue;
            }
            StudentTermin st = studentTerminRepository.findByTerminIdAndStudentId(terminId, student.getId());
            if (st == null) {
                st = new StudentTermin();
                st.setTermin(termin);
                st.setStudent(student);
            } else if (st.getStatus() != StatusPolaganja.NIJE_PRIJAVLJEN) {
                continue;
            }
            st.setStatus(StatusPolaganja.PRIJAVLJEN);
            studentTerminRepository.save(st);
        }
        return odbijeni;
    }

    @Transactional
    public void addStudentsToTermin(Long terminId, List<Long> studentIds) {
        Termin termin = terminRepository.findById(terminId)
                .orElseThrow(() -> new RuntimeException("Termin with id " + terminId + " not found"));

        for(Long studentId : studentIds) {
            StudentTermin studentTermin = new StudentTermin();

            studentTermin.setTermin(termin);
            studentTermin.setStatus(StatusPolaganja.NIJE_PRIJAVLJEN);

            Student student = studentRepository.findById(studentId)
                    .orElseThrow(() -> new RuntimeException("Student with id " + studentId + " not found"));
            studentTermin.setStudent(student);

            studentTerminRepository.save(studentTermin);
        }
    }

    @Transactional
    public void removeStudentsFromTermin(Long terminId, List<Long> studentIds) {
        for(Long studentId : studentIds) {
            studentTerminRepository.deleteByTerminIdAndStudentId(terminId, studentId);
        }
    }
}
