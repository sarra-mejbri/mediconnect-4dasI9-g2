package tn.esprit.hospitalisation.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.hospitalisation.entity.Chambre;
import tn.esprit.hospitalisation.enums.StatutSejour;
import tn.esprit.hospitalisation.exception.ConflictException;
import tn.esprit.hospitalisation.exception.ResourceNotFoundException;
import tn.esprit.hospitalisation.repository.ChambreRepository;
import tn.esprit.hospitalisation.repository.SejourRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ChambreService {

    private final ChambreRepository repository;
    private final SejourRepository sejourRepository;

    @Transactional
    public Chambre create(Chambre c) {
        c.setId(null);
        if (repository.existsByNumero(c.getNumero())) {
            throw new ConflictException("Une chambre avec le numéro " + c.getNumero() + " existe déjà");
        }
        return repository.save(c);
    }

    public List<Chambre> findAll(String service) {
        return service == null ? repository.findAll() : repository.findByServiceIgnoreCase(service);
    }

    public Chambre findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Chambre", id));
    }

    /** A appeler dans une transaction, avant d'attribuer la chambre */
    public Chambre findByIdForUpdate(Long id) {
        return repository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Chambre", id));
    }

    public List<Chambre> findAvailable(String service) {
        return findAll(service).stream()
                .filter(c -> !isOccupied(c.getId()))
                .toList();
    }

    public boolean isOccupied(Long chambreId) {
        return sejourRepository.existsByChambre_IdAndStatut(chambreId, StatutSejour.EN_COURS);
    }

    @Transactional
    public Chambre update(Long id, Chambre data) {
        Chambre c = findById(id);
        if (repository.existsByNumeroAndIdNot(data.getNumero(), id)) {
            throw new ConflictException("Une chambre avec le numéro " + data.getNumero() + " existe déjà");
        }
        c.setNumero(data.getNumero());
        c.setService(data.getService());
        c.setType(data.getType());
        return repository.save(c);
    }

    @Transactional
    public void delete(Long id) {
        Chambre c = findById(id);
        if (sejourRepository.existsByChambre_Id(id)) {
            throw new ConflictException("La chambre " + c.getNumero() + " a des séjours enregistrés et ne peut pas être supprimée");
        }
        repository.delete(c);
    }
}
