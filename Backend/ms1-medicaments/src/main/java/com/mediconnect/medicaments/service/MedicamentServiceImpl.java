package com.mediconnect.medicaments.service;

import com.mediconnect.medicaments.entity.Medicament;
import com.mediconnect.medicaments.repository.MedicamentRepository;
import lombok.AllArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static com.mediconnect.medicaments.config.RedisCacheConfig.MEDICAMENT;
import static com.mediconnect.medicaments.config.RedisCacheConfig.MEDICAMENTS;

@Service
@AllArgsConstructor
public class MedicamentServiceImpl implements IMedicamentService {

    MedicamentRepository medicamentRepository;

    @Override
    @CacheEvict(cacheNames = {MEDICAMENT, MEDICAMENTS}, allEntries = true)
    public Medicament addMedicament(Medicament medicament) {
        return medicamentRepository.save(medicament);
    }

    @Override
    @CacheEvict(cacheNames = {MEDICAMENT, MEDICAMENTS}, allEntries = true)
    public Medicament updateMedicament(Medicament medicament) {
        return medicamentRepository.save(medicament);
    }

    @Override
    @Cacheable(MEDICAMENT)
    public Medicament retrieveMedicament(Long id) {
        return medicamentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Médicament introuvable"));
    }

    @Override
    @Cacheable(MEDICAMENTS)
    public List<Medicament> retrieveAllMedicaments() {
        return medicamentRepository.findAll();
    }

    @Override
    @CacheEvict(cacheNames = {MEDICAMENT, MEDICAMENTS}, allEntries = true)
    public void deleteMedicament(Long id) {
        medicamentRepository.deleteById(id);
    }

    @Override
    public List<Medicament> searchMedicamentsByNom(String nom) {
        return medicamentRepository.findByNomContaining(nom);
    }

    @Override
    public List<Medicament> getMedicamentsByForme(String forme) {
        return medicamentRepository.findByForme(forme);
    }
}
