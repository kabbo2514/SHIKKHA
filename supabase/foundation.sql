-- ============================================================
-- Shikkha — foundation for the Extended Release
--   * app_config      : server-owned tunables (XP values, limits, flags)
--   * audit_log       : permanent record of every privileged action
--   * xp_ledger       : server-side XP, idempotent per source event
--   * notifications   : in-app notification queue
--   * device_tokens   : FCM tokens (one row per device)
--   * notification_prefs : per-account switches
--
-- Safe to run more than once.
-- ============================================================

-- ---------- 1. Config ----------
create table if not exists public.app_config (
  key text primary key,
  value jsonb not null,
  updated_at timestamptz not null default now()
);

insert into public.app_config (key, value) values
  ('xp.correct_answer',        '2'::jsonb),
  ('xp.exam_point',            '10'::jsonb),
  ('xp.match_win',             '120'::jsonb),
  ('xp.match_draw',            '70'::jsonb),
  ('xp.match_loss',            '20'::jsonb),
  ('match.question_count',     '15'::jsonb),
  ('match.question_seconds',   '10'::jsonb),
  ('match.disconnect_grace_s', '30'::jsonb),
  ('match.rated_per_day',      '3'::jsonb),
  ('chat.messages_per_minute', '30'::jsonb),
  ('chat.group_max_members',   '180'::jsonb),
  ('chat.report_days',         '10'::jsonb),
  ('video.max_downloads',      '3'::jsonb),
  ('monetization_enabled',     'false'::jsonb)
on conflict (key) do nothing;

alter table public.app_config enable row level security;
-- Only admins read the raw config; the app gets the values it needs from RPCs.
drop policy if exists app_config_admin_read on public.app_config;
create policy app_config_admin_read on public.app_config
  for select to authenticated using (public.is_admin());

-- ---------- 2. Audit log ----------
create table if not exists public.audit_log (
  id bigint generated always as identity primary key,
  actor_id uuid references public.profiles(id) on delete set null,
  actor_role text,
  action text not null,
  target_type text,
  target_id text,
  detail jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);
create index if not exists audit_log_created_idx on public.audit_log (created_at desc);
create index if not exists audit_log_target_idx on public.audit_log (target_type, target_id);

alter table public.audit_log enable row level security;
-- Admins may read; nobody may write from a client. Only definer functions insert.
drop policy if exists audit_admin_read on public.audit_log;
create policy audit_admin_read on public.audit_log
  for select to authenticated using (public.is_admin());

-- ---------- 3. XP ledger ----------
create table if not exists public.xp_ledger (
  id bigint generated always as identity primary key,
  user_id uuid not null references public.profiles(id) on delete cascade,
  amount int not null check (amount <> 0),
  reason text not null,
  source_key text not null,
  created_at timestamptz not null default now(),
  unique (user_id, source_key)
);
create index if not exists xp_ledger_user_idx on public.xp_ledger (user_id, created_at desc);

alter table public.xp_ledger enable row level security;
drop policy if exists xp_own_read on public.xp_ledger;
create policy xp_own_read on public.xp_ledger
  for select to authenticated using (user_id = auth.uid() or public.is_admin());
-- No client insert/update/delete policy: XP is only ever granted by the server.

create or replace function public.award_xp(
  p_user uuid,
  p_amount int,
  p_reason text,
  p_key text
) returns bigint
language plpgsql
security definer
set search_path = ''
as $$
declare total bigint;
begin
  if p_amount is null or p_amount = 0 then
    raise exception 'award_xp: amount must be non-zero';
  end if;
  if not exists (
    select 1 from public.profiles where id = p_user and status = 'approved'
  ) then
    raise exception 'award_xp: account is not approved';
  end if;

  insert into public.xp_ledger (user_id, amount, reason, source_key)
  values (p_user, p_amount, p_reason, p_key)
  on conflict (user_id, source_key) do nothing;

  select coalesce(sum(amount), 0) into total
    from public.xp_ledger where user_id = p_user;
  return total;
end;
$$;

-- Clients must not be able to mint XP for themselves or anyone else.
revoke all on function public.award_xp(uuid, int, text, text) from public, authenticated, anon;

create or replace function public.my_xp()
returns bigint
language sql
security definer
set search_path = public
stable
as $$
  select coalesce(sum(amount), 0)::bigint
    from xp_ledger
   where user_id = auth.uid();
$$;

grant execute on function public.my_xp() to authenticated;

-- Practice XP: 2 per correct answer, keyed on the attempt row so a retried
-- request can never double-pay.
create or replace function public.xp_after_practice()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare amt int;
begin
  if new.is_correct is not true then
    return new;
  end if;
  select coalesce((value)::text::int, 0) into amt
    from public.app_config where key = 'xp.correct_answer';
  if coalesce(amt, 0) <> 0 then
    perform public.award_xp(new.user_id, amt, 'practice_correct', 'practice:' || new.id);
  end if;
  return new;
end;
$$;

