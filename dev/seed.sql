BEGIN;

INSERT INTO application (name) VALUES ('salary-app');

INSERT INTO api_key (application_id, key_hash)
SELECT id, encode(sha256('nx_demo_key'::bytea), 'hex')
FROM application WHERE name = 'salary-app';

INSERT INTO use_case (application_id, use_case_key, description)
SELECT id, 'insights.narrative', 'Turns salary totals into a short summary'
FROM application WHERE name = 'salary-app';

INSERT INTO prompt_version (use_case_id, version, system_template, user_template)
SELECT id, 1, 'You write short, clear summaries for HR managers.',
       'Summarise in 2 sentences. Headcount {{headcount}}, average salary {{avgSalary}}, change {{change}}.'
FROM use_case WHERE use_case_key = 'insights.narrative';

INSERT INTO prompt_version (use_case_id, version, system_template, user_template)
SELECT id, 2, 'You write short, clear summaries for HR managers.',
       'Give exactly 3 bullet points. Headcount {{headcount}}, average salary {{avgSalary}}, change {{change}}.'
FROM use_case WHERE use_case_key = 'insights.narrative';

INSERT INTO use_case_config (use_case_id, prompt_version_id, provider, model, max_tokens, is_active)
SELECT use_case_id, id, 'ANTHROPIC', 'claude-haiku-5-5',
       1500, version = 1
FROM prompt_version;

COMMIT;