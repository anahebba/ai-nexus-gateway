-- Adds the AI jobs of the Pay review page and the raise letter to salary-app. Safe to run twice.
BEGIN;

INSERT INTO use_case (application_id, use_case_key, description)
SELECT a.id, job.use_case_key, job.description
FROM application a, (VALUES
    ('insights.pay_review', 'Suggests what HR should check when people earn far below the median'),
    ('salary.raise_letter', 'Writes the letter for a raise, without knowing the name or the salary')
) AS job (use_case_key, description)
WHERE a.name = 'salary-app'
ON CONFLICT DO NOTHING;

INSERT INTO prompt_version (use_case_id, version, system_template, user_template)
SELECT u.id, 1, job.system_template, job.user_template
FROM use_case u
JOIN application a ON a.id = u.application_id AND a.name = 'salary-app'
JOIN (VALUES
    ('insights.pay_review',
     'You help HR managers to review pay fairly. Use only the numbers given. Never say that somebody is paid unfairly, because there can be good reasons. Plain text, no markdown.',
     E'Country: {{country}}. Each line is one job, with how many employees earn less than 80% of the median for that job:\n{{groups}}\n\nSay in one or two sentences which job to look at first and why. Judge by the share of employees, not only by the count. Then write 3 short, numbered questions that HR should answer before changing any salary.'),
    ('salary.raise_letter',
     'You write short, warm letters from HR to an employee. Use only the facts given. Plain text, no markdown.',
     E'Write a letter of 70 to 110 words about a salary raise.\nJob: {{jobTitle}} in {{department}}. Raise: {{percent}}%. Reason: {{reason}}. It starts on {{startDate}}.\n\nWrite [NAME] where the first name belongs and [SALARY] where the new annual salary belongs. Use both exactly once. Do not guess them. Mention the raise in percent and the start date. Do not praise achievements that are not listed. End with "Best regards," and "HR".')
) AS job (use_case_key, system_template, user_template) ON job.use_case_key = u.use_case_key
WHERE NOT EXISTS (SELECT 1 FROM prompt_version p WHERE p.use_case_id = u.id);

INSERT INTO use_case_config (use_case_id, prompt_version_id, provider, model, max_tokens, is_active)
SELECT u.id, p.id, 'ANTHROPIC', 'claude-haiku-5-5', 1500, true
FROM use_case u
JOIN application a ON a.id = u.application_id AND a.name = 'salary-app'
JOIN prompt_version p ON p.use_case_id = u.id AND p.version = 1
WHERE u.use_case_key IN ('insights.pay_review', 'salary.raise_letter')
  AND NOT EXISTS (SELECT 1 FROM use_case_config c WHERE c.use_case_id = u.id);

COMMIT;
