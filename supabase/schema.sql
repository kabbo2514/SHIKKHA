-- ============================================================
-- NCTB Learn — database setup
-- Paste this whole file into Supabase → SQL Editor → Run.
-- Safe to run once on a fresh project.
-- ============================================================

-- ---------- 1. Tables ----------

create table if not exists profiles (
  id uuid primary key references auth.users on delete cascade,
  email text unique not null,
  username text unique not null check (username ~ '^[a-z0-9_]{3,}$'),
  full_name text not null default '',
  display_name text not null,
  school_name text not null default '',
  city text not null default '',
  phone_number text not null default '',
  class_level int not null check (class_level between 6 and 12),
  medium text not null check (medium in ('bangla','english')),
  status text not null default 'pending'
    check (status in ('pending','approved','rejected','suspended','banned','deleted')),
  can_watch_videos boolean not null default false,
  avatar_url text,
  created_at timestamptz not null default now(),
  approved_at timestamptz
);

-- Idempotent upgrades for databases created before these columns existed.
alter table profiles add column if not exists full_name text not null default '';
alter table profiles add column if not exists school_name text not null default '';
alter table profiles add column if not exists city text not null default '';
alter table profiles add column if not exists phone_number text not null default '';
alter table profiles add column if not exists avatar_url text;

create table if not exists user_roles (
  user_id uuid primary key references profiles(id) on delete cascade,
  role text not null default 'student' check (role in ('student','admin')),
  created_at timestamptz not null default now()
);

create table if not exists subjects (
  id bigint generated always as identity primary key,
  code text unique not null,
  name_bn text not null,
  name_en text not null
);

create table if not exists chapters (
  id bigint generated always as identity primary key,
  subject_id bigint not null references subjects(id) on delete cascade,
  class_level int not null,
  name_bn text not null,
  name_en text not null,
  position int not null default 0
);

create table if not exists mcq_questions (
  id bigint generated always as identity primary key,
  chapter_id bigint not null references chapters(id) on delete cascade,
  question_bn text not null,
  question_en text,
  options jsonb not null,
  correct_index int not null check (correct_index between 0 and 9),
  explanation_bn text,
  explanation_en text,
  difficulty text not null default 'medium' check (difficulty in ('easy','medium','hard')),
  marks int not null default 1,
  review_status text not null default 'draft' check (review_status in ('draft','approved','archived')),
  source_citation text,
  version int not null default 1,
  created_at timestamptz not null default now()
);

create table if not exists practice_attempts (
  id bigint generated always as identity primary key,
  user_id uuid not null references profiles(id) on delete cascade,
  question_id bigint not null references mcq_questions(id),
  chosen_index int not null,
  is_correct boolean not null,
  seconds_spent int not null default 0,
  client_event_id text not null,
  created_at timestamptz not null default now(),
  unique (user_id, client_event_id)
);

create table if not exists cq_questions (
  id bigint generated always as identity primary key,
  chapter_id bigint not null references chapters(id) on delete cascade,
  stem_bn text not null,
  sub_questions jsonb not null,
  model_answers jsonb not null,
  marks int not null default 10,
  review_status text not null default 'draft' check (review_status in ('draft','approved','archived')),
  created_at timestamptz not null default now()
);

create table if not exists exams (
  id bigint generated always as identity primary key,
  chapter_id bigint not null references chapters(id) on delete cascade,
  title_bn text not null,
  title_en text not null,
  question_count int not null default 10,
  duration_minutes int not null default 15,
  marks_per_question int not null default 1,
  passing_percent int not null default 40,
  is_published boolean not null default false,
  created_at timestamptz not null default now()
);

create table if not exists exam_attempts (
  id bigint generated always as identity primary key,
  exam_id bigint not null references exams(id) on delete cascade,
  user_id uuid not null references profiles(id) on delete cascade,
  started_at timestamptz not null default now(),
  submitted_at timestamptz,
  score int not null default 0,
  max_score int not null default 0,
  answers jsonb not null default '{}'::jsonb,
  status text not null default 'in_progress'
    check (status in ('in_progress','submitted','expired')),
  unique (exam_id, user_id, started_at)
);

create index if not exists practice_attempts_user_idx on practice_attempts (user_id, created_at desc);
create index if not exists mcq_chapter_idx on mcq_questions (chapter_id);
create index if not exists chapters_subject_idx on chapters (subject_id, class_level);
create index if not exists exam_attempts_user_idx on exam_attempts (user_id, started_at desc);

