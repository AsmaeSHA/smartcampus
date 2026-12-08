package ma.ensakhouribga.smartcampus.reservation;

import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    long countByStatut(StatutReservation statut);

    long countByStatutAndDebutGreaterThanEqualAndDebutLessThan(
            StatutReservation statut, LocalDateTime debutInclus, LocalDateTime debutExclus);

    @Query("""
            select year(r.debut) as annee,
                   month(r.debut) as mois,
                   count(r.id) as nombreReservations
            from Reservation r
            where r.debut >= :debut and r.debut < :fin
            group by year(r.debut), month(r.debut)
            order by year(r.debut), month(r.debut)
            """)
    List<StatistiquesParMois> compterParMois(
            @Param("debut") LocalDateTime debut, @Param("fin") LocalDateTime fin);

    @Query("""
            select r.espace.id as espaceId,
                   r.espace.nom as nomEspace,
                   count(r.id) as nombreReservations
            from Reservation r
            where r.debut >= :debut and r.debut < :fin
            group by r.espace.id, r.espace.nom
            order by count(r.id) desc, r.espace.nom asc
            """)
    List<StatistiquesParEspace> compterParEspace(
            @Param("debut") LocalDateTime debut, @Param("fin") LocalDateTime fin);

    @Query("""
            select r.statut as statut, count(r.id) as nombreReservations
            from Reservation r
            where r.debut >= :debut and r.debut < :fin
            group by r.statut
            order by r.statut
            """)
    List<StatistiquesParStatut> compterParStatut(
            @Param("debut") LocalDateTime debut, @Param("fin") LocalDateTime fin);

    interface StatistiquesParMois {
        Integer getAnnee();
        Integer getMois();
        Long getNombreReservations();
    }

    interface StatistiquesParEspace {
        Long getEspaceId();
        String getNomEspace();
        Long getNombreReservations();
    }

    interface StatistiquesParStatut {
        StatutReservation getStatut();
        Long getNombreReservations();
    }

    @Query("""
            select case when count(r) > 0 then true else false end
            from Reservation r
            where r.espace.id = :espaceId
              and r.statut in :statuts
              and r.debut < :fin
              and r.fin > :debut
            """)
    boolean existeChevauchement(
            @Param("espaceId") Long espaceId,
            @Param("statuts") List<StatutReservation> statuts,
            @Param("debut") LocalDateTime debut,
            @Param("fin") LocalDateTime fin);

    @Query("""
            select r from Reservation r
            where r.espace.id = :espaceId
              and r.statut = ma.ensakhouribga.smartcampus.reservation.StatutReservation.CONFIRMEE
              and r.debut < :fin
              and r.fin > :debut
            order by r.debut
            """)
    List<Reservation> trouverConfirmeesChevauchant(
            @Param("espaceId") Long espaceId,
            @Param("debut") LocalDateTime debut,
            @Param("fin") LocalDateTime fin);

    @Query("""
            select case when count(r) > 0 then true else false end
            from Reservation r
            where r.espace.id = :espaceId
              and r.id <> :reservationId
              and r.statut = ma.ensakhouribga.smartcampus.reservation.StatutReservation.CONFIRMEE
              and r.debut < :fin
              and r.fin > :debut
            """)
    boolean existeAutreConfirmeeChevauchante(
            @Param("espaceId") Long espaceId,
            @Param("reservationId") Long reservationId,
            @Param("debut") LocalDateTime debut,
            @Param("fin") LocalDateTime fin);

    /** R9 : les autres demandes en attente du même espace qui chevauchent le créneau validé. */
    @Query("""
            select r from Reservation r
            where r.espace.id = :espaceId
              and r.id <> :reservationId
              and r.statut = ma.ensakhouribga.smartcampus.reservation.StatutReservation.EN_ATTENTE
              and r.debut < :fin
              and r.fin > :debut
            order by r.debut
            """)
    List<Reservation> trouverAutresEnAttenteChevauchant(
            @Param("espaceId") Long espaceId,
            @Param("reservationId") Long reservationId,
            @Param("debut") LocalDateTime debut,
            @Param("fin") LocalDateTime fin);

    /** Onglet admin « Réservations » : filtre par statut, les plus proches d'abord. */
    List<Reservation> findByStatutOrderByDebutAsc(StatutReservation statut);

    List<Reservation> findAllByOrderByDebutDesc();

    /** SC-131 : réservations d'un statut dont l'heure de fin est passée. */
    List<Reservation> findByStatutAndFinBefore(StatutReservation statut, LocalDateTime fin);

    List<Reservation> findByDemandeurIdOrderByCreeLeDesc(Long demandeurId);

    List<Reservation> findAllByOrderByCreeLeDesc();

    List<Reservation> findByEspaceIdAndStatutInAndDebutLessThanAndFinGreaterThanOrderByDebutAsc(
            Long espaceId, List<StatutReservation> statuts, LocalDateTime finJournee, LocalDateTime debutJournee);

    Optional<Reservation> findByIdAndDemandeurId(Long id, Long demandeurId);

    List<Reservation> findByEspaceIdAndStatutOrderByDebutAsc(Long espaceId, StatutReservation statut);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Reservation r where r.id = :id")
    Optional<Reservation> trouverPourDecision(@Param("id") Long id);
}
