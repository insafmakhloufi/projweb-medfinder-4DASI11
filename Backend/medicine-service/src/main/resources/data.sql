-- Données de démo. Les médicaments 1 à 4 ont les mêmes identifiants que dans stock-service et reservation-service.
INSERT INTO categories (name)
SELECT v.name
FROM (VALUES
  (1, 'Antalgique'),
  (2, 'Antibiotique'),
  (3, 'Pneumologie'),
  (4, 'Gastro-entérologie')
) AS v (pos, name)
WHERE NOT EXISTS (SELECT 1 FROM categories)
ORDER BY v.pos;

INSERT INTO medicines (name, active_ingredient, dosage, form, manufacturer, price, prescription_required, category_id)
SELECT v.name, v.active_ingredient, v.dosage, v.form, v.manufacturer, v.price, v.prescription_required, c.id
FROM (VALUES
  (1, 'Doliprane 1000 mg', 'Paracétamol', '1000 mg', 'COMPRIME', 'Sanofi', 2.350, FALSE, 'Antalgique'),
  (2, 'Augmentin 1 g', 'Amoxicilline + acide clavulanique', '1 g', 'SACHET', 'GSK', 4.800, TRUE, 'Antibiotique'),
  (3, 'Ventoline 100 µg', 'Salbutamol', '100 µg', 'INHALATEUR', 'GSK', 12.500, TRUE, 'Pneumologie'),
  (4, 'Gaviscon', 'Alginate de sodium', '250 ml', 'SIROP', 'Reckitt', 7.500, FALSE, 'Gastro-entérologie'),
  (5, 'Efferalgan 1000 mg', 'Paracétamol', '1000 mg', 'COMPRIME', 'UPSA', 2.600, FALSE, 'Antalgique')
) AS v (pos, name, active_ingredient, dosage, form, manufacturer, price, prescription_required, category)
JOIN categories c ON c.name = v.category
WHERE NOT EXISTS (SELECT 1 FROM medicines)
ORDER BY v.pos;
