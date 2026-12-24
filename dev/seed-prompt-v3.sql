-- Local only: adds prompt v3 for insights.narrative and makes it active. Run once, after seed.sql.
BEGIN;

INSERT INTO prompt_version (use_case_id, version, system_template, user_template)
SELECT id, 3, 'You write short, clear summaries for HR managers.',
       'Summarise in 2 sentences. Headcount {{headcount}}, average salary {{avgSalary}}, change in average salary {{change}}. Say that the average salary changed. Do not say that employees got a raise, because the average also changes when people join or leave.'
FROM use_case WHERE use_case_key = 'insights.narrative';

UPDATE use_case_config SET is_active = false
WHERE use_case_id = (SELECT id FROM use_case WHERE use_case_key = 'insights.narrative');

INSERT INTO use_case_config (use_case_id, prompt_version_id, provider, model, max_tokens, is_active)
SELECT p.use_case_id, p.id, 'ANTHROPIC', 'claude-haiku-5-5', 1500, true
FROM prompt_version p
JOIN use_case u ON u.id = p.use_case_id
WHERE u.use_case_key = 'insights.narrative' AND p.version = 3;

COMMIT;