-- ---------- 2. New account -> profile row (status starts as 'pending') ----------

create or replace function public.handle_new_user()
returns trigger language plpgsql security definer set search_path = public as $$
declare
  v_full_name text := coalesce(nullif(new.raw_user_meta_data->>'full_name',''), nullif(new.raw_user_meta_data->>'display_name',''), 'Student');
  v_username  text := coalesce(new.raw_user_meta_data->>'username', 'user_' || substr(replace(new.id::text,'-',''), 1, 8));
begin
  insert into public.profiles (id, email, username, full_name, display_name, school_name, city, phone_number, class_level, medium, avatar_url)
  values (
    new.id,
    coalesce(new.email, new.id::text || '@local'),
    v_username,
    v_full_name,
    v_full_name,
    coalesce(new.raw_user_meta_data->>'school_name', ''),
    coalesce(new.raw_user_meta_data->>'city', ''),
    coalesce(new.raw_user_meta_data->>'phone_number', ''),
    coalesce((new.raw_user_meta_data->>'class_level')::int, 9),
    coalesce(nullif(new.raw_user_meta_data->>'medium',''), 'bangla'),
    'https://api.dicebear.com/7.x/initials/svg?seed=' || v_username
  )
  on conflict (id) do nothing;
  return new;
end $$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();

-- ---------- 3. Permission helpers ----------

create or replace function is_approved()
returns boolean language sql security definer stable set search_path = public as $$
  select exists (select 1 from profiles where id = auth.uid() and status = 'approved')
$$;

create or replace function is_admin()
returns boolean language sql security definer stable set search_path = public as $$
  select exists (select 1 from user_roles where user_id = auth.uid() and role = 'admin')
$$;

-- Admin creation is SQL-only, never callable from the app.
create or replace function make_admin(admin_email text)
returns void language plpgsql security definer set search_path = public as $$
declare target uuid;
begin
  select id into target from profiles where email = admin_email;
  if target is null then raise exception 'No profile with email %', admin_email; end if;
  insert into user_roles (user_id, role) values (target, 'admin')
  on conflict (user_id) do update set role = 'admin';
end $$;

-- ---------- 4. Row Level Security ----------

alter table profiles          enable row level security;
alter table user_roles        enable row level security;
alter table subjects          enable row level security;
alter table chapters          enable row level security;
alter table mcq_questions     enable row level security;
alter table practice_attempts enable row level security;
alter table cq_questions      enable row level security;
alter table exams             enable row level security;
alter table exam_attempts     enable row level security;

drop policy if exists "read own profile" on profiles;
create policy "read own profile" on profiles for select
  using (id = auth.uid() or is_admin());

drop policy if exists "update own profile" on profiles;
create policy "update own profile" on profiles for update
  using (id = auth.uid()) with check (id = auth.uid());

drop policy if exists "logged in read subjects" on subjects;
create policy "logged in read subjects" on subjects for select to authenticated using (true);

drop policy if exists "logged in read chapters" on chapters;
create policy "logged in read chapters" on chapters for select to authenticated using (true);

drop policy if exists "approved read questions" on mcq_questions;
create policy "approved read questions" on mcq_questions for select to authenticated
  using (is_approved() and review_status = 'approved');

drop policy if exists "admins manage questions" on mcq_questions;
create policy "admins manage questions" on mcq_questions for all to authenticated
  using (is_admin()) with check (is_admin());

drop policy if exists "own attempts read" on practice_attempts;
create policy "own attempts read" on practice_attempts for select to authenticated
  using (user_id = auth.uid() or is_admin());

drop policy if exists "approved read cq" on cq_questions;
create policy "approved read cq" on cq_questions for select to authenticated
  using (is_approved() and review_status = 'approved');

drop policy if exists "admins manage cq" on cq_questions;
create policy "admins manage cq" on cq_questions for all to authenticated
  using (is_admin()) with check (is_admin());

drop policy if exists "approved read exams" on exams;
create policy "approved read exams" on exams for select to authenticated
  using (is_approved() and is_published);

drop policy if exists "admins manage exams" on exams;
create policy "admins manage exams" on exams for all to authenticated
  using (is_admin()) with check (is_admin());

drop policy if exists "own exam attempts" on exam_attempts;
create policy "own exam attempts" on exam_attempts for select to authenticated
  using (user_id = auth.uid() or is_admin());

-- ---------- 5. Practice: server decides if the answer is correct ----------

