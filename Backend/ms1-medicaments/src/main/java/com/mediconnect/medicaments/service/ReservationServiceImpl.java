package com.mediconnect.medicaments.service;

import com.mediconnect.medicaments.entity.Reservation;
import com.mediconnect.medicaments.entity.StatutReservation;
import com.mediconnect.medicaments.entity.Stock;
import com.mediconnect.medicaments.producer.MedicamentProducer;
import com.mediconnect.medicaments.repository.ReservationRepository;
import com.mediconnect.medicaments.repository.StockRepository;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@AllArgsConstructor
public class ReservationServiceImpl implements IReservationService {

    ReservationRepository reservationRepository;
    StockRepository stockRepository;
    MedicamentProducer medicamentProducer;

    @Override
    @Transactional
    public Reservation addReservation(Reservation reservation, Long idStock) {
        verifierQuantite(reservation);

        // Ligne verrouillée jusqu'au commit : deux clics rapides ne créent pas deux réservations
        Stock stock = stockRepository.findWithLockById(idStock)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Stock introuvable"));

        // Une seule réservation active par patient pour le même médicament dans la même pharmacie
        if (reservationRepository.existsByPatientIdAndStockIdAndStatutIn(reservation.getPatientId(), idStock,
                List.of(StatutReservation.EN_ATTENTE, StatutReservation.CONFIRMEE))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Vous avez déjà une réservation en cours pour ce médicament dans cette pharmacie.");
        }

        // Vérification de la disponibilité du stock
        if (stock.getQuantite() < reservation.getQuantite()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Stock insuffisant ! Quantité disponible : " + stock.getQuantite());
        }

        // Décrémenter le stock
        boolean etaitFaible = stock.estFaible();
        stock.setQuantite(stock.getQuantite() - reservation.getQuantite());
        stockRepository.save(stock);

        // Affecter le stock à la réservation
        reservation.setId(null); // toujours une nouvelle réservation
        reservation.setStock(stock);
        reservation.setStatut(StatutReservation.EN_ATTENTE);

        Reservation enregistree = reservationRepository.save(reservation);
        medicamentProducer.envoyerReservationCreee(enregistree);
        if (!etaitFaible && stock.estFaible()) {
            medicamentProducer.envoyerStockFaible(stock); // le stock vient de passer sous le seuil
        }
        return enregistree;
    }

    private void verifierQuantite(Reservation reservation) {
        if (reservation.getQuantite() < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La quantité doit être d'au moins 1.");
        }
    }

    /** Modifie le patient ou la quantité (le stock suit) ; le statut se change avec changerStatutReservation */
    @Override
    @Transactional
    public Reservation updateReservation(Reservation reservation) {
        verifierQuantite(reservation);
        Reservation existante = reservationRepository.findWithLockById(reservation.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable"));
        if (reservation.getStatut() != null && reservation.getStatut() != existante.getStatut()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Le statut se modifie avec changer-statut.");
        }

        int difference = reservation.getQuantite() - existante.getQuantite();
        if (difference != 0) {
            Stock stock = existante.getStock();
            if (!existante.getStatut().peutPasserA(StatutReservation.ANNULEE)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette réservation est terminée.");
            }
            if (stock.getQuantite() < difference) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Stock insuffisant ! Quantité disponible : " + stock.getQuantite());
            }
            boolean etaitFaible = stock.estFaible();
            stock.setQuantite(stock.getQuantite() - difference);
            stockRepository.save(stock);
            existante.setQuantite(reservation.getQuantite());
            if (!etaitFaible && stock.estFaible()) {
                medicamentProducer.envoyerStockFaible(stock);
            }
        }
        if (reservation.getPatientId() != null) {
            existante.setPatientId(reservation.getPatientId());
        }
        return reservationRepository.save(existante);
    }

    @Override
    public Reservation retrieveReservation(Long id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable"));
    }

    @Override
    public List<Reservation> retrieveAllReservations() {
        return reservationRepository.findAll();
    }

    @Override
    @Transactional
    public void deleteReservation(Long id) {
        Reservation reservation = reservationRepository.findById(id).orElse(null);
        if (reservation != null) {
            // Restituer le stock si la réservation était active
            if (reservation.getStatut() == StatutReservation.EN_ATTENTE || reservation.getStatut() == StatutReservation.CONFIRMEE) {
                Stock stock = reservation.getStock();
                if (stock != null) {
                    stock.setQuantite(stock.getQuantite() + reservation.getQuantite());
                    stockRepository.save(stock);
                }
            }
            reservationRepository.deleteById(id);
        }
    }

    @Override
    @Transactional
    public Reservation changerStatutReservation(Long idReservation, StatutReservation nouveauStatut) {
        Reservation reservation = reservationRepository.findWithLockById(idReservation)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable"));

        if (!reservation.getStatut().peutPasserA(nouveauStatut)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Changement impossible : la réservation est " + reservation.getStatut() + ".");
        }

        // Si annulation, restituer la quantité au stock
        if (nouveauStatut == StatutReservation.ANNULEE) {
            Stock stock = reservation.getStock();
            if (stock != null) {
                stock.setQuantite(stock.getQuantite() + reservation.getQuantite());
                stockRepository.save(stock);
            }
        }

        reservation.setStatut(nouveauStatut);
        return reservationRepository.save(reservation);
    }

    @Override
    public List<Reservation> getReservationsByPatient(String patientId) {
        return reservationRepository.findByPatientId(patientId);
    }

    @Override
    public List<Reservation> getReservationsByStatut(StatutReservation statut) {
        return reservationRepository.findByStatut(statut);
    }
}
