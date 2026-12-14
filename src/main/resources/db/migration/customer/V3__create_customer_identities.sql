CREATE TABLE customer_identities (
                                     id UUID PRIMARY KEY,
                                     customer_id UUID NOT NULL,
                                     issuer VARCHAR(512) NOT NULL,
                                     subject VARCHAR(255) NOT NULL,
                                     enabled BOOLEAN NOT NULL DEFAULT TRUE,
                                     created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                     CONSTRAINT fk_customer_identities_customer
                                         FOREIGN KEY (customer_id)
                                             REFERENCES customers(id),

                                     CONSTRAINT uk_customer_identities_issuer_subject
                                         UNIQUE (issuer, subject)
);

CREATE INDEX idx_customer_identities_customer_id
    ON customer_identities(customer_id);