create or replace function record_practice_answer(
  p_question_id bigint,
  p_chosen int,
  p_seconds int default 0,
  p_client_event_id text default null
) returns jsonb language plpgsql security definer set search_path = public as $$
declare
  q mcq_questions;
  v_correct boolean;
  v_event text := coalesce(p_client_event_id, gen_random_uuid()::text);
begin
  if not is_approved() then raise exception 'Account not approved'; end if;

  select * into q from mcq_questions where id = p_question_id;
  if q.id is null then raise exception 'Question not found'; end if;

  v_correct := (p_chosen = q.correct_index);

  insert into practice_attempts (user_id, question_id, chosen_index, is_correct, seconds_spent, client_event_id)
  values (auth.uid(), p_question_id, p_chosen, v_correct, coalesce(p_seconds, 0), v_event)
  on conflict (user_id, client_event_id) do nothing;

  return jsonb_build_object(
    'correct', v_correct,
    'correct_index', q.correct_index,
    'explanation_bn', q.explanation_bn,
    'explanation_en', q.explanation_en
  );
end $$;

-- ---------- 6. Mistakes library (RLS of practice_attempts still applies) ----------

create or replace view v_mistakes with (security_invoker = true) as
select a.id as attempt_id,
       a.user_id,
       a.question_id,
       a.chosen_index,
       a.created_at,
       q.question_bn,
       q.question_en,
       q.options,
       q.correct_index,
       q.explanation_bn,
       q.explanation_en
from practice_attempts a
join mcq_questions q on q.id = a.question_id
where a.is_correct = false;

grant select on v_mistakes to authenticated;

-- ---------- 7. Exams: start (answers stripped) and submit (server scores) ----------

create or replace function start_exam(p_exam_id bigint)
returns jsonb language plpgsql security definer set search_path = public as $$
declare
  e exams;
  v_attempt bigint;
  v_questions jsonb;
  v_count int;
begin
  if not is_approved() then raise exception 'Account not approved'; end if;

  select * into e from exams where id = p_exam_id and is_published;
  if e.id is null then raise exception 'Exam not available'; end if;

  select coalesce(jsonb_agg(to_jsonb(q)), '[]'::jsonb) into v_questions
  from (
    select id, chapter_id, question_bn, question_en, options, marks
    from mcq_questions
    where chapter_id = e.chapter_id and review_status = 'approved'
    order by random()
    limit e.question_count
  ) q;

  v_count := jsonb_array_length(v_questions);
  if v_count = 0 then raise exception 'No questions in this exam'; end if;

  insert into exam_attempts (exam_id, user_id, max_score)
  values (p_exam_id, auth.uid(), v_count * e.marks_per_question)
  returning id into v_attempt;

  return jsonb_build_object(
    'attempt_id', v_attempt,
    'duration_minutes', e.duration_minutes,
    'passing_percent', e.passing_percent,
    'questions', v_questions
  );
end $$;

create or replace function submit_exam(p_attempt_id bigint, p_answers jsonb)
returns jsonb language plpgsql security definer set search_path = public as $$
declare
  a exam_attempts;
  v_score int;
begin
  select * into a from exam_attempts where id = p_attempt_id and user_id = auth.uid();
  if a.id is null then raise exception 'Attempt not found'; end if;
  if a.status <> 'in_progress' then raise exception 'This exam is already submitted'; end if;

  select coalesce(sum(case when (p_answers->>q.id::text)::int = q.correct_index
                           then e.marks_per_question else 0 end), 0)
  into v_score
  from mcq_questions q
  join exams e on e.id = a.exam_id
  where q.id in (select key::bigint from jsonb_each_text(p_answers));

  update exam_attempts
  set submitted_at = now(), score = v_score, answers = p_answers, status = 'submitted'
  where id = p_attempt_id;

  return jsonb_build_object(
    'score', v_score,
    'max_score', a.max_score,
    'correct', v_score / greatest((select marks_per_question from exams where id = a.exam_id), 1),
    'answered', (select count(*) from jsonb_object_keys(p_answers))
  );
end $$;

-- ---------- 8. Extra columns the app reads for the result screen ----------

-- (kept simple: the app knows how many questions it was given)

-- ---------- 9. Seed content so the app is not empty ----------

insert into subjects (code, name_bn, name_en) values
  ('math',   'গণিত',        'Mathematics'),
  ('sci',    'বিজ্ঞান',      'Science'),
  ('eng',    'ইংরেজি',       'English'),
  ('bgs',    'বাংলাদেশ ও বিশ্বপরিচয়', 'Bangladesh & Global Studies')
