-- Local only: adds the use case behind the smart employee search. Run once, after seed.sql.
BEGIN;

-- 1. NAME: what the salary app asks for
INSERT INTO use_case (application_id, use_case_key, description)
SELECT id, 'employee.search', 'Turns a sentence into employee filters'
FROM application WHERE name = 'salary-app';

-- 2. RECIPE: what we tell the AI
INSERT INTO prompt_version (use_case_id, version, system_template, user_template)
SELECT id, 1,
       'You turn a sentence about employees into search filters. Reply with JSON only and no other text.',
       'Allowed countries: {{countries}}. Allowed departments: {{departments}}. Allowed statuses: ACTIVE, INACTIVE. Reply in exactly this shape: {"country": null, "department": null, "status": null}. Use only the allowed values. Keep null for anything the sentence does not mention. Sentence: {{sentence}}'
FROM use_case WHERE use_case_key = 'employee.search';

-- 3. CHEF: which provider, model and limit to use
INSERT INTO use_case_config (use_case_id, prompt_version_id, provider, model, max_tokens, is_active)
SELECT p.use_case_id, p.id, 'ANTHROPIC', 'claude-haiku-5-5', 1500, true
FROM prompt_version p
         JOIN use_case u ON u.id = p.use_case_id
WHERE u.use_case_key = 'employee.search';

COMMIT;
