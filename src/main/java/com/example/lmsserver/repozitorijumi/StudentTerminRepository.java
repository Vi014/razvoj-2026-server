package com.example.lmsserver.repozitorijumi;

import com.example.lmsserver.klase.StudentTermin;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface StudentTerminRepository extends JpaRepository<StudentTermin, Long>
{
    // svaki repository sadrži u sebi sql upite vezane za tu tabelu (klasu), za ovo smatram da treba da se dogovorimo šta će ići u koj

    List<StudentTermin> findByTerminId(Long terminId);

    List<StudentTermin> findByStudentId(Long studentId);

    StudentTermin findByTerminIdAndStudentId(Long terminId, Long studentId);

    boolean existsByTerminIdAndStudentId(Long terminId, Long studentId);

    boolean existsByTerminIdAndUlazakIsNotNull(Long terminId);

    void deleteAllByTerminId(Long terminId);

    long countByTerminId(Long terminId);

    long countByTerminIdAndUlazakIsNotNull(Long terminId);

    long countByTerminIdAndPredajaIsNotNull(Long terminId);

    long countByTerminIdAndUlazakIsNull(Long terminId);

    @Transactional
    void deleteByTerminIdAndStudentId(Long terminId, Long studentId);


    // da li je student vec prijavljen na bilo koji termin zadate provere
    @Query("select count(st) > 0 from StudentTermin st where st.student.id = :studentId and st.termin.provera.id = :proveraId and st.termin.id != :terminId")
    boolean existsPrijavaZaProveru(@Param("studentId") Long studentId, @Param("proveraId") Long proveraId, @Param("terminId") Long terminId);

    @Query("select st from StudentTermin st join fetch st.student s where st.termin.id = :terminId order by s.prezime, s.ime")
    List<StudentTermin> findAllForMonitoring(@Param("terminId") Long terminId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Transactional
    @Query("update StudentTermin st set st.status = StatusPolaganja.PRIJAVLJEN where st.termin.id = :terminId and st.student.id = :studentId")
    void updateStatusPrijavljen(@Param("terminId") Long terminId, @Param("studentId") Long studentId);
}
