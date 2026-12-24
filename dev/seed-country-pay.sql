-- Local only: adds the use case that the salary app calls. Run once, after seed.sql.
BEGIN;

INSERT INTO use_case (application_id, use_case_key, description)
SELECT id, 'insights.country_pay', 'Explains pay statistics for one country'
FROM application WHERE name = 'salary-app';

INSERT INTO prompt_version (use_case_id, version, system_template, user_template)
SELECT id, 1,
       'You write short, clear pay summaries for HR managers. Use only the numbers given. Do not guess causes and do not add facts.',
       'Country: {{country}}. Currency: {{currency}}. Active employees: {{employees}}. Annual salary: average {{average}}, median {{median}}, lowest {{minimum}}, highest {{maximum}}. In 2 or 3 plain sentences, say what stands out.'
FROM use_case WHERE use_case_key = 'insights.country_pay';

INSERT INTO use_case_config (use_case_id, prompt_version_id, provider, model, max_tokens, is_active)
SELECT p.use_case_id, p.id, 'ANTHROPIC', 'claude-haiku-5-5', 1500, true
FROM prompt_version p
JOIN use_case u ON u.id = p.use_case_id
WHERE u.use_case_key = 'insights.country_pay';

COMMIT;
