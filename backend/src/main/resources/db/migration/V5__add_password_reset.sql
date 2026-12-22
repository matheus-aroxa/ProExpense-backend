CREATE TABLE password_reset (
    user_id           UUID                     NOT NULL,
    code_hash         VARCHAR(255)             NOT NULL,
    expires_at        TIMESTAMP WITH TIME ZONE NOT NULL,
    attempts          INTEGER                  NOT NULL,
    last_sent_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    window_started_at TIMESTAMP WITH TIME ZONE NOT NULL,
    sends_in_window   INTEGER                  NOT NULL,

    CONSTRAINT password_reset_pkey PRIMARY KEY (user_id),
    CONSTRAINT fk_password_reset_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

ALTER TABLE password_reset ENABLE ROW LEVEL SECURITY;
