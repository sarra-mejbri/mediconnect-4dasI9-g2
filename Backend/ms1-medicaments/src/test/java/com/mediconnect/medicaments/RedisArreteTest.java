package com.mediconnect.medicaments;

import com.mediconnect.medicaments.entity.Medicament;
import com.mediconnect.medicaments.service.IMedicamentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.cache.RedisCacheManager;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Vrai cache Redis configure, mais aucun serveur ne repond (port 1) : MS1 continue avec la base. */
@SpringBootTest(properties = {"spring.cache.type=redis", "spring.data.redis.port=1", "spring.data.redis.timeout=500ms",
        "spring.datasource.url=jdbc:h2:mem:ms1redis;MODE=MySQL;DB_CLOSE_DELAY=-1"})
class RedisArreteTest {

    @Autowired IMedicamentService service;
    @Autowired CacheManager caches;

    @Test
    void redisArreteNeBloqueNiLesLecturesNiLesEcritures() {
        assertThat(caches).isInstanceOf(RedisCacheManager.class);
        Medicament ajoute = service.addMedicament(new Medicament(null, "Doliprane", "500mg", "Comprime", false, List.of()));
        assertThat(service.retrieveMedicament(ajoute.getId()).getNom()).isEqualTo("Doliprane");
        assertThat(service.retrieveAllMedicaments()).hasSize(1);
        service.deleteMedicament(ajoute.getId());
        assertThat(service.retrieveAllMedicaments()).isEmpty();
    }
}
