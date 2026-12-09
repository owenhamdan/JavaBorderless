INSERT INTO candidate_profile (full_name, citizenship) VALUES ('Lucia Martin', 'ES');
INSERT INTO candidate_profile (full_name, citizenship) VALUES ('Diego Ramirez', 'MX');
INSERT INTO candidate_profile (full_name, citizenship) VALUES ('Emma Clarke', 'GB');

INSERT INTO candidate_work_rights (candidate_id, country_code)
SELECT id, 'ES' FROM candidate_profile WHERE full_name = 'Lucia Martin';
INSERT INTO candidate_work_rights (candidate_id, country_code)
SELECT id, 'GB' FROM candidate_profile WHERE full_name = 'Emma Clarke';

INSERT INTO candidate_visa_pathways (candidate_id, country_code)
SELECT id, 'GB' FROM candidate_profile WHERE full_name = 'Lucia Martin';
INSERT INTO candidate_visa_pathways (candidate_id, country_code)
SELECT id, 'ES' FROM candidate_profile WHERE full_name = 'Diego Ramirez';

INSERT INTO candidate_skills (candidate_id, skill)
SELECT id, 'Java' FROM candidate_profile WHERE full_name = 'Lucia Martin';
INSERT INTO candidate_skills (candidate_id, skill)
SELECT id, 'Git' FROM candidate_profile WHERE full_name = 'Lucia Martin';
INSERT INTO candidate_skills (candidate_id, skill)
SELECT id, 'SQL' FROM candidate_profile WHERE full_name = 'Lucia Martin';
INSERT INTO candidate_skills (candidate_id, skill)
SELECT id, 'Java' FROM candidate_profile WHERE full_name = 'Diego Ramirez';
INSERT INTO candidate_skills (candidate_id, skill)
SELECT id, 'Spring' FROM candidate_profile WHERE full_name = 'Diego Ramirez';
INSERT INTO candidate_skills (candidate_id, skill)
SELECT id, 'SQL' FROM candidate_profile WHERE full_name = 'Emma Clarke';
INSERT INTO candidate_skills (candidate_id, skill)
SELECT id, 'Python' FROM candidate_profile WHERE full_name = 'Emma Clarke';

INSERT INTO job_posting (title, employer, country, sponsors)
VALUES ('Junior Java Developer', 'Retiro Software', 'ES', TRUE);
INSERT INTO job_posting (title, employer, country, sponsors)
VALUES ('Data Analyst', 'Thames Insights', 'GB', FALSE);
INSERT INTO job_posting (title, employer, country, sponsors)
VALUES ('Backend Engineer', 'Maple Systems', 'CA', TRUE);

INSERT INTO job_required_skills (job_id, skill)
SELECT id, 'Java' FROM job_posting WHERE title = 'Junior Java Developer';
INSERT INTO job_required_skills (job_id, skill)
SELECT id, 'SQL' FROM job_posting WHERE title = 'Data Analyst';
INSERT INTO job_required_skills (job_id, skill)
SELECT id, 'Java' FROM job_posting WHERE title = 'Backend Engineer';
INSERT INTO job_required_skills (job_id, skill)
SELECT id, 'Spring' FROM job_posting WHERE title = 'Backend Engineer';