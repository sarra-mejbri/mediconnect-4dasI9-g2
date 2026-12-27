package com.mediconnect.medicaments.entity;

public enum StatutReservation {
    EN_ATTENTE,
    CONFIRMEE,
    RETIREE,
    ANNULEE;

    /** Cycle autorise : EN_ATTENTE -> CONFIRMEE -> RETIREE, ou ANNULEE tant que la boite n'est pas retiree */
    public boolean peutPasserA(StatutReservation nouveau) {
        return switch (this) {
            case EN_ATTENTE -> nouveau == CONFIRMEE || nouveau == ANNULEE;
            case CONFIRMEE -> nouveau == RETIREE || nouveau == ANNULEE;
            case RETIREE, ANNULEE -> false;
        };
    }
}
