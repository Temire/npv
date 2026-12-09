-- PAR-1: gender was VARCHAR(5), but the sign-up form sends "Female" (6 chars), so every
-- female sign-up failed with "Data too long for column 'gender'". Widening is lossless.
ALTER TABLE users MODIFY gender VARCHAR(20) NULL;
