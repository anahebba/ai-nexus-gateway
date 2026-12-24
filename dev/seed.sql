-- Local only: sample data for your laptop. Run once, after the app has created the tables.
BEGIN;

-- The app that may use AI Nexus
INSERT INTO application (name) VALUES ('salary-app');

-- Its key. Only the hash is stored
INSERT INTO api_key (application_id, key_hash)
SELECT id, encode(sha256('nx_demo_key'::bytea), 'hex')
FROM application WHERE name = 'salary-app';

-- The name of the AI job
INSERT INTO use_case (application_id, use_case_key, description)
SELECT id, 'insights.narrative', 'Turns salary totals into a short summary'
FROM application WHERE name = 'salary-app';

-- Prompt version 1: two sentences
INSERT INTO prompt_version (use_case_id, version, system_template, user_template)
SELECT id, 1, 'You write short, clear summaries for HR managers.',
       'Summarise in 2 sentences. Headcount {{headcount}}, average salary {{avgSalary}}, change {{change}}.'
FROM use_case WHERE use_case_key = 'insights.narrative';

-- Prompt version 2: three bullet points
INSERT INTO prompt_version (use_case_id, version, system_template, user_template)
SELECT id, 2, 'You write short, clear summaries for HR managers.',
       'Give exactly 3 bullet points. Headcount {{headcount}}, average salary {{avgSalary}}, change {{change}}.'
FROM use_case WHERE use_case_key = 'insights.narrative';

-- Which provider, model and limit to use. Only version 1 is active
INSERT INTO use_case_config (use_case_id, prompt_version_id, provider, model, max_tokens, is_active)
SELECT use_case_id, id, 'ANTHROPIC', 'claude-haiku-5-5',
       1500, version = 1
FROM prompt_version;

COMMIT;
