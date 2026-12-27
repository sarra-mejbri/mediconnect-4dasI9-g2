package com.mediconnect.medicaments.controller;

import com.mediconnect.medicaments.entity.Reservation;
import com.mediconnect.medicaments.entity.StatutReservation;
import com.mediconnect.medicaments.security.UtilisateurConnecte;
import com.mediconnect.medicaments.service.IReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "4. Gestion des Réservations")
@RestController
@AllArgsConstructor
@RequestMapping("/api/reservations")
public class ReservationController {

    IReservationService reservationService;
    UtilisateurConnecte utilisateur;

    @Operation(summary = "Ajouter une réservation sur un stock donné")
    @PreAuthorize("hasAnyRole('PATIENT','PHARMACIEN','ADMIN')")
    @PostMapping("/add/{idStock}")
    public Reservation addReservation(
            @RequestBody Reservation reservation,
            @PathVariable("idStock") Long idStock) {
        utilisateur.verifierAcces(reservation.getPatientId());
        return reservationService.addReservation(reservation, idStock);
    }

    @Operation(summary = "Mettre à jour une réservation")
    @PreAuthorize("hasAnyRole('PHARMACIEN','ADMIN')")
    @PutMapping("/update")
    public Reservation updateReservation(@RequestBody Reservation reservation) {
        return reservationService.updateReservation(reservation);
    }

    @Operation(summary = "Récupérer une réservation par son ID")
    @PreAuthorize("hasAnyRole('PATIENT','PHARMACIEN','ADMIN')")
    @GetMapping("/get/{id}")
    public Reservation retrieveReservation(@PathVariable("id") Long id) {
        Reservation reservation = reservationService.retrieveReservation(id);
        if (reservation != null) utilisateur.verifierAcces(reservation.getPatientId());
        return reservation;
    }

    @Operation(summary = "Récupérer toutes les réservations")
    @PreAuthorize("hasAnyRole('PHARMACIEN','ADMIN')")
    @GetMapping("/all")
    public List<Reservation> retrieveAllReservations() {
        return reservationService.retrieveAllReservations();
    }

    @Operation(summary = "Supprimer une réservation par son ID")
    @PreAuthorize("hasAnyRole('PHARMACIEN','ADMIN')")
    @DeleteMapping("/delete/{id}")
    public void deleteReservation(@PathVariable("id") Long id) {
        reservationService.deleteReservation(id);
    }

    @Operation(summary = "Changer le statut d'une réservation (EN_ATTENTE, CONFIRMEE, RETIREE, ANNULEE)")
    @PreAuthorize("hasAnyRole('PATIENT','PHARMACIEN','ADMIN')")
    @PutMapping("/changer-statut/{id}/{statut}")
    public Reservation changerStatutReservation(
            @PathVariable("id") Long id,
            @PathVariable("statut") StatutReservation statut) {
        if (utilisateur.estPatient()) {
            // Un patient peut seulement annuler sa propre reservation
            Reservation reservation = reservationService.retrieveReservation(id);
            if (reservation != null) utilisateur.verifierAcces(reservation.getPatientId());
            boolean dejaRetiree = reservation != null && reservation.getStatut() == StatutReservation.RETIREE;
            if (statut != StatutReservation.ANNULEE || dejaRetiree) throw new AccessDeniedException("Action reservee a la pharmacie");
        }
        return reservationService.changerStatutReservation(id, statut);
    }

    @Operation(summary = "Récupérer les réservations d'un patient (Keyword)")
    @PreAuthorize("hasAnyRole('PATIENT','PHARMACIEN','ADMIN')")
    @GetMapping("/patient/{patientId}")
    public List<Reservation> getReservationsByPatient(@PathVariable("patientId") String patientId) {
        utilisateur.verifierAcces(patientId);
        return reservationService.getReservationsByPatient(patientId);
    }

    @Operation(summary = "Récupérer les réservations par statut (Keyword)")
    @PreAuthorize("hasAnyRole('PHARMACIEN','ADMIN')")
    @GetMapping("/statut/{statut}")
    public List<Reservation> getReservationsByStatut(@PathVariable("statut") StatutReservation statut) {
        return reservationService.getReservationsByStatut(statut);
    }
}
