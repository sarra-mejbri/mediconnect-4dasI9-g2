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