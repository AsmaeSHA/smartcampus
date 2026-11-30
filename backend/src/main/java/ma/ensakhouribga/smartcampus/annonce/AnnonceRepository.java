package ma.ensakhouribga.smartcampus.annonce;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnnonceRepository extends JpaRepository<Annonce, Long> {

    List<Annonce> findAllByOrderByCreeLeDesc();

    List<Annonce> findAllByOrderByPublieeLeDesc();
}
