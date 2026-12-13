-- Учебные поставки и партии для проверки склада, сроков годности и FEFO.
-- Применять после schema.sql, seed.sql и catalog_seed.sql.

INSERT INTO deliveries (supplier_id, delivery_number, delivered_at, status)
SELECT s.id, v.delivery_number, v.delivered_at::date, 'RECEIVED'
FROM suppliers s
JOIN (VALUES
  ('Учебный поставщик «Арома»', 'DEL-2026-001', '2026-11-20'),
  ('Дистрибьютор «Нота»', 'DEL-2026-002', '2026-12-01'),
  ('Учебный поставщик «Арома»', 'DEL-2026-003', '2026-12-05')
) AS v(supplier_name, delivery_number, delivered_at) ON s.name = v.supplier_name
ON CONFLICT (delivery_number) DO NOTHING;

INSERT INTO delivery_items (delivery_id, perfume_id, quantity, unit_cost, shelf_life_days)
SELECT d.id, p.id, v.quantity, v.unit_cost, v.shelf_life_days
FROM (VALUES
  ('DEL-2026-001', 'bleu-de-chanel', 20, 8500.00, 730),
  ('DEL-2026-001', 'black-opium', 15, 9200.00, 730),
  ('DEL-2026-001', 'sauvage', 25, 7800.00, 730),
  ('DEL-2026-001', 'coco-mademoiselle', 12, 9800.00, 730),
  ('DEL-2026-001', 'aventus', 8, 26500.00, 730),
  ('DEL-2026-002', 'bleu-de-chanel', 10, 8600.00, 730),
  ('DEL-2026-002', 'baccarat-rouge-540', 6, 31000.00, 730),
  ('DEL-2026-002', 'delina', 10, 24500.00, 730),
  ('DEL-2026-002', 'santal-33', 8, 22000.00, 730),
  ('DEL-2026-002', 'angels-share', 5, 28500.00, 730),
  ('DEL-2026-003', 'tobacco-vanille', 8, 24000.00, 730),
  ('DEL-2026-003', 'layton', 9, 23000.00, 730),
  ('DEL-2026-003', 'naxos', 7, 19000.00, 730),
  ('DEL-2026-003', 'libre', 14, 7600.00, 730),
  ('DEL-2026-003', 'acqua-di-gio', 18, 6900.00, 730),
  ('DEL-2026-003', 'philosykos', 6, 14500.00, 730),
  ('DEL-2026-003', 'not-a-perfume', 6, 11000.00, 730),
  ('DEL-2026-003', 'oud-wood', 7, 24500.00, 730),
  ('DEL-2026-003', 'lost-cherry', 5, 27500.00, 730),
  ('DEL-2026-003', 'black-orchid', 8, 16500.00, 730)
) AS v(delivery_number, external_key, quantity, unit_cost, shelf_life_days)
JOIN deliveries d ON d.delivery_number = v.delivery_number
JOIN perfumes p ON p.external_key = v.external_key
ON CONFLICT (delivery_id, perfume_id) DO NOTHING;

-- Первая партия для Bleu de Chanel заканчивается раньше второй: это позволяет проверить FEFO.
INSERT INTO stock_batches (delivery_item_id, perfume_id, received_at, expires_at, quantity_received, quantity_available)
SELECT di.id, di.perfume_id, v.received_at::date, v.expires_at::date, v.quantity_received, v.quantity_available
FROM delivery_items di
JOIN deliveries d ON d.id = di.delivery_id
JOIN perfumes p ON p.id = di.perfume_id
JOIN (VALUES
  ('DEL-2026-001', 'bleu-de-chanel', '2026-11-20', '2026-12-20', 20, 4),
  ('DEL-2026-002', 'bleu-de-chanel', '2026-12-01', '2027-12-01', 10, 10),
  ('DEL-2026-001', 'black-opium', '2026-11-20', '2027-11-20', 15, 7),
  ('DEL-2026-001', 'sauvage', '2026-11-20', '2027-11-20', 25, 25),
  ('DEL-2026-001', 'coco-mademoiselle', '2026-11-20', '2027-11-20', 12, 12),
  ('DEL-2026-001', 'aventus', '2026-11-20', '2027-11-20', 8, 3),
  ('DEL-2026-002', 'baccarat-rouge-540', '2026-12-01', '2027-12-01', 6, 6),
  ('DEL-2026-002', 'delina', '2026-12-01', '2027-12-01', 10, 10),
  ('DEL-2026-002', 'santal-33', '2026-12-01', '2027-12-01', 8, 8),
  ('DEL-2026-002', 'angels-share', '2026-12-01', '2027-12-01', 5, 5),
  ('DEL-2026-003', 'tobacco-vanille', '2026-12-05', '2027-12-05', 8, 8),
  ('DEL-2026-003', 'layton', '2026-12-05', '2027-12-05', 9, 9),
  ('DEL-2026-003', 'naxos', '2026-12-05', '2027-12-05', 7, 7),
  ('DEL-2026-003', 'libre', '2026-12-05', '2027-12-05', 14, 14),
  ('DEL-2026-003', 'acqua-di-gio', '2026-12-05', '2027-12-05', 18, 18),
  ('DEL-2026-003', 'philosykos', '2026-12-05', '2027-12-05', 6, 6),
  ('DEL-2026-003', 'not-a-perfume', '2026-12-05', '2027-12-05', 6, 0),
  ('DEL-2026-003', 'oud-wood', '2026-12-05', '2027-12-05', 7, 7),
  ('DEL-2026-003', 'lost-cherry', '2026-12-05', '2027-12-05', 5, 5),
  ('DEL-2026-003', 'black-orchid', '2026-12-05', '2027-12-05', 8, 8)
) AS v(delivery_number, external_key, received_at, expires_at, quantity_received, quantity_available)
  ON v.delivery_number = d.delivery_number AND v.external_key = p.external_key
WHERE di.quantity = v.quantity_received
ON CONFLICT DO NOTHING;