on conflict (code) do nothing;

insert into chapters (subject_id, class_level, name_bn, name_en, position)
select s.id, 9, 'বাস্তব সংখ্যা', 'Real Numbers', 1 from subjects s where s.code = 'math'
on conflict do nothing;

insert into chapters (subject_id, class_level, name_bn, name_en, position)
select s.id, 9, 'সেট ও ফাংশন', 'Sets and Functions', 2 from subjects s where s.code = 'math'
on conflict do nothing;

insert into chapters (subject_id, class_level, name_bn, name_en, position)
select s.id, 9, 'পদার্থের অবস্থা', 'States of Matter', 1 from subjects s where s.code = 'sci'
on conflict do nothing;

insert into mcq_questions (chapter_id, question_bn, question_en, options, correct_index, explanation_bn, difficulty, review_status, source_citation)
select c.id,
  '২ এবং ৩ এর মধ্যে কোনটি অমূলদ সংখ্যা?',
  'Which of the following is an irrational number between 2 and 3?',
  '["√5", "2.5", "9/4", "2.25"]'::jsonb,
  0,
  '√5 ≈ 2.236, যা মূলদ নয়, তাই এটি অমূলদ সংখ্যা।',
  'easy', 'approved', 'NCTB Class 9-10 Mathematics, Chapter 1'
from chapters c where c.name_en = 'Real Numbers';

insert into mcq_questions (chapter_id, question_bn, question_en, options, correct_index, explanation_bn, difficulty, review_status, source_citation)
select c.id,
  'যেকোনো মূলদ সংখ্যাকে কী হিসেবে প্রকাশ করা যায়?',
  'Every rational number can be written as:',
  '["p/q যেখানে q ≠ 0", "√p", "p × q", "p + √q"]'::jsonb,
  0,
  'মূলদ সংখ্যা = p/q আকার, যেখানে p ও q পূর্ণসংখ্যা এবং q ≠ 0।',
  'easy', 'approved', 'NCTB Class 9-10 Mathematics, Chapter 1'
from chapters c where c.name_en = 'Real Numbers';

insert into mcq_questions (chapter_id, question_bn, question_en, options, correct_index, explanation_bn, difficulty, review_status, source_citation)
select c.id,
  'একটি সেটের উপাদান সংখ্যাকে কী বলা হয়?',
  'The number of elements in a set is called its:',
  '["উপসেট", "কার্ডিনালিটি", "সার্বিক সেট", "ফাঁকা সেট"]'::jsonb,
  1,
  'সেটের উপাদান সংখ্যাকে কার্ডিনালিটি (cardinality) বলে।',
  'easy', 'approved', 'NCTB Class 9-10 Mathematics, Chapter 2'
from chapters c where c.name_en = 'Sets and Functions';

insert into cq_questions (chapter_id, stem_bn, sub_questions, model_answers, marks, review_status)
select c.id,
  'ক ও খ দুটি সংখ্যা যেখানে ক = √5 এবং খ = 2.2360679...',
  '["ক সংখ্যাটি মূলদ না অমূলদ — কারণসহ লেখো।", "খ সংখ্যাটি rational হলে ভগ্নাংশে প্রকাশ করো।", "ক ও খ এর পার্থক্য নির্ণয় করো।", "উপরের আলোকে অমূলদ সংখ্যার দুটি বৈশিষ্ট্য লেখো।"]'::jsonb,
  '["ক = √5 অমূলদ, কারণ একে p/q আকারে লেখা যায় না।", "খ = 2.2360679... কর্তিত মান, প্রকৃত মূলদ নয়; 22360679/10000000 একটি আসন্ন মান।", "√5 − 2.2360679 ≈ 0.00007 (আসন্ন)।", "অমূলদ সংখ্যার দশমিক বিস্তার অসীম ও অনাবৃত্ত; একে ভগ্নাংশে প্রকাশ করা যায় না।"]'::jsonb,
  10, 'approved'
from chapters c where c.name_en = 'Real Numbers';

insert into exams (chapter_id, title_bn, title_en, question_count, duration_minutes, marks_per_question, passing_percent, is_published)
select c.id, 'বাস্তব সংখ্যা — অধ্যায় টেস্ট', 'Real Numbers — Chapter Test', 3, 5, 1, 40, true
from chapters c where c.name_en = 'Real Numbers';

-- Done. Now make yourself admin after signing up:
--   select make_admin('your@email.com');
