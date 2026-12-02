package ma.ensakhouribga.smartcampus.espace;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import ma.ensakhouribga.smartcampus.blocage.BlocageRepository;
import ma.ensakhouribga.smartcampus.reservation.ReservationRepository;
import ma.ensakhouribga.smartcampus.reservation.StatutReservation;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * SC-202 : recherche des espaces selon plusieurs critères combinables.
 * Seuls les espaces actifs sont proposés (un espace en maintenance ou archivé n'est pas réservable, R3).
 */
@Service
public class RechercheEspaceService {

    private static final List<StatutReservation> OCCUPE = List.of(StatutReservation.CONFIRMEE);

    private final EspaceRepository espaces;
    private final EquipementRepository equipements;
    private final ReservationRepository reservations;
    private final BlocageRepository blocages;

    public RechercheEspaceService(EspaceRepository espaces, EquipementRepository equipements,
                                  ReservationRepository reservations, BlocageRepository blocages) {
        this.espaces = espaces;
        this.equipements = equipements;
        this.reservations = reservations;
        this.blocages = blocages;
    }

    /**
     * @param type        type d'espace (facultatif)
     * @param equipement  nom ou partie du nom d'un équipement, sans tenir compte des majuscules (facultatif)
     * @param quantiteMin quantité minimale de cet équipement (facultatif, demande un équipement)
     * @param debut       début du créneau souhaité (facultatif, avec fin)
     * @param fin         fin du créneau souhaité (facultatif, avec début)
     */
    @Transactional(readOnly = true)
    public List<EspaceResume> rechercher(TypeEspace type, String equipement, Integer quantiteMin,
                                         LocalDateTime debut, LocalDateTime fin) {
        String nomEquipement = (equipement == null || equipement.isBlank())
                ? null
                : equipement.trim().toLowerCase(Locale.ROOT);
        valider(nomEquipement, quantiteMin, debut, fin);
        int minimum = quantiteMin == null ? 1 : quantiteMin;

        return espaces.findByStatut(StatutEspace.ACTIVE, Sort.by("code")).stream()
                .filter(espace -> type == null || espace.getTypeEspace() == type)
                .filter(espace -> nomEquipement == null || possede(espace.getId(), nomEquipement, minimum))
                .filter(espace -> debut == null || estLibre(espace.getId(), debut, fin))
                .map(EspaceResume::depuis)
                .toList();
    }

    private boolean possede(Long espaceId, String nomEquipement, int minimum) {
        return equipements.findByEspaceIdOrderByNomAsc(espaceId).stream()
                .anyMatch(e -> e.getNom().toLowerCase(Locale.ROOT).contains(nomEquipement)
                        && e.getQuantite() >= minimum);
    }

    /** Libre = ni réservation confirmée ni blocage actif sur le créneau (R12 : on ne dit pas qui l'occupe). */
    private boolean estLibre(Long espaceId, LocalDateTime debut, LocalDateTime fin) {
        return !reservations.existeChevauchement(espaceId, OCCUPE, debut, fin)
                && !blocages.existeBlocageActif(espaceId, debut, fin);
    }

    private void valider(String nomEquipement, Integer quantiteMin, LocalDateTime debut, LocalDateTime fin) {
        if ((debut == null) != (fin == null)) {
            throw new RechercheInvalideException("Indiquez le début et la fin du créneau");
        }
        if (debut != null && !fin.isAfter(debut)) {
            throw new RechercheInvalideException("La fin du créneau doit être après le début");
        }
        if (quantiteMin != null && quantiteMin < 1) {
            throw new RechercheInvalideException("La quantité minimale doit être au moins 1");
        }
        if (quantiteMin != null && nomEquipement == null) {
            throw new RechercheInvalideException("Choisissez un équipement pour indiquer une quantité");
        }
    }
}