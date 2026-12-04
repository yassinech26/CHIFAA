-- Parents shared by E1/E2/E3. Legacy E3 V1/V2 remain outside active Flyway locations.
CREATE TABLE staff (
    staff_id varchar(10) PRIMARY KEY,
    login varchar(100) NOT NULL UNIQUE DEFAULT gen_random_uuid()::text,
    password_hash varchar(255) NOT NULL DEFAULT '!DISABLED!',
    role varchar(20) NOT NULL DEFAULT 'Content team' CHECK (role IN
        ('Data steward','Clinical reviewer','Safety reviewer','Content team','Admin')),
    active boolean NOT NULL DEFAULT true,
    mfa_enabled boolean NOT NULL DEFAULT true,
    totp_secret_enc bytea,
    last_totp_step bigint,
    created_at timestamptz NOT NULL DEFAULT now()
);
CREATE SEQUENCE organisation_number START WITH 31 MAXVALUE 999;
CREATE TABLE organisations (
    org_id varchar(7) PRIMARY KEY CHECK (org_id ~ '^ORG-[0-9]{3}$'),
    org_name varchar(180) NOT NULL DEFAULT 'Unverified',
    service_type varchar(40) NOT NULL DEFAULT 'TRANSPORT' CHECK (service_type IN
        ('ONCOLOGY','PSYCHOLOGY','LEGAL','FERTILITY','FINANCIAL','PEER_SUPPORT','PROSTHESES_WIGS','TRANSPORT','CNAM')),
    governorate varchar(5) NOT NULL DEFAULT 'TN-11' CHECK (governorate IN
        ('TN-11','TN-12','TN-13','TN-14','TN-21','TN-22','TN-23','TN-31','TN-32','TN-33','TN-34',
         'TN-41','TN-42','TN-43','TN-51','TN-52','TN-53','TN-61','TN-71','TN-72','TN-73','TN-81','TN-82','TN-83')),
    contact_phone varchar(32), address varchar(300),
    cost varchar(20) NOT NULL DEFAULT 'UNKNOWN' CHECK (cost IN ('FREE','COVERED_BY_CNAM','PAID','UNKNOWN')),
    verified_date date, verification_method varchar(120),
    fictional boolean NOT NULL DEFAULT true, revision bigint NOT NULL DEFAULT 0
);
CREATE TABLE organisation_languages (
    org_id varchar(7) REFERENCES organisations ON DELETE CASCADE,
    language varchar(16) CHECK (language IN ('French','Darija','MSA')),
    PRIMARY KEY (org_id,language)
);
CREATE TABLE access_log (
    log_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    staff_id varchar(10) NOT NULL REFERENCES staff ON DELETE RESTRICT,
    table_name varchar(50) NOT NULL,
    record_ref varchar(100) NOT NULL,
    action varchar(50) NOT NULL,
    accessed_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    purpose varchar(120) NOT NULL
);
ALTER TABLE data_requests DROP CONSTRAINT pending_staff_fk;
ALTER TABLE data_requests ADD CONSTRAINT data_requests_staff_fk
    FOREIGN KEY (handled_by) REFERENCES staff(staff_id) ON DELETE RESTRICT;
