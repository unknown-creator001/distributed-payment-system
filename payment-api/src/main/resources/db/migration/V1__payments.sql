-- Local source of truth for payment orchestration.
CREATE TABLE payments (
  id uuid PRIMARY KEY,
  request_key varchar(80) NOT NULL UNIQUE,
  amount_minor bigint NOT NULL CHECK (amount_minor BETWEEN 1 AND 100000000),
  scenario varchar(32) NOT NULL CHECK (scenario IN ('APPROVE','DECLINE','AMBIGUOUS_ONCE')),
  status varchar(20) NOT NULL CHECK (status IN ('PENDING','SUCCEEDED','DECLINED')),
  created_at timestamptz NOT NULL DEFAULT now()
);
