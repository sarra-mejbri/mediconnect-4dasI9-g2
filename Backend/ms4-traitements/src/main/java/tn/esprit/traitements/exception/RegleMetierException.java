package tn.esprit.traitements.exception;

/** Une regle metier de MS4 n'est pas respectee (-> 409 Conflict) */
public class RegleMetierException extends RuntimeException {
    public RegleMetierException(String message) {
        super(message);
    }
}
