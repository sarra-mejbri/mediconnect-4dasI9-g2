package tn.esprit.hospitalisation.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.hospitalisation.entity.Chambre;

import java.util.List;
import java.util.Optional;

public interface ChambreRepository extends JpaRepository<Chambre, Long> {
    List<Chambre> findByServiceIgnoreCase(String service);
    boolean existsByNumero(String numero);

    /** Verrouille la chambre : deux attributions simultanees ne peuvent pas passer toutes les deux */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Chambre c where c.id = :id")
    Optional<Chambre> findByIdForUpdate(@Param("id") Long id);

    boolean existsByNumeroAndIdNot(String numero, Long id);
}
