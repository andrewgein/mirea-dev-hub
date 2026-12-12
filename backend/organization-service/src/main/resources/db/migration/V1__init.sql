CREATE TABLE organization_units (
    id UUID PRIMARY KEY,

    type VARCHAR(255) NOT NULL,
    name VARCHAR(255) NOT NULL,
    code VARCHAR(64) NOT NULL,

    parent_id UUID,

    CONSTRAINT fk_organization_unit_parent
        FOREIGN KEY (parent_id)
        REFERENCES organization_units(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_organization_unit_type
        CHECK (type IN (
            'UNIVERSITY',
            'INSTITUTE',
            'DEPARTMENT',
            'ACADEMIC_GROUP',
            'ADMINISTRATIVE_UNIT'
        )),

    CONSTRAINT chk_organization_unit_parent
        CHECK (
            (type = 'UNIVERSITY' AND parent_id IS NULL)
            OR
            (type <> 'UNIVERSITY' AND parent_id IS NOT NULL)
        ),

    CONSTRAINT uq_organization_unit_code
        UNIQUE NULLS NOT DISTINCT (parent_id, type, code)
);

CREATE UNIQUE INDEX idx_organization_university
    ON organization_units (type)
    WHERE type = 'UNIVERSITY';

CREATE INDEX idx_organization_unit_parent
    ON organization_units (parent_id);

CREATE INDEX idx_organization_unit_type
    ON organization_units (type);
