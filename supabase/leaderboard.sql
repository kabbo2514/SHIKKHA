-- Shikkha leaderboard, computed from real attempt rows (no invented XP).
-- XP = 10 per correct practice answer + 10 per exam point scored.
create or replace function public.leaderboard(p_period text default 'week')
returns table (display_name text, class_level int, xp bigint, rnk bigint)
language sql
security definer
set search_path = public
stable
as $$
with marks as (
  select user_id, case when is_correct then 1 else 0 end as correct, 0 as exam_score, created_at
    from practice_attempts
  union all
  select user_id, 0, coalesce(score, 0), coalesce(submitted_at, started_at)
    from exam_attempts
   where status = 'submitted'
), agg as (
  select user_id, (10 * sum(correct) + 10 * sum(exam_score))::bigint as xp
    from marks
   where case p_period
           when 'today' then created_at >= date_trunc('day', now())
           when 'week'  then created_at >= now() - interval '7 days'
           else true
         end
   group by user_id
)
select p.display_name,
       p.class_level,
       a.xp,
       row_number() over (order by a.xp desc, p.display_name asc) as rnk
  from agg a
  join profiles p on p.id = a.user_id
 where p.status = 'approved'
 order by a.xp desc, p.display_name asc
 limit 50;
$$;

grant execute on function public.leaderboard(text) to authenticated;
