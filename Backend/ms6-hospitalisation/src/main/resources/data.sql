-- Donnees de demo : inserees seulement si la base est vide.
-- Une ligne supprimee ne reapparait donc pas au redemarrage (elle pourrait occuper une chambre deja reprise).
WITH base AS (
    SELECT 1 WHERE NOT EXISTS (SELECT 1 FROM chambre) AND NOT EXISTS (SELECT 1 FROM admission)
), c AS (
    INSERT INTO chambre (id, numero, service, type)
    SELECT v.* FROM base, (VALUES
        (1, '101', 'Cardiologie', 'SIMPLE'),
        (2, '102', 'Cardiologie', 'SIMPLE'),
        (3, '103', 'Cardiologie', 'SOINS_INTENSIFS'),
        (4, '201', 'Pneumologie', 'SIMPLE'),
        (5, '202', 'Pneumologie', 'SIMPLE'),
        (6, '301', 'Reanimation', 'SOINS_INTENSIFS')) v
), a AS (
    INSERT INTO admission (id, patient_id, medecin_id, date_admission, motif, type, statut)
    SELECT v.* FROM base, (VALUES
        (1, 'P001', 'M001', TIMESTAMP '2026-11-28 08:30:00', 'Douleur thoracique', 'URGENCE', 'EN_COURS'),
        (2, 'P002', 'M002', TIMESTAMP '2026-11-25 10:00:00', 'Pneumonie', 'PROGRAMMEE', 'EN_COURS'),
        (3, 'P003', 'M001', TIMESTAMP '2026-11-20 14:00:00', 'Bilan cardiaque', 'PROGRAMMEE', 'TERMINE'),
        (4, 'P004', 'M003', TIMESTAMP '2026-12-01 07:45:00', 'Insuffisance respiratoire', 'URGENCE', 'EN_COURS')) v
), s AS (
    INSERT INTO sejour (id, date_debut, date_fin, statut, admission_id, chambre_id)
    SELECT v.* FROM base, (VALUES
        (1, TIMESTAMP '2026-11-28 09:00:00', NULL, 'EN_COURS', 1, 1),
        (2, TIMESTAMP '2026-11-25 10:30:00', NULL, 'EN_COURS', 2, 4),
        (3, TIMESTAMP '2026-11-20 14:30:00', TIMESTAMP '2026-11-23 11:00:00', 'TERMINE', 3, 2)) v
)
INSERT INTO sortie (id, date_sortie, observation, type, admission_id)
SELECT v.* FROM base, (VALUES
    (1, TIMESTAMP '2026-11-23 11:00:00', 'Bilan normal, suivi en consultation', 'DOMICILE', 3)) v;

SELECT setval(pg_get_serial_sequence('chambre', 'id'), (SELECT MAX(id) FROM chambre));
SELECT setval(pg_get_serial_sequence('admission', 'id'), (SELECT MAX(id) FROM admission));
SELECT setval(pg_get_serial_sequence('sejour', 'id'), (SELECT MAX(id) FROM sejour));
SELECT setval(pg_get_serial_sequence('sortie', 'id'), (SELECT MAX(id) FROM sortie));
