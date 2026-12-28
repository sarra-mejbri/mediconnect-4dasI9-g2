package com.mediconnect.medicaments.service;

import com.mediconnect.medicaments.entity.Pharmacie;
import com.mediconnect.medicaments.repository.PharmacieRepository;
import lombok.AllArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static com.mediconnect.medicaments.config.RedisCacheConfig.PHARMACIE;
import static com.mediconnect.medicaments.config.RedisCacheConfig.PHARMACIES;

@Service
@AllArgsConstructor
public class PharmacieServiceImpl implements IPharmacieService {

    PharmacieRepository pharmacieRepository;

    @Override
    @CacheEvict(cacheNames = {PHARMACIE, PHARMACIES}, allEntries = true)
    public Pharmacie addPharmacie(Pharmacie pharmacie) {
        return pharmacieRepository.save(pharmacie);
    }

    @Override
    @CacheEvict(cacheNames = {PHARMACIE, PHARMACIES}, allEntries = true)
    public Pharmacie updatePharmacie(Pharmacie pharmacie) {
        return pharmacieRepository.save(pharmacie);
    }

    @Override
    @Cacheable(PHARMACIE)
    public Pharmacie retrievePharmacie(Long id) {
        return pharmacieRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pharmacie introuvable"));
    }

    @Override
    @Cacheable(PHARMACIES)
    public List<Pharmacie> retrieveAllPharmacies() {
        return pharmacieRepository.findAll();
    }

    @Override
    @CacheEvict(cacheNames = {PHARMACIE, PHARMACIES}, allEntries = true)
    public void deletePharmacie(Long id) {
        pharmacieRepository.deleteById(id);
    }

    @Override
    public List<Pharmacie> getPharmaciesByVille(String ville) {
        return pharmacieRepository.findByVille(ville);
    }
}
