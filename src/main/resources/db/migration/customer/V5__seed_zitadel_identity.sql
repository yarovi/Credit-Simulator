INSERT INTO credit_simulator_customer.customer_identities  (
    id,
    customer_id,
    issuer,
    subject
)
VALUES (
           gen_random_uuid(),
           '10000000-0000-4000-8000-000000000001',
           'https://ymrv-lab-cjxr2t.us1.zitadel.cloud',
           '404124154497899321'
       )
    ON CONFLICT DO NOTHING;