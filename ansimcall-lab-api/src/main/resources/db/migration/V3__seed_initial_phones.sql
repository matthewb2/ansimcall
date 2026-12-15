INSERT INTO phones (phone_number, e164, line_type, verdict_status, spam_score, business_likelihood, recommended_action, created_at, updated_at)
VALUES
    ('02-3390-8201', '+82233908201', 'LANDLINE', 'LIKELY_BUSINESS', 5, 70, 'SAFE_TO_RETURN', NOW(), NOW()),
    ('070-1234-5678', '+827012345678', 'VOIP', 'SUSPICIOUS', 45, 20, 'VERIFY_BEFORE_CALLBACK', NOW(), NOW())
ON CONFLICT (phone_number) DO NOTHING;
