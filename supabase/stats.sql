-- ============================================================
-- NCTB Learn — read-only statistics helpers
-- Run once (after schema.sql) in Supabase → SQL Editor,
-- or with: bun run supabase/apply.js supabase/stats.sql
-- Every function only ever returns rows for auth.uid().
-- ============================================================

create or replace function public.my_practice_log()
returns jsonb language plpgsql security definer stable set search_path = public as $$
declare v jsonb;
begin
  if auth.uid() is null then raise exception 'Not signed in'; end if;
  select coalesce(jsonb_agg(to_jsonb(x)), '[]'::jsonb) into v
  from (
    select a.id as attempt_id,
           a.question_id,
           q.chapter_id,
           c.subject_id,
           a.is_correct,
           a.seconds_spent,
           a.created_at
    from practice_attempts a
    join mcq_questions q on q.id = a.question_id
    join chapters c on c.id = q.chapter_id
    where a.user_id = auth.uid()
    order by a.created_at desc
    limit 500
  ) x;
  return jsonb_build_object('attempts', v);
end $$;

create or replace function public.my_exam_log()
returns jsonb language plpgsql security definer stable set search_path = public as $$
declare v jsonb;
begin
  if auth.uid() is null then raise exception 'Not signed in'; end if;
  select coalesce(jsonb_agg(to_jsonb(x)), '[]'::jsonb) into v
  from (
    select a.id as attempt_id,
           a.exam_id,
           e.title_bn,
           e.title_en,
           e.chapter_id,
           c.subject_id,
           a.score,
           a.max_score,
           a.submitted_at,
           a.status
    from exam_attempts a
    join exams e on e.id = a.exam_id
    join chapters c on c.id = e.chapter_id
    where a.user_id = auth.uid()
      and a.status = 'submitted'
    order by a.submitted_at desc
    limit 100
  ) x;
  return jsonb_build_object('attempts', v);
end $$;

revoke execute on function public.my_practice_log() from public, anon;
revoke execute on function public.my_exam_log() from public, anon;
grant execute on function public.my_practice_log() to authenticated;
grant execute on function public.my_exam_log() to authenticated;
