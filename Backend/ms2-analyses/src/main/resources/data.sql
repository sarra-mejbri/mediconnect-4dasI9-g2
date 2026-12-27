-- Donnees de test MS2 : laboratoires d'analyses (chargees au demarrage)
INSERT INTO laboratoire (id, nom, adresse, ville, telephone) VALUES
                                                                 (1, 'Laboratoire Central d''Analyses', '12 avenue Habib Bourguiba', 'Tunis', '71 123 456'),
                                                                 (2, 'Laboratoire El Amen', '45 rue de Marseille', 'Tunis', '71 234 567'),
                                                                 (3, 'Laboratoire Les Berges du Lac', '3 rue du Lac Leman', 'Tunis', '71 345 678'),
                                                                 (4, 'Laboratoire Ennour', '18 avenue de la Republique', 'Sousse', '73 456 789'),
                                                                 (5, 'Laboratoire Errahma', '27 route de Gabes', 'Sfax', '74 567 890'),
                                                                 (6, 'Laboratoire Les Jasmins', '9 avenue Farhat Hached', 'Nabeul', '72 678 901')
    ON CONFLICT DO NOTHING;

-- Recaler le compteur d'id : sinon le prochain POST /api/labs essaierait id=1 (deja pris)
SELECT setval(pg_get_serial_sequence('laboratoire', 'id'), (SELECT MAX(id) FROM laboratoire));
-- Demandes d'analyse (Laboratoire 1 --- 0..* DemandeAnalyse) : le patient P001 a deux demandes
INSERT INTO demande_analyse (id, patient_id, medecin_id, date_prelevement, priorite, statut, laboratoire_id) VALUES
    (1, 'P001', 'M001', '2026-11-20 08:30:00', 'NORMALE', 'TERMINEE', 1),
    (2, 'P001', 'M002', '2026-12-02 09:00:00', 'URGENTE', 'EN_COURS', 1),
    (3, 'P002', 'M001', '2026-12-03 07:45:00', 'NORMALE', 'PRELEVEE', 4),
    (4, 'P003', 'M003', '2026-12-10 08:00:00', 'NORMALE', 'EN_ATTENTE', 5)
    ON CONFLICT DO NOTHING;

-- Analyses (DemandeAnalyse 1 --- 1..* Analyse) : chaque demande a au moins une analyse
INSERT INTO analyses (id, type, description, demande_id) VALUES
    (1, 'Glycemie a jeun', 'Dosage du glucose sanguin', 1),
    (2, 'Cholesterol total', 'Bilan lipidique', 1),
    (3, 'NFS', 'Numeration formule sanguine', 2),
    (4, 'CRP', 'Proteine C reactive (inflammation)', 2),
    (5, 'TSH', 'Bilan thyroidien', 3),
    (6, 'Creatinine', 'Fonction renale', 4)
    ON CONFLICT DO NOTHING;

-- Resultats (Analyse 1 --- 0..1 Resultat) : les analyses 4, 5 et 6 n'ont pas encore de resultat
INSERT INTO resultat (id, valeurs, unite, interpretation, date_resultat, analyse_id) VALUES
    (1, '{"glycemie": 1.05}', 'g/L', 'NORMAL', '2026-11-20 15:00:00', 1),
    (2, '{"cholesterol_total": 2.45}', 'g/L', 'ANORMAL', '2026-11-20 15:00:00', 2),
    (3, '{"globules_blancs": 18.2, "hemoglobine": 9.1}', 'G/L', 'CRITIQUE', '2026-12-02 16:30:00', 3)
    ON CONFLICT DO NOTHING;

SELECT setval(pg_get_serial_sequence('demande_analyse', 'id'), (SELECT MAX(id) FROM demande_analyse));
SELECT setval(pg_get_serial_sequence('analyses', 'id'), (SELECT MAX(id) FROM analyses));
SELECT setval(pg_get_serial_sequence('resultat', 'id'), (SELECT MAX(id) FROM resultat));
