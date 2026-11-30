package ma.ensakhouribga.smartcampus.blocage;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import ma.ensakhouribga.smartcampus.espace.Espace;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface BlocageRepository extends JpaRepository<Blocage, Long> {

    @Query("""
            select case when count(b) > 0 then true else false end
            from Blocage b
            where b.espace.id = :espaceId
              and b.leveLe is null
              and b.debut < :fin
              and b.fin > :debut
            """)
    boolean existeBlocageActif(
            @Param("espaceId") Long espaceId,
            @Param("debut") LocalDateTime debut,
            @Param("fin") LocalDateTime fin);

    List<Blocage> findByEspaceIdOrderByDebutAsc(Long espaceId);

    @Query("""
            select b from Blocage b
            where b.espace.id = :espaceId
              and b.leveLe is null
              and b.debut < :fin
              and b.fin > :debut
            order by b.debut
            """)
    List<Blocage> trouverActifsChevauchant(
            @Param("espaceId") Long espaceId,
            @Param("debut") LocalDateTime debut,
            @Param("fin") LocalDateTime fin);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Blocage b where b.id = :id")
    Optional<Blocage> trouverPourLever(@Param("id") Long id);
}
