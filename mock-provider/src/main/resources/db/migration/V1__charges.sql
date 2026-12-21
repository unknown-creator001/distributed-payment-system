-- Provider-owned database, durable across provider process restarts.
CREATE TABLE charges (
  payment_id uuid PRIMARY KEY,
  amount_minor bigint NOT NULL CHECK (amount_minor BETWEEN 1 AND 100000000),
  scenario varchar(32) NOT NULL CHECK (scenario IN ('APPROVE','DECLINE','AMBIGUOUS_ONCE')),
  status varchar(20) NOT NULL CHECK (status IN ('SUCCEEDED','DECLINED'))
);
