ALTER TABLE users
    ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT FALSE;

-- Users registered before verification existed keep their access
UPDATE users SET email_verified = TRUE;

CREATE TABLE email_verification (
    user_id           UUID                     NOT NULL,
    code_hash         VARCHAR(255)             NOT NULL,
    expires_at        TIMESTAMP WITH TIME ZONE NOT NULL,
    attempts          INTEGER                  NOT NULL,
    last_sent_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    window_started_at TIMESTAMP WITH TIME ZONE NOT NULL,
    sends_in_window   INTEGER                  NOT NULL,

    CONSTRAINT email_verification_pkey PRIMARY KEY (user_id),
    CONSTRAINT fk_email_verification_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

ALTER TABLE email_verification ENABLE ROW LEVEL SECURITY;
