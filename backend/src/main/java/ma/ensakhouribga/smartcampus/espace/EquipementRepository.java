package ma.ensakhouribga.smartcampus.espace;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EquipementRepository extends JpaRepository<EquipementEspace, Long> {

    List<EquipementEspace> findByEspaceIdOrderByNomAsc(Long espaceId);

    Optional<EquipementEspace> findByIdAndEspaceId(Long id, Long espaceId);

    boolean existsByEspaceIdAndNomIgnoreCase(Long espaceId, String nom);

    boolean existsByEspaceIdAndNomIgnoreCaseAndIdNot(Long espaceId, String nom, Long id);
}
