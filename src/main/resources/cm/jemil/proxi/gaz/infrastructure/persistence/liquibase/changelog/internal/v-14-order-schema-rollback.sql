DROP INDEX idx_order_events_offer_created_at;
DROP INDEX idx_order_events_order_created_at;
ALTER TABLE t_order_events
  DROP CONSTRAINT ck_order_events_to_status,
  DROP CONSTRAINT ck_order_events_from_status,
  DROP CONSTRAINT ck_order_events_metadata_object,
  DROP CONSTRAINT ck_order_events_actor_type,
  DROP CONSTRAINT ck_order_events_type,
  DROP CONSTRAINT fk_order_events_offer,
  DROP COLUMN c_metadata,
  DROP COLUMN c_actor_id,
  DROP COLUMN c_actor_type,
  DROP COLUMN c_type,
  DROP COLUMN c_offer_id,
  ADD COLUMN c_note varchar(1024);
CREATE INDEX idx_order_events_order_id ON t_order_events (c_order_id);

DROP INDEX idx_order_offers_status_expiry;
DROP INDEX uq_order_offers_one_proposed_per_order;
ALTER TABLE t_order_offers
  DROP CONSTRAINT ck_order_offers_snapshots,
  DROP CONSTRAINT ck_order_offers_attempt,
  DROP CONSTRAINT ck_order_offers_status,
  DROP CONSTRAINT uq_order_offers_order_vendor,
  DROP CONSTRAINT uq_order_offers_order_attempt,
  ALTER COLUMN c_vendor_brand_id DROP NOT NULL,
  DROP COLUMN c_notify_status,
  DROP COLUMN c_notified_at,
  DROP COLUMN c_refusal_reason,
  DROP COLUMN c_responded_at,
  DROP COLUMN c_total_snapshot,
  DROP COLUMN c_delivery_fee_snapshot,
  DROP COLUMN c_unit_price_snapshot;

DROP INDEX idx_orders_status_created_at;
DROP INDEX idx_orders_phone_active_slot;
CREATE INDEX idx_orders_status ON t_orders (c_status);
ALTER TABLE t_orders
  DROP CONSTRAINT ck_orders_delivery_location,
  DROP CONSTRAINT ck_orders_version,
  DROP CONSTRAINT ck_orders_size,
  DROP CONSTRAINT ck_orders_amounts,
  DROP CONSTRAINT ck_orders_active_slot_matches_status,
  DROP CONSTRAINT ck_orders_active_slot,
  DROP CONSTRAINT ck_orders_attempt_count,
  DROP CONSTRAINT ck_orders_code_attempts,
  DROP CONSTRAINT ck_orders_code,
  DROP CONSTRAINT ck_orders_tracking_token_hash,
  DROP CONSTRAINT ck_orders_status,
  DROP CONSTRAINT uq_orders_tracking_token_hash,
  DROP CONSTRAINT uq_orders_public_ref,
  DROP CONSTRAINT fk_orders_brand,
  DROP CONSTRAINT fk_orders_confirmed_vendor,
  DROP COLUMN c_version,
  DROP COLUMN c_terminal_reason,
  DROP COLUMN c_closed_at,
  DROP COLUMN c_auto_closed_at,
  DROP COLUMN c_started_at,
  DROP COLUMN c_confirmed_at,
  DROP COLUMN c_active_slot,
  DROP COLUMN c_attempt_count,
  DROP COLUMN c_code_locked_at,
  DROP COLUMN c_final_total,
  DROP COLUMN c_size_kg,
  DROP COLUMN c_brand_id,
  DROP COLUMN c_confirmed_vendor_id,
  DROP COLUMN c_tracking_token_hash,
  DROP COLUMN c_public_ref,
  ALTER COLUMN c_requested_vendor_id DROP NOT NULL,
  ALTER COLUMN c_requested_vendor_brand_id DROP NOT NULL,
  ALTER COLUMN c_client_landmark SET NOT NULL;
ALTER TABLE t_orders RENAME COLUMN c_quoted_total TO c_total_price;
ALTER TABLE t_orders RENAME COLUMN c_unit_price TO c_price_bottle;
ALTER TABLE t_orders RENAME COLUMN c_code_attempts TO c_confirmation_attempts;
ALTER TABLE t_orders RENAME COLUMN c_requested_vendor_brand_id TO t_vendor_brand_id;
ALTER TABLE t_orders RENAME COLUMN c_requested_vendor_id TO c_vendor_id;
ALTER TABLE t_orders
  ADD COLUMN c_tracking_token varchar(64) NOT NULL,
  ADD CONSTRAINT uq_orders_tracking_token UNIQUE (c_tracking_token);
