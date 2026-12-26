package tn.esprit.traitements;

import org.junit.jupiter.api.Test;
import tn.esprit.traitements.dto.PriseResponse;
import tn.esprit.traitements.dto.TraitementRequest;
import tn.esprit.traitements.entity.Prescription;
import tn.esprit.traitements.entity.Prise;
import tn.esprit.traitements.entity.Traitement;
import tn.esprit.traitements.enums.StatutPrise;
import tn.esprit.traitements.mapper.TraitementMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Test unitaire du mapper (sans Spring). */
class TraitementMapperTest {

    @Test
    void requestVersEntite() {
        TraitementRequest request = new TraitementRequest("P001", "M002", LocalDate.of(2026, 12, 26), null, null);

        Traitement t = TraitementMapper.toEntity(request);

        assertThat(t.getId()).isNull();
        assertThat(t.getPatientId()).isEqualTo("P001");
        assertThat(t.getMedecinId()).isEqualTo("M002");
        assertThat(t.getDateFin()).isNull();
    }

    @Test
    void priseVersResponseAvecIdDeLaPrescription() {
        Prescription prescription = Prescription.builder().id(5L).build();
        Prise prise = Prise.builder()
                .id(9L)
                .datePrevue(LocalDateTime.of(2026, 12, 26, 8, 0))
                .statut(StatutPrise.PREVUE)
                .prescription(prescription)
                .build();

        PriseResponse response = TraitementMapper.toResponse(prise);

        assertThat(response.id()).isEqualTo(9L);
        assertThat(response.prescriptionId()).isEqualTo(5L);
        assertThat(response.statut()).isEqualTo(StatutPrise.PREVUE);
    }
}
