package com.mediconnect.medicaments;

import com.mediconnect.medicaments.entity.Medicament;
import com.mediconnect.medicaments.entity.Pharmacie;
import com.mediconnect.medicaments.repository.MedicamentRepository;
import com.mediconnect.medicaments.repository.PharmacieRepository;
import com.mediconnect.medicaments.service.IMedicamentService;
import com.mediconnect.medicaments.service.IPharmacieService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Regles du cache, avec un cache en memoire a la place de Redis.
 * La base est modifiee directement par le repository (sans passer par le service) :
 * si l'ancienne valeur est encore renvoyee, elle vient bien du cache.
 */
@SpringBootTest(properties = {"spring.cache.type=simple", "spring.datasource.url=jdbc:h2:mem:ms1cache;MODE=MySQL;DB_CLOSE_DELAY=-1"})
class CacheCatalogueTest {

    @Autowired IMedicamentService medicamentService;
    @Autowired IPharmacieService pharmacieService;
    @Autowired MedicamentRepository medicaments;
    @Autowired PharmacieRepository pharmacies;
    @Autowired CacheManager caches;

    Long medicament;
    Long pharmacie;

    @BeforeEach
    void preparer() {
        caches.getCacheNames().forEach(nom -> caches.getCache(nom).clear());
        medicaments.deleteAll();
        pharmacies.deleteAll();
        medicament = medicaments.save(medicament(null, "Doliprane")).getId();
        pharmacie = pharmacies.save(pharmacie(null, "Centrale")).getId();
    }

    private Medicament medicament(Long id, String nom) {
        return new Medicament(id, nom, "500mg", "Comprime", false, List.of());
    }

    private Pharmacie pharmacie(Long id, String nom) {
        return new Pharmacie(id, nom, "Rue 1", "Tunis", "71", List.of());
    }

    @Test
    void laDeuxiemeLectureVientDuCache() {
        medicamentService.retrieveMedicament(medicament);
        medicamentService.retrieveAllMedicaments();
        pharmacieService.retrievePharmacie(pharmacie);
        pharmacieService.retrieveAllPharmacies();

        medicaments.save(medicament(medicament, "Change en base"));
        pharmacies.save(pharmacie(pharmacie, "Change en base"));

        assertThat(medicamentService.retrieveMedicament(medicament).getNom()).isEqualTo("Doliprane");
        assertThat(medicamentService.retrieveAllMedicaments().get(0).getNom()).isEqualTo("Doliprane");
        assertThat(pharmacieService.retrievePharmacie(pharmacie).getNom()).isEqualTo("Centrale");
        assertThat(pharmacieService.retrieveAllPharmacies().get(0).getNom()).isEqualTo("Centrale");
    }

    @Test
    void ajouterModifierOuSupprimerUnMedicamentVideLeCache() {
        medicamentService.retrieveMedicament(medicament);
        medicamentService.retrieveAllMedicaments();

        medicamentService.updateMedicament(medicament(medicament, "Efferalgan"));
        assertThat(medicamentService.retrieveMedicament(medicament).getNom()).isEqualTo("Efferalgan");
        assertThat(medicamentService.retrieveAllMedicaments()).extracting(Medicament::getNom).containsExactly("Efferalgan");

        medicamentService.addMedicament(medicament(null, "Smecta"));
        assertThat(medicamentService.retrieveAllMedicaments()).hasSize(2);

        medicamentService.deleteMedicament(medicament);
        assertThat(medicamentService.retrieveAllMedicaments()).hasSize(1);
        assertThatThrownBy(() -> medicamentService.retrieveMedicament(medicament)).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void ajouterModifierOuSupprimerUnePharmacieVideLeCache() {
        pharmacieService.retrievePharmacie(pharmacie);
        pharmacieService.retrieveAllPharmacies();

        pharmacieService.updatePharmacie(pharmacie(pharmacie, "El Manar"));
        assertThat(pharmacieService.retrievePharmacie(pharmacie).getNom()).isEqualTo("El Manar");
        assertThat(pharmacieService.retrieveAllPharmacies()).extracting(Pharmacie::getNom).containsExactly("El Manar");

        pharmacieService.addPharmacie(pharmacie(null, "Liberte"));
        assertThat(pharmacieService.retrieveAllPharmacies()).hasSize(2);

        pharmacieService.deletePharmacie(pharmacie);
        assertThat(pharmacieService.retrieveAllPharmacies()).hasSize(1);
        assertThatThrownBy(() -> pharmacieService.retrievePharmacie(pharmacie)).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void uneFicheIntrouvableNEstPasGardeeEnCache() {
        assertThatThrownBy(() -> medicamentService.retrieveMedicament(999999L)).isInstanceOf(ResponseStatusException.class);
        assertThat(caches.getCache("medicament").get(999999L)).isNull();
    }
}
