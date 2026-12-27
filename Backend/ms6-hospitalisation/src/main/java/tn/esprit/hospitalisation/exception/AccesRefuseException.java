package tn.esprit.hospitalisation.exception;

/** Un patient tente d'acceder aux donnees d'un autre patient (-> 403) */
public class AccesRefuseException extends RuntimeException {
    public AccesRefuseException() {
        super("Accès refusé : ces données appartiennent à un autre patient");
    }
}
