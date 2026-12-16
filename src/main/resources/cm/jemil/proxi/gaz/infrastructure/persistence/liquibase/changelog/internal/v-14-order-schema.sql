ALTER TABLE t_orders RENAME COLUMN c_vendor_id TO c_requested_vendor_id;
ALTER TABLE t_orders RENAME COLUMN t_vendor_brand_id TO c_requested_vendor_brand_id;
ALTER TABLE t_orders RENAME COLUMN c_confirmation_attempts TO c_code_attempts;
ALTER TABLE t_orders RENAME COLUMN c_price_bottle TO c_unit_price;
ALTER TABLE t_orders RENAME COLUMN c_total_price TO c_quoted_total;

ALTER TABLE t_orders DROP CONSTRAINT uq_orders_tracking_token;
ALTER TABLE t_orders DROP COLUMN c_tracking_token;
ALTER TABLE t_orders ALTER COLUMN c_client_landmark DROP NOT NULL;
ALTER TABLE t_orders ALTER COLUMN c_requested_vendor_id SET NOT NULL;
ALTER TABLE t_orders ALTER COLUMN c_requested_vendor_brand_id SET NOT NULL;

ALTER TABLE t_orders
  ADD COLUMN c_public_ref varchar(16) NOT NULL,
  ADD COLUMN c_tracking_token_hash varchar(64) NOT NULL,
  ADD COLUMN c_confirmed_vendor_id uuid,
  ADD COLUMN c_brand_id uuid NOT NULL,
  ADD COLUMN c_size_kg numeric(6,2) NOT NULL,
  ADD COLUMN c_final_total integer,
  ADD COLUMN c_code_locked_at timestamptz,
  ADD COLUMN c_attempt_count integer NOT NULL DEFAULT 1,
  ADD COLUMN c_active_slot smallint,
  ADD COLUMN c_confirmed_at timestamptz,
  ADD COLUMN c_started_at timestamptz,
  ADD COLUMN c_auto_closed_at timestamptz,
  ADD COLUMN c_closed_at timestamptz,
  ADD COLUMN c_terminal_reason varchar(64),
  ADD COLUMN c_version integer NOT NULL DEFAULT 0;

ALTER TABLE t_orders
  ADD CONSTRAINT fk_orders_confirmed_vendor
    FOREIGN KEY (c_confirmed_vendor_id) REFERENCES t_vendors(c_id),
  ADD CONSTRAINT fk_orders_brand
    FOREIGN KEY (c_brand_id) REFERENCES t_brands(c_id),
  ADD CONSTRAINT uq_orders_public_ref UNIQUE (c_public_ref),
  ADD CONSTRAINT uq_orders_tracking_token_hash UNIQUE (c_tracking_token_hash),
  ADD CONSTRAINT ck_orders_status CHECK (c_status IN (
    'EN_ATTENTE', 'CONFIRMEE', 'EN_COURS', 'LIVREE', 'LIVREE_VERIFIEE',
    'EXPIREE', 'ANNULEE', 'ECHOUEE')),
  ADD CONSTRAINT ck_orders_tracking_token_hash
    CHECK (c_tracking_token_hash ~ '^[a-f0-9]{64}$'),
  ADD CONSTRAINT ck_orders_code CHECK (c_confirmation_code ~ '^[0-9]{4}$'),
  ADD CONSTRAINT ck_orders_code_attempts CHECK (c_code_attempts BETWEEN 0 AND 3),
  ADD CONSTRAINT ck_orders_attempt_count CHECK (c_attempt_count BETWEEN 1 AND 3),
  ADD CONSTRAINT ck_orders_active_slot CHECK (c_active_slot IS NULL OR c_active_slot IN (1, 2)),
  ADD CONSTRAINT ck_orders_active_slot_matches_status CHECK (
    (c_status IN ('EN_ATTENTE', 'CONFIRMEE', 'EN_COURS')) = (c_active_slot IS NOT NULL)),
  ADD CONSTRAINT ck_orders_amounts CHECK (
    c_unit_price >= 0 AND c_delivery_fee >= 0 AND c_quoted_total >= 0
    AND c_quoted_total = c_unit_price + c_delivery_fee
    AND (c_final_total IS NULL OR (c_final_total >= 0 AND c_final_total <= c_quoted_total))),
  ADD CONSTRAINT ck_orders_size CHECK (c_size_kg > 0),
  ADD CONSTRAINT ck_orders_version CHECK (c_version >= 0),
  ADD CONSTRAINT ck_orders_delivery_location CHECK (
    c_is_pickup OR (c_client_location IS NOT NULL AND c_client_landmark IS NOT NULL));

