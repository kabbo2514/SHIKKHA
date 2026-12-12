-- ============================================================
-- Shikkha — give the admin panel to SELECTED accounts only
-- Paste this whole file into Supabase -> SQL Editor -> Run.
-- It replaces the open console layer (open_admin.sql).
--
-- After it runs:
--   * Your account (v_owner at the end of this file) is admin + approved.
--   * Only accounts with role = 'admin' can open the panel.
--   * Every admin_* function in the database refuses other people.
--
-- To add a student: open the app as admin -> Admin -> Users ->
-- "Make admin". To remove: same screen -> "Remove admin".
-- ============================================================

-- Your account is set in the v_owner line at the END of this file.
-- Change that one line if your main email is different.

-- ============================================================
-- NCTB Learn — admin layer
-- Run after schema.sql:  bun run supabase/apply.js supabase/admin.sql
-- Every function below is SECURITY DEFINER but refuses anyone
-- who is not an admin, so the app can never escalate itself.
-- ============================================================

-- Users may read their own role row (the app uses this to show the
-- admin tab); admins may read every role.
alter table user_roles enable row level security;
drop policy if exists "read own role" on user_roles;
create policy "read own role" on user_roles for select to authenticated
  using (user_id = auth.uid() or is_admin());

-- Admin creation from SQL only. Never callable by anon/authenticated.
revoke execute on function make_admin(text) from public, anon, authenticated;

-- ---------- who am I ----------

create or replace function admin_my_role()
returns jsonb language plpgsql security definer set search_path = public as $$
declare v_role text;
begin
  if auth.uid() is null then return jsonb_build_object('role', 'student'); end if;
  select role into v_role from user_roles where user_id = auth.uid();
  return jsonb_build_object('role', coalesce(v_role, 'student'));
end $$;

-- ---------- users ----------

create or replace function admin_list_users(p_search text default null)
returns jsonb language plpgsql security definer set search_path = public as $$
declare v_users jsonb;
begin
  if not is_admin() then raise exception 'Admins only'; end if;

  select coalesce(jsonb_agg(row order by row->>'created_at' desc), '[]'::jsonb) into v_users
  from (
    select jsonb_build_object(
      'id', p.id,
      'email', p.email,
      'display_name', p.display_name,
      'class_level', p.class_level,
      'medium', p.medium,
      'status', p.status,
      'role', coalesce(r.role, 'student'),
      'created_at', p.created_at,
      'approved_at', p.approved_at
    ) as row
    from profiles p
    left join user_roles r on r.user_id = p.id
    where coalesce(p_search, '') = ''
       or p.email ilike '%' || p_search || '%'
       or p.display_name ilike '%' || p_search || '%'
  ) t;

  return jsonb_build_object('users', v_users);
end $$;

create or replace function admin_set_user_status(p_user_id uuid, p_status text)
returns jsonb language plpgsql security definer set search_path = public as $$
declare v_email text;
begin
  if not is_admin() then raise exception 'Admins only'; end if;
  if p_status not in ('pending','approved','rejected','suspended','banned') then
    raise exception 'Unknown status %', p_status;
  end if;

  update profiles
     set status = p_status,
         approved_at = case when p_status = 'approved' then now() else approved_at end
   where id = p_user_id
   returning email into v_email;

  if v_email is null then raise exception 'User not found'; end if;
  return jsonb_build_object('email', v_email, 'status', p_status);
end $$;

-- Promote/demote. The last admin can never be demoted.
create or replace function admin_set_role(p_user_id uuid, p_role text)
returns jsonb language plpgsql security definer set search_path = public as $$
declare
  v_admins int;
  v_current text;
begin
  if not is_admin() then raise exception 'Admins only'; end if;
  if p_role not in ('student','admin') then raise exception 'Unknown role %', p_role; end if;

  select role into v_current from user_roles where user_id = p_user_id;

  if p_role = 'student' and coalesce(v_current, 'student') = 'admin' then
    select count(*) into v_admins from user_roles where role = 'admin';
    if v_admins <= 1 then raise exception 'At least one admin must remain'; end if;
  end if;

  insert into user_roles (user_id, role) values (p_user_id, p_role)
  on conflict (user_id) do update set role = excluded.role;

  return jsonb_build_object('user_id', p_user_id, 'role', p_role);
end $$;

-- ---------- chapters (flat list for pickers) ----------

create or replace function admin_chapters()
returns jsonb language plpgsql security definer set search_path = public as $$
begin
  if not is_admin() then raise exception 'Admins only'; end if;

  return jsonb_build_object('chapters', (
    select coalesce(jsonb_agg(jsonb_build_object(
      'id', c.id,
      'name_bn', c.name_bn,
      'name_en', c.name_en,
      'class_level', c.class_level,
      'subject_id', c.subject_id,
      'subject_bn', s.name_bn,
      'subject_en', s.name_en
    ) order by s.id, c.position, c.id), '[]'::jsonb)
    from chapters c join subjects s on s.id = c.subject_id
  ));
