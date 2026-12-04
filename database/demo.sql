-- New integrated database only. Fictional organisations with no contact numbers.
BEGIN;
INSERT INTO organisations(org_id,org_name,service_type,governorate,cost,fictional)
SELECT 'ORG-'||n, 'Service fictif '||n,
    (ARRAY['ONCOLOGY','PSYCHOLOGY','LEGAL','FERTILITY','FINANCIAL','PEER_SUPPORT','PROSTHESES_WIGS','TRANSPORT','CNAM'])[1+(n%9)],
    'TN-11','UNKNOWN',true
FROM generate_series(100,129) n ON CONFLICT(org_id) DO NOTHING;
INSERT INTO organisation_languages(org_id,language)
SELECT org_id,'French' FROM organisations WHERE org_id BETWEEN 'ORG-100' AND 'ORG-129'
ON CONFLICT DO NOTHING;
SELECT setval('organisation_number',greatest((SELECT last_value FROM organisation_number),
    (SELECT max(substring(org_id,5)::integer) FROM organisations)),true);
COMMIT;
