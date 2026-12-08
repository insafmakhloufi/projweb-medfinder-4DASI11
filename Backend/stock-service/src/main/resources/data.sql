-- Jeu de données de démonstration (rechargé à chaque démarrage, base H2 en mémoire)
-- pharmacy_id -> MS1, medicine_id -> MS2 (références par identifiant)
INSERT INTO stocks (pharmacy_id, medicine_id, quantity, price, alert_threshold, created_at, updated_at) VALUES
  (1, 1, 40, 2.350, 10, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  (1, 2,  5, 4.800, 10, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  (1, 3,  0, 12.500, 5, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  (2, 1, 15, 2.200, 10, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  (2, 3,  8, 12.900, 5, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
  (3, 1,  0, 2.400, 10, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