end $$;

-- ---------- MCQ bank ----------

create or replace function admin_list_mcqs(p_chapter_id bigint default null, p_search text default null)
returns jsonb language plpgsql security definer set search_path = public as $$
declare v jsonb;
begin
  if not is_admin() then raise exception 'Admins only'; end if;

  select coalesce(jsonb_agg(jsonb_build_object(
    'id', q.id,
    'chapter_id', q.chapter_id,
    'chapter_bn', c.name_bn,
    'question_bn', q.question_bn,
    'question_en', q.question_en,
    'options', q.options,
    'correct_index', q.correct_index,
    'explanation_bn', q.explanation_bn,
    'explanation_en', q.explanation_en,
    'difficulty', q.difficulty,
    'marks', q.marks,
    'review_status', q.review_status,
    'created_at', q.created_at
  ) order by q.id desc), '[]'::jsonb) into v
  from mcq_questions q
  join chapters c on c.id = q.chapter_id
  where (p_chapter_id is null or q.chapter_id = p_chapter_id)
    and (coalesce(p_search, '') = ''
         or q.question_bn ilike '%' || p_search || '%'
         or coalesce(q.question_en, '') ilike '%' || p_search || '%');

  return jsonb_build_object('questions', v);
end $$;

create or replace function admin_get_mcq(p_id bigint)
returns jsonb language plpgsql security definer set search_path = public as $$
declare v jsonb;
begin
  if not is_admin() then raise exception 'Admins only'; end if;

  select jsonb_build_object(
    'id', q.id,
    'chapter_id', q.chapter_id,
    'question_bn', q.question_bn,
    'question_en', q.question_en,
    'options', q.options,
    'correct_index', q.correct_index,
    'explanation_bn', q.explanation_bn,
    'explanation_en', q.explanation_en,
    'difficulty', q.difficulty,
    'marks', q.marks,
    'review_status', q.review_status
  ) into v
  from mcq_questions q where q.id = p_id;

  if v is null then raise exception 'Question not found'; end if;
  return jsonb_build_object('question', v);
end $$;

create or replace function admin_save_mcq(
  p_chapter_id bigint,
  p_question_bn text,
  p_question_en text default null,
  p_options jsonb default '[]'::jsonb,
  p_correct_index int default 0,
  p_explanation_bn text default null,
  p_explanation_en text default null,
  p_difficulty text default 'medium',
  p_marks int default 1,
  p_review_status text default 'approved',
  p_id bigint default null
) returns jsonb language plpgsql security definer set search_path = public as $$
declare v_id bigint;
begin
  if not is_admin() then raise exception 'Admins only'; end if;
  if coalesce(length(btrim(p_question_bn)), 0) = 0 then raise exception 'Question text is required'; end if;
  if jsonb_typeof(p_options) <> 'array' or jsonb_array_length(p_options) < 2 then
    raise exception 'At least two options are required';
  end if;
  if p_correct_index < 0 or p_correct_index >= jsonb_array_length(p_options) then
    raise exception 'Correct option is out of range';
  end if;
  if p_difficulty not in ('easy','medium','hard') then raise exception 'Unknown difficulty'; end if;
  if p_review_status not in ('draft','approved','archived') then raise exception 'Unknown status'; end if;

  if p_id is null then
    insert into mcq_questions
      (chapter_id, question_bn, question_en, options, correct_index,
       explanation_bn, explanation_en, difficulty, marks, review_status)
    values
      (p_chapter_id, btrim(p_question_bn), p_question_en, p_options, p_correct_index,
       p_explanation_bn, p_explanation_en, p_difficulty, greatest(p_marks, 1), p_review_status)
    returning id into v_id;
  else
    update mcq_questions set
      chapter_id = p_chapter_id,
      question_bn = btrim(p_question_bn),
      question_en = p_question_en,
      options = p_options,
      correct_index = p_correct_index,
      explanation_bn = p_explanation_bn,
      explanation_en = p_explanation_en,
      difficulty = p_difficulty,
      marks = greatest(p_marks, 1),
      review_status = p_review_status,
      version = version + 1
    where id = p_id
    returning id into v_id;
    if v_id is null then raise exception 'Question not found'; end if;
  end if;

  return jsonb_build_object('id', v_id);
end $$;

