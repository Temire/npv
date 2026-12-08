-- Apply explicitly to existing MySQL document-service databases.
-- Hibernate schema update does not extend existing MySQL enum definitions.
-- Keep existing values in their original order; append the supported affidavit type.
ALTER TABLE document MODIFY COLUMN document_type
ENUM('SURVEY_PLAN','PURCHASE_RECEIPT','DEED_OF_ASSIGNMENT','CERTIFICATE_OF_OCCUPANCY','CONTRACT_OF_SALE','CONSENT_LETTER','OTHER','AGENT_AFFIDAVIT') NULL;
