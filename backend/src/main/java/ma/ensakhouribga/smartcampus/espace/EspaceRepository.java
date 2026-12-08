
package ma.ensakhouribga.smartcampus.espace;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EspaceRepository extends JpaRepository<Espace, Long> {

    long countByStatut(StatutEspace statut);

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long id);

    Optional<Espace> findByCode(String code);

    List<Espace> findByStatutIn(List<StatutEspace> statuts, Sort sort);

    List<Espace> findByStatut(StatutEspace statut, Sort sort);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Espace e where e.id = :id")
    Optional<Espace> trouverPourBlocage(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Espace e where e.id = :id")
    Optional<Espace> verrouillerParId(@Param("id") Long id);
}
