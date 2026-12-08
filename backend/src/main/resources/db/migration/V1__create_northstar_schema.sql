
CREATE TABLE applicants (
                            id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                            full_name VARCHAR(150) NOT NULL,
                            email VARCHAR(255) NOT NULL UNIQUE
);

CREATE TABLE properties (
                            id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                            title_number VARCHAR(30) NOT NULL UNIQUE,
                            address_line VARCHAR(255) NOT NULL,
                            postcode VARCHAR(15) NOT NULL
);

CREATE TABLE application_types (
                                   id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                   name VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE caseworkers (
                             id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                             full_name VARCHAR(150) NOT NULL,
                             email VARCHAR(255) NOT NULL UNIQUE,
                             active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE applications (
                              id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                              reference VARCHAR(30) NOT NULL UNIQUE,
                              applicant_id BIGINT NOT NULL REFERENCES applicants(id),
                              property_id BIGINT NOT NULL REFERENCES properties(id),
                              application_type_id BIGINT NOT NULL REFERENCES application_types(id),
                              assigned_caseworker_id BIGINT REFERENCES caseworkers(id),
                              status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
                              submitted_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                              updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                              CONSTRAINT applications_status_check
                                  CHECK (status IN (
                                                    'SUBMITTED', 'ASSIGNED', 'IN_PROGRESS',
                                                    'AWAITING_INFORMATION', 'COMPLETED', 'REJECTED'
                                      ))
);

CREATE TABLE application_history (
                                     id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                     application_id BIGINT NOT NULL REFERENCES applications(id),
                                     event_type VARCHAR(30) NOT NULL,
                                     previous_status VARCHAR(30),
                                     new_status VARCHAR(30),
                                     previous_caseworker_id BIGINT REFERENCES caseworkers(id),
                                     new_caseworker_id BIGINT REFERENCES caseworkers(id),
                                     changed_by VARCHAR(150) NOT NULL,
                                     changed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                     notes TEXT,
                                     CONSTRAINT application_history_event_type_check
                                         CHECK (event_type IN (
                                                               'CREATED', 'STATUS_CHANGED', 'ASSIGNED', 'REASSIGNED'
                                             )),
                                     CONSTRAINT application_history_previous_status_check
                                         CHECK (previous_status IS NULL OR previous_status IN (
                                                                                               'SUBMITTED', 'ASSIGNED', 'IN_PROGRESS',
                                                                                               'AWAITING_INFORMATION', 'COMPLETED', 'REJECTED'
                                             )),
                                     CONSTRAINT application_history_new_status_check
                                         CHECK (new_status IS NULL OR new_status IN (
                                                                                     'SUBMITTED', 'ASSIGNED', 'IN_PROGRESS',
                                                                                     'AWAITING_INFORMATION', 'COMPLETED', 'REJECTED'
                                             ))
);

CREATE INDEX idx_applications_status
    ON applications(status);

CREATE INDEX idx_applications_applicant
    ON applications(applicant_id);

CREATE INDEX idx_applications_property
    ON applications(property_id);

CREATE INDEX idx_applications_caseworker
    ON applications(assigned_caseworker_id);

CREATE INDEX idx_application_history_application
    ON application_history(application_id);

CREATE SEQUENCE application_reference_seq START WITH 1001;

SELECT setval(
               'application_reference_seq',
               GREATEST(
                       COALESCE(
                               (
                                   SELECT MAX(SUBSTRING(reference FROM 4)::BIGINT)
                                   FROM applications
                                   WHERE reference ~ '^NS-[0-9]+$'
            ),
            1000
        ),
                       1000
               ),
               true
       );