create or replace function admin_delete_mcq(p_id bigint)
returns jsonb language plpgsql security definer set search_path = public as $$
begin
  if not is_admin() then raise exception 'Admins only'; end if;
  delete from mcq_questions where id = p_id;
  return jsonb_build_object('ok', true);
end $$;

-- ---------- CQ bank ----------

create or replace function admin_list_cqs(p_chapter_id bigint default null)
returns jsonb language plpgsql security definer set search_path = public as $$
declare v jsonb;
begin
  if not is_admin() then raise exception 'Admins only'; end if;

  select coalesce(jsonb_agg(jsonb_build_object(
    'id', q.id,
    'chapter_id', q.chapter_id,
    'chapter_bn', c.name_bn,
    'stem_bn', q.stem_bn,
    'sub_questions', q.sub_questions,
    'model_answers', q.model_answers,
    'marks', q.marks,
    'review_status', q.review_status
  ) order by q.id desc), '[]'::jsonb) into v
  from cq_questions q join chapters c on c.id = q.chapter_id
  where (p_chapter_id is null or q.chapter_id = p_chapter_id);

  return jsonb_build_object('questions', v);
end $$;

create or replace function admin_get_cq(p_id bigint)
returns jsonb language plpgsql security definer set search_path = public as $$
declare v jsonb;
begin
  if not is_admin() then raise exception 'Admins only'; end if;

  select jsonb_build_object(
    'id', q.id,
    'chapter_id', q.chapter_id,
    'stem_bn', q.stem_bn,
    'sub_questions', q.sub_questions,
    'model_answers', q.model_answers,
    'marks', q.marks,
    'review_status', q.review_status
  ) into v from cq_questions q where q.id = p_id;

  if v is null then raise exception 'CQ not found'; end if;
  return jsonb_build_object('question', v);
end $$;

create or replace function admin_save_cq(
  p_chapter_id bigint,
  p_stem_bn text,
  p_sub_questions jsonb default '[]'::jsonb,
  p_model_answers jsonb default '[]'::jsonb,
  p_marks int default 10,
  p_review_status text default 'approved',
  p_id bigint default null
) returns jsonb language plpgsql security definer set search_path = public as $$
declare v_id bigint;
begin
  if not is_admin() then raise exception 'Admins only'; end if;
  if coalesce(length(btrim(p_stem_bn)), 0) = 0 then raise exception 'Stem is required'; end if;
  if jsonb_typeof(p_sub_questions) <> 'array' or jsonb_array_length(p_sub_questions) = 0 then
    raise exception 'Add at least one sub-question';
  end if;
  if p_review_status not in ('draft','approved','archived') then raise exception 'Unknown status'; end if;

  if p_id is null then
    insert into cq_questions (chapter_id, stem_bn, sub_questions, model_answers, marks, review_status)
    values (p_chapter_id, btrim(p_stem_bn), p_sub_questions, p_model_answers, greatest(p_marks, 1), p_review_status)
    returning id into v_id;
  else
    update cq_questions set
      chapter_id = p_chapter_id,
      stem_bn = btrim(p_stem_bn),
      sub_questions = p_sub_questions,
      model_answers = p_model_answers,
      marks = greatest(p_marks, 1),
      review_status = p_review_status
    where id = p_id
    returning id into v_id;
    if v_id is null then raise exception 'CQ not found'; end if;
  end if;

  return jsonb_build_object('id', v_id);
end $$;

create or replace function admin_delete_cq(p_id bigint)
returns jsonb language plpgsql security definer set search_path = public as $$
begin
  if not is_admin() then raise exception 'Admins only'; end if;
  delete from cq_questions where id = p_id;
  return jsonb_build_object('ok', true);
end $$;

-- Done. Promote yourself once with SQL:  select make_admin('you@email.com');

-- ============================================================
-- Keep the owner in, and prove who can see the panel
-- ============================================================
do $$
declare
  v_owner text := 'kabbo2514@gmail.com';   -- <-- your main account
begin
  if not exists (select 1 from profiles where lower(email) = lower(v_owner)) then
    raise exception 'No account with email %. Sign up with that email first.', v_owner;
  end if;

  perform make_admin(v_owner);

  update profiles
     set status = 'approved',
         approved_at = coalesce(approved_at, now())
   where lower(email) = lower(v_owner);

  raise notice 'Owner % is admin and approved.', v_owner;
end $$;

-- The role check is a plain lookup, so a signed-in student reads 'student'.
-- Show it back to you: every account that can open the panel is role = admin
-- AND status = approved.
select p.email,
       p.status,
       coalesce(ur.role, 'student') as role,
       (p.status = 'approved' and coalesce(ur.role, 'student') = 'admin') as can_open_panel
from profiles p
left join user_roles ur on ur.user_id = p.id
order by can_open_panel desc, p.created_at;
