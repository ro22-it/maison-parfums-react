-- Для одной позиции магазина оставляем последнее проверенное предложение.
DELETE FROM offers older USING offers newer
WHERE older.perfume_id = newer.perfume_id
  AND older.store_id = newer.store_id
  AND older.volume_ml = newer.volume_ml
  AND (older.checked_at, older.id) < (newer.checked_at, newer.id);

ALTER TABLE offers
    ADD CONSTRAINT uq_offer_perfume_store_volume UNIQUE (perfume_id, store_id, volume_ml);
