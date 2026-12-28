package com.mediconnect.ms2.mapper;

import com.mediconnect.ms2.dto.AnalyseRequest;
import com.mediconnect.ms2.dto.AnalyseResponse;
import com.mediconnect.ms2.dto.DemandeAnalyseRequest;
import com.mediconnect.ms2.dto.DemandeAnalyseResponse;
import com.mediconnect.ms2.dto.LaboratoireRequest;
import com.mediconnect.ms2.dto.LaboratoireResponse;
import com.mediconnect.ms2.dto.ResultatRequest;
import com.mediconnect.ms2.dto.ResultatResponse;
import com.mediconnect.ms2.entity.Analyse;
import com.mediconnect.ms2.entity.DemandeAnalyse;
import com.mediconnect.ms2.entity.Laboratoire;
import com.mediconnect.ms2.entity.Resultat;

/** Conversion entre les entites JPA et les DTO de l'API (meme principe que TraitementMapper de MS4). */
public final class AnalyseMapper {

    private AnalyseMapper() {
    }

    // ---------- Laboratoire ----------
    public static Laboratoire toEntity(LaboratoireRequest request) {
        Laboratoire e = new Laboratoire();
        e.setNom(request.nom());
        e.setAdresse(request.adresse());
        e.setVille(request.ville());
        e.setTelephone(request.telephone());
        return e;
    }

    public static LaboratoireResponse toResponse(Laboratoire e) {
        return new LaboratoireResponse(e.getId(), e.getNom(), e.getAdresse(),
                e.getVille(), e.getTelephone());
    }

    // ---------- DemandeAnalyse ----------
    public static DemandeAnalyse toEntity(DemandeAnalyseRequest request) {
        DemandeAnalyse e = new DemandeAnalyse();
        e.setPatientId(request.patientId());
        e.setMedecinId(request.medecinId());
        e.setDatePrelevement(request.datePrelevement());
        e.setPriorite(request.priorite());
        e.setStatut(request.statut());
        return e;
    }

    public static DemandeAnalyseResponse toResponse(DemandeAnalyse e) {
        return new DemandeAnalyseResponse(e.getId(), e.getPatientId(), e.getMedecinId(), e.getDatePrelevement(),
                e.getPriorite(), e.getStatut(), e.getLaboratoireId());
    }

    // ---------- Analyse ----------
    public static Analyse toEntity(AnalyseRequest request) {
        Analyse e = new Analyse();
        e.setType(request.type());
        e.setDescription(request.description());
        return e;
    }

    public static AnalyseResponse toResponse(Analyse e) {
        return new AnalyseResponse(e.getId(), e.getType(),
                e.getDescription(), e.getDemandeId());
    }

    // ---------- Resultat ----------
    public static Resultat toEntity(ResultatRequest request) {
        Resultat e = new Resultat();
        e.setValeurs(request.valeurs());
        e.setUnite(request.unite());
        e.setInterpretation(request.interpretation());
        e.setDateResultat(request.dateResultat());
        return e;
    }

    public static ResultatResponse toResponse(Resultat e) {
        return new ResultatResponse(e.getId(), e.getValeurs(), e.getUnite(),
                e.getInterpretation(), e.getDateResultat(), e.getAnalyseId());
    }
}
