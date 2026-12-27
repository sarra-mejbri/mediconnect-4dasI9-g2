package tn.esprit.hospitalisation.dto;

/** Corps envoye a MS3 (POST /api/appointments) */
public record RendezVousRequest(String patientId, Long creneauId, String motif) {
}