drop trigger if exists xp_practice_trigger on public.practice_attempts;
create trigger xp_practice_trigger
  after insert on public.practice_attempts
  for each row execute function public.xp_after_practice();

-- Exam XP: granted once, when the attempt is submitted with a score.
create or replace function public.xp_after_exam()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare amt int; per_point int;
begin
  if new.status <> 'submitted' then
    return new;
  end if;
  if old.status = 'submitted' then
    return new;
  end if;
  select coalesce((value)::text::int, 0) into per_point
    from public.app_config where key = 'xp.exam_point';
  amt := coalesce(per_point, 0) * coalesce(new.score, 0);
  if amt <> 0 then
    perform public.award_xp(new.user_id, amt, 'exam_submitted', 'exam:' || new.id);
  end if;
  return new;
end;
$$;

drop trigger if exists xp_exam_trigger on public.exam_attempts;
create trigger xp_exam_trigger
  after update on public.exam_attempts
  for each row execute function public.xp_after_exam();

-- Backfill history so the first ledger read matches the old leaderboard.
insert into public.xp_ledger (user_id, amount, reason, source_key)
select user_id, 2, 'practice_correct', 'practice:' || id
  from public.practice_attempts
 where is_correct is true
on conflict (user_id, source_key) do nothing;

insert into public.xp_ledger (user_id, amount, reason, source_key)
select user_id, 10 * coalesce(score, 0), 'exam_submitted', 'exam:' || id
  from public.exam_attempts
 where status = 'submitted' and coalesce(score, 0) > 0
on conflict (user_id, source_key) do nothing;

