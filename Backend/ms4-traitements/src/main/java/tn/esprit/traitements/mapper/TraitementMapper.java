package tn.esprit.traitements.mapper;

import tn.esprit.traitements.dto.*;
import tn.esprit.traitements.entity.Prescription;
import tn.esprit.traitements.entity.Prise;
import tn.esprit.traitements.entity.Rappel;
import tn.esprit.traitements.entity.Traitement;

/** Conversion entre les entites JPA et les DTO de l'API (comme CandidatMapper dans l'atelier). */
public final class TraitementMapper {

    private TraitementMapper() {
    }

    // ---------- Traitement ----------
    public static Traitement toEntity(TraitementRequest request) {
        return Traitement.builder()
                .patientId(request.patientId())
                .medecinId(request.medecinId())
                .dateDebut(request.dateDebut())
                .dateFin(request.dateFin())
                .statut(request.statut())
                .build();
    }

    public static TraitementResponse toResponse(Traitement t) {
        return new TraitementResponse(t.getId(), t.getPatientId(), t.getMedecinId(),
                t.getDateDebut(), t.getDateFin(), t.getStatut());
    }

    // ---------- Prescription ----------
    public static Prescription toEntity(PrescriptionRequest request) {
        return Prescription.builder()
                .medicamentId(request.medicamentId())
                .posologie(request.posologie())
                .frequenceParJour(request.frequenceParJour())
                .heuresPrise(request.heuresPrise())
                .build();
    }

    public static PrescriptionResponse toResponse(Prescription p) {
        return new PrescriptionResponse(p.getId(), p.getMedicamentId(), p.getPosologie(),
                p.getFrequenceParJour(), p.getHeuresPrise(), p.getTraitementId(), p.getMedicament());
    }

    // ---------- Prise ----------
    public static Prise toEntity(PriseRequest request) {
        return Prise.builder()
                .datePrevue(request.datePrevue())
                .datePrise(request.datePrise())
                .statut(request.statut())
                .build();
    }

    public static PriseResponse toResponse(Prise p) {
        return new PriseResponse(p.getId(), p.getDatePrevue(), p.getDatePrise(), p.getStatut(),
                p.getPrescriptionId());
    }

    // ---------- Rappel ----------
    public static Rappel toEntity(RappelRequest request) {
        return Rappel.builder()
                .patientId(request.patientId())
                .type(request.type())
                .dateEnvoi(request.dateEnvoi())
                .message(request.message())
                .envoye(request.envoye())
                .build();
    }

    public static RappelResponse toResponse(Rappel r) {
        return new RappelResponse(r.getId(), r.getPatientId(), r.getType(), r.getDateEnvoi(),
                r.getMessage(), r.isEnvoye(), r.getPriseId());
    }
}
