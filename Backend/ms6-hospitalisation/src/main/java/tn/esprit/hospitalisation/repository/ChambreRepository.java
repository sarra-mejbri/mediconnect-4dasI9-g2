package tn.esprit.hospitalisation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.hospitalisation.entity.Chambre;

import java.util.List;

public interface ChambreRepository extends JpaRepository<Chambre, Long> {
    List<Chambre> findByServiceIgnoreCase(String service);
    boolean existsByNumero(String numero);
    boolean existsByNumeroAndIdNot(String numero, Long id);
}