-- Leaderboard now reads the ledger, so every XP point has an audit trail.
create or replace function public.leaderboard(p_period text default 'week')
returns table (display_name text, class_level int, xp bigint, rnk bigint)
language sql
security definer
set search_path = public
stable
as $$
with agg as (
  select l.user_id, sum(l.amount)::bigint as xp
    from xp_ledger l
   where case p_period
           when 'today' then l.created_at >= date_trunc('day', now())
           when 'week'  then l.created_at >= now() - interval '7 days'
           else true
         end
   group by l.user_id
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

-- ---------- 4. Notifications ----------
create table if not exists public.notifications (
  id bigint generated always as identity primary key,
  user_id uuid not null references public.profiles(id) on delete cascade,
  kind text not null,
  payload jsonb not null default '{}'::jsonb,
  deep_link text,
  read_at timestamptz,
  created_at timestamptz not null default now()
);
create index if not exists notifications_user_idx
  on public.notifications (user_id, created_at desc);

alter table public.notifications enable row level security;
drop policy if exists notifications_own_read on public.notifications;
create policy notifications_own_read on public.notifications
  for select to authenticated using (user_id = auth.uid());
drop policy if exists notifications_own_update on public.notifications;
create policy notifications_own_update on public.notifications
  for update to authenticated
  using (user_id = auth.uid())
  with check (user_id = auth.uid());
-- Insert happens only through notify_user() (definer), never from a client.

create or replace function public.notify_user(
  p_user uuid,
  p_kind text,
  p_payload jsonb default '{}'::jsonb,
  p_link text default null
) returns bigint
language plpgsql
security definer
set search_path = ''
as $$
declare new_id bigint;
begin
  insert into public.notifications (user_id, kind, payload, deep_link)
  values (p_user, p_kind, coalesce(p_payload, '{}'::jsonb), p_link)
  returning id into new_id;
  return new_id;
end;
$$;

revoke all on function public.notify_user(uuid, text, jsonb, text) from public, authenticated, anon;

create or replace function public.my_notifications(p_limit int default 50)
returns table (
  id bigint,
  kind text,
  payload jsonb,
  deep_link text,
  read_at timestamptz,
  created_at timestamptz
)
language sql
security definer
set search_path = public
stable
as $$
  select n.id, n.kind, n.payload, n.deep_link, n.read_at, n.created_at
    from notifications n
   where n.user_id = auth.uid()
   order by n.created_at desc
   limit least(coalesce(p_limit, 50), 100);
$$;

create or replace function public.unread_notifications()
returns bigint
language sql
security definer
set search_path = public
stable
as $$
  select count(*)::bigint
    from notifications
   where user_id = auth.uid() and read_at is null;
$$;

create or replace function public.mark_notifications_read(p_ids bigint[] default null)
returns bigint
language plpgsql
security definer
set search_path = public
as $$
declare touched bigint;
begin
  update notifications
     set read_at = now()
   where user_id = auth.uid()
     and read_at is null
     and (p_ids is null or id = any(p_ids));
  get diagnostics touched = row_count;
  return touched;
end;
$$;

grant execute on function public.my_notifications(int) to authenticated;
grant execute on function public.unread_notifications() to authenticated;
grant execute on function public.mark_notifications_read(bigint[]) to authenticated;

-- ---------- 5. Device tokens and preferences ----------
create table if not exists public.device_tokens (
  id bigint generated always as identity primary key,
  user_id uuid not null references public.profiles(id) on delete cascade,
  token text not null unique,
  platform text not null default 'android' check (platform in ('android')),
  lock_screen_preview boolean not null default false,
  created_at timestamptz not null default now(),
  last_seen_at timestamptz not null default now()
);
create index if not exists device_tokens_user_idx on public.device_tokens (user_id);

alter table public.device_tokens enable row level security;
drop policy if exists device_tokens_own on public.device_tokens;
create policy device_tokens_own on public.device_tokens
  for all to authenticated
  using (user_id = auth.uid())
  with check (user_id = auth.uid());

create or replace function public.register_device_token(
  p_token text,
  p_lock_screen_preview boolean default false
) returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  if auth.uid() is null then
    raise exception 'not signed in';
  end if;
  insert into public.device_tokens (user_id, token, lock_screen_preview, last_seen_at)
  values (auth.uid(), p_token, coalesce(p_lock_screen_preview, false), now())
  on conflict (token) do update
    set user_id = auth.uid(),
        lock_screen_preview = excluded.lock_screen_preview,
        last_seen_at = now();
end;
$$;

grant execute on function public.register_device_token(text, boolean) to authenticated;

create table if not exists public.notification_prefs (
  user_id uuid primary key references public.profiles(id) on delete cascade,
  show_online boolean not null default true,
  show_message_text boolean not null default false,
  quiet_hours boolean not null default false,
  push_social boolean not null default true,
  push_matches boolean not null default true,
  push_content boolean not null default true,
  push_reminders boolean not null default true,
  updated_at timestamptz not null default now()
);

alter table public.notification_prefs enable row level security;
drop policy if exists prefs_own_read on public.notification_prefs;
create policy prefs_own_read on public.notification_prefs
  for select to authenticated using (user_id = auth.uid());
drop policy if exists prefs_own_write on public.notification_prefs;
create policy prefs_own_write on public.notification_prefs
  for update to authenticated
  using (user_id = auth.uid())
  with check (user_id = auth.uid());

create or replace function public.my_prefs()
returns public.notification_prefs
language plpgsql
security definer
set search_path = ''
as $$
declare row_out public.notification_prefs;
begin
  insert into public.notification_prefs (user_id)
  values (auth.uid())
  on conflict (user_id) do nothing;
  select * into row_out from public.notification_prefs where user_id = auth.uid();
  return row_out;
end;
$$;

create or replace function public.set_notification_pref(p_key text, p_value boolean)
returns public.notification_prefs
language plpgsql
security definer
set search_path = ''
as $$
begin
  if p_key not in ('show_online','show_message_text','quiet_hours',
                   'push_social','push_matches','push_content','push_reminders') then
    raise exception 'unknown preference %', p_key;
  end if;

  insert into public.notification_prefs (user_id) values (auth.uid())
  on conflict (user_id) do nothing;

  execute format(
    'update public.notification_prefs set %I = $1, updated_at = now() where user_id = $2',
    p_key
  ) using p_value, auth.uid();

  return public.my_prefs();
end;
$$;

grant execute on function public.my_prefs() to authenticated;
grant execute on function public.set_notification_pref(text, boolean) to authenticated;

-- ---------- 6. Admin helper used by the console ----------
create or replace function public.admin_audit_log(p_limit int default 100)
returns table (
  id bigint,
  actor_name text,
  actor_role text,
  action text,
  target_type text,
  target_id text,
  detail jsonb,
  created_at timestamptz
)
language sql
security definer
set search_path = public
stable
as $$
  select a.id, coalesce(p.display_name, 'system'), a.actor_role,
         a.action, a.target_type, a.target_id, a.detail, a.created_at
    from audit_log a
    left join profiles p on p.id = a.actor_id
   where public.is_admin()
   order by a.created_at desc
   limit least(coalesce(p_limit, 100), 200);
$$;

grant execute on function public.admin_audit_log(int) to authenticated;

-- Admin actions now leave a permanent trail.
create or replace function public.log_admin_action(
  p_action text,
  p_target_type text default null,
  p_target_id text default null,
  p_detail jsonb default '{}'::jsonb
) returns bigint
language plpgsql
security definer
set search_path = ''
as $$
declare new_id bigint;
begin
  if not public.is_admin() then
    raise exception 'admin only';
  end if;
  insert into public.audit_log (actor_id, actor_role, action, target_type, target_id, detail)
  values (auth.uid(), 'admin', p_action, p_target_type, p_target_id, coalesce(p_detail, '{}'::jsonb))
  returning id into new_id;
  return new_id;
end;
$$;

grant execute on function public.log_admin_action(text, text, text, jsonb) to authenticated;

-- Table-returning XP total: easier for the client to decode than a bare scalar.
create or replace function public.my_xp_info()
returns table (xp bigint)
language sql
security definer
set search_path = public
stable
as $$
  select coalesce(sum(amount), 0)::bigint as xp
    from xp_ledger
   where user_id = auth.uid();
$$;

grant execute on function public.my_xp_info() to authenticated;