CREATE UNIQUE INDEX idx_orders_phone_active_slot
  ON t_orders (c_client_phone, c_active_slot)
  WHERE c_active_slot IS NOT NULL;
CREATE INDEX idx_orders_status_created_at
  ON t_orders (c_status, c_created_at);
DROP INDEX idx_orders_status;

ALTER TABLE t_order_offers
  ADD COLUMN c_unit_price_snapshot integer NOT NULL,
  ADD COLUMN c_delivery_fee_snapshot integer NOT NULL,
  ADD COLUMN c_total_snapshot integer NOT NULL,
  ADD COLUMN c_responded_at timestamptz,
  ADD COLUMN c_refusal_reason varchar(64),
  ADD COLUMN c_notified_at timestamptz,
  ADD COLUMN c_notify_status varchar(32);
ALTER TABLE t_order_offers
  ALTER COLUMN c_vendor_brand_id SET NOT NULL,
  ADD CONSTRAINT uq_order_offers_order_attempt UNIQUE (c_order_id, c_attempt_no),
  ADD CONSTRAINT uq_order_offers_order_vendor UNIQUE (c_order_id, c_vendor_id),
  ADD CONSTRAINT ck_order_offers_status CHECK (
    c_status IN ('PROPOSED', 'ACCEPTED', 'REFUSED', 'EXPIRED', 'CANCELLED')),
  ADD CONSTRAINT ck_order_offers_attempt CHECK (c_attempt_no BETWEEN 1 AND 3),
  ADD CONSTRAINT ck_order_offers_snapshots CHECK (
    c_unit_price_snapshot >= 0 AND c_delivery_fee_snapshot >= 0
    AND c_total_snapshot = c_unit_price_snapshot + c_delivery_fee_snapshot);
CREATE UNIQUE INDEX uq_order_offers_one_proposed_per_order
  ON t_order_offers (c_order_id) WHERE c_status = 'PROPOSED';
CREATE INDEX idx_order_offers_status_expiry
  ON t_order_offers (c_status, c_expires_at);

ALTER TABLE t_order_events
  ADD COLUMN c_offer_id uuid,
  ADD COLUMN c_type varchar(64) NOT NULL,
  ADD COLUMN c_actor_type varchar(16) NOT NULL,
  ADD COLUMN c_actor_id uuid,
  ADD COLUMN c_metadata jsonb NOT NULL DEFAULT '{}'::jsonb;
ALTER TABLE t_order_events DROP COLUMN c_note;
ALTER TABLE t_order_events
  ADD CONSTRAINT fk_order_events_offer
    FOREIGN KEY (c_offer_id) REFERENCES t_order_offers(c_id),
  ADD CONSTRAINT ck_order_events_type CHECK (c_type ~ '^[A-Z][A-Z0-9_]*$'),
  ADD CONSTRAINT ck_order_events_actor_type
    CHECK (c_actor_type IN ('CLIENT', 'VENDOR', 'ADMIN', 'SYSTEM')),
  ADD CONSTRAINT ck_order_events_metadata_object
    CHECK (jsonb_typeof(c_metadata) = 'object'),
  ADD CONSTRAINT ck_order_events_from_status CHECK (
    c_from_status IS NULL OR c_from_status IN (
      'EN_ATTENTE', 'CONFIRMEE', 'EN_COURS', 'LIVREE', 'LIVREE_VERIFIEE',
      'EXPIREE', 'ANNULEE', 'ECHOUEE', 'PROPOSED', 'ACCEPTED', 'REFUSED',
      'EXPIRED', 'CANCELLED')),
  ADD CONSTRAINT ck_order_events_to_status CHECK (c_to_status IN (
    'EN_ATTENTE', 'CONFIRMEE', 'EN_COURS', 'LIVREE', 'LIVREE_VERIFIEE',
    'EXPIREE', 'ANNULEE', 'ECHOUEE', 'PROPOSED', 'ACCEPTED', 'REFUSED',
    'EXPIRED', 'CANCELLED'));
DROP INDEX idx_order_events_order_id;
CREATE INDEX idx_order_events_order_created_at
  ON t_order_events (c_order_id, c_created_at);
CREATE INDEX idx_order_events_offer_created_at
  ON t_order_events (c_offer_id, c_created_at)
  WHERE c_offer_id IS NOT NULL;
