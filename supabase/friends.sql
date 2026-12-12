-- ============================================================
-- Shikkha — Phase B: friends, blocking and reports
-- Paste this whole file into Supabase → SQL Editor → Run.
-- Safe to run more than once.
--
-- Rules this file enforces:
--   * Students never write friendship/block/report rows directly.
--     Every change goes through a security-definer function that
--     checks who is calling (auth.uid()) and what they are allowed to do.
--   * Only approved accounts appear in search and can send requests.
--   * A block hides both people from each other and drops the friendship.
--   * Nobody can read another student's email through search.
-- ============================================================

-- ---------- 1. Tables ----------

create table if not exists public.friendships (
  id bigint generated always as identity primary key,
  requester_id uuid not null references public.profiles(id) on delete cascade,
  addressee_id uuid not null references public.profiles(id) on delete cascade,
  status text not null default 'pending'
    check (status in ('pending','accepted','declined')),
  created_at timestamptz not null default now(),
  responded_at timestamptz,
  constraint friendships_not_self check (requester_id <> addressee_id),
  constraint friendships_pair_key unique (requester_id, addressee_id)
);

create index if not exists friendships_requester_idx
  on public.friendships (requester_id, status);
create index if not exists friendships_addressee_idx
  on public.friendships (addressee_id, status);

create table if not exists public.blocks (
  blocker_id uuid not null references public.profiles(id) on delete cascade,
  blocked_id uuid not null references public.profiles(id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (blocker_id, blocked_id),
  constraint blocks_not_self check (blocker_id <> blocked_id)
);

create table if not exists public.reports (
  id bigint generated always as identity primary key,
  reporter_id uuid not null references public.profiles(id) on delete cascade,
  target_user_id uuid not null references public.profiles(id) on delete cascade,
  reason text not null
    check (reason in ('harassment','spam','fake_account','inappropriate','other')),
  details text check (details is null or char_length(details) <= 1000),
  status text not null default 'open'
    check (status in ('open','reviewed','actioned','dismissed')),
  created_at timestamptz not null default now(),
  constraint reports_not_self check (reporter_id <> target_user_id)
);

create index if not exists reports_status_idx on public.reports (status, created_at desc);

-- ---------- 2. Helpers ----------

-- True when either side has blocked the other. Internal only.
create or replace function public.is_blocked_between(a uuid, b uuid)
returns boolean
language sql
security definer
stable
set search_path = public
as $$
  select exists (
    select 1 from blocks
     where (blocker_id = a and blocked_id = b)
        or (blocker_id = b and blocked_id = a)
  );
$$;

revoke all on function public.is_blocked_between(uuid, uuid) from public, authenticated, anon;

-- ---------- 3. Row Level Security ----------
-- Read-only for the two people involved. All writes come from the RPCs below.

alter table public.friendships enable row level security;
alter table public.blocks      enable row level security;
alter table public.reports     enable row level security;

drop policy if exists friendships_own_read on public.friendships;
create policy friendships_own_read on public.friendships
  for select to authenticated
  using (requester_id = auth.uid() or addressee_id = auth.uid() or public.is_admin());

drop policy if exists blocks_own_read on public.blocks;
create policy blocks_own_read on public.blocks
  for select to authenticated
  using (blocker_id = auth.uid() or public.is_admin());

drop policy if exists reports_own_read on public.reports;
create policy reports_own_read on public.reports
  for select to authenticated
  using (reporter_id = auth.uid() or public.is_admin());

-- ---------- 4. Search ----------
-- Returns public fields only (never email), and marks the current
-- relationship so the list can render the right button.

create or replace function public.search_students(p_query text)
returns table (
  id uuid,
  username text,
  display_name text,
  class_level int,
  avatar_url text,
  relationship text
)
language sql
security definer
stable
set search_path = public
as $$
  select
    p.id,
    p.username,
    p.display_name,
    p.class_level,
    p.avatar_url,
    case
      when is_blocked_between(auth.uid(), p.id) then 'blocked'
      when exists (
        select 1 from friendships f
         where f.status = 'accepted'
           and ((f.requester_id = auth.uid() and f.addressee_id = p.id)
             or (f.addressee_id = auth.uid() and f.requester_id = p.id))
      ) then 'friends'
      when exists (
        select 1 from friendships f
         where f.status = 'pending'
           and f.requester_id = auth.uid() and f.addressee_id = p.id
      ) then 'request_sent'
      when exists (
        select 1 from friendships f
         where f.status = 'pending'
           and f.addressee_id = auth.uid() and f.requester_id = p.id
      ) then 'request_received'
      else 'none'
    end
  from profiles p
  where is_approved()
    and p.id <> auth.uid()
    and p.status = 'approved'
    and not exists (
      select 1 from blocks b
       where b.blocker_id = p.id and b.blocked_id = auth.uid()
    )
    and nullif(trim(p_query), '') is not null
    and char_length(trim(p_query)) >= 2
    and (p.username ilike '%' || trim(p_query) || '%'
      or p.display_name ilike '%' || trim(p_query) || '%')
  order by (p.username = lower(trim(p_query))) desc, p.display_name
  limit 20;
$$;

grant execute on function public.search_students(text) to authenticated;

-- ---------- 5. Requests ----------

-- Sends a request, or accepts the other person's pending request if they
-- already asked. Returns: sent | accepted | already_friends | already_sent.
create or replace function public.send_friend_request(p_username text)
returns text
language plpgsql
security definer
set search_path = ''
as $$
declare
  target uuid;
  existing public.friendships%rowtype;
begin
  if not public.is_approved() then
    raise exception 'Your account is not approved yet';
  end if;

  select p.id into target
    from public.profiles p
   where p.username = lower(trim(p_username))
     and p.status = 'approved';

  if target is null then
    raise exception 'No student with that username';
  end if;
  if target = auth.uid() then
    raise exception 'You cannot add yourself';
  end if;
  if public.is_blocked_between(auth.uid(), target) then
    raise exception 'You cannot send a request to this student';
  end if;

  select * into existing
    from public.friendships f
   where (f.requester_id = auth.uid() and f.addressee_id = target)
      or (f.requester_id = target and f.addressee_id = auth.uid())
   limit 1;

  if found then
    if existing.status = 'accepted' then
      return 'already_friends';
    elsif existing.status = 'pending' then
      if existing.requester_id = auth.uid() then
        return 'already_sent';
      end if;
      update public.friendships
         set status = 'accepted', responded_at = now()
       where id = existing.id;
      perform public.notify_user(
        target, 'friend_accepted',
        jsonb_build_object('user_id', auth.uid()), '/social');
      return 'accepted';
    else
      -- Declined before: clear the old row and start a fresh request.
      delete from public.friendships where id = existing.id;
    end if;
  end if;

  insert into public.friendships (requester_id, addressee_id)
  values (auth.uid(), target);

  perform public.notify_user(
    target, 'friend_request',
    jsonb_build_object(
      'user_id', auth.uid(),
      'username', (select p.username from public.profiles p where p.id = auth.uid())),
    '/social');

  return 'sent';
end;
$$;

grant execute on function public.send_friend_request(text) to authenticated;

create or replace function public.respond_friend_request(p_id bigint, p_accept boolean)
returns text
language plpgsql
security definer
set search_path = ''
as $$
declare
  row public.friendships%rowtype;
begin
  select * into row from public.friendships where id = p_id;
  if not found then
    raise exception 'Request not found';
  end if;
  if row.addressee_id <> auth.uid() then
    raise exception 'This request is not yours to answer';
  end if;
  if row.status <> 'pending' then
    raise exception 'This request was already handled';
  end if;

  if p_accept then
    update public.friendships
       set status = 'accepted', responded_at = now()
     where id = p_id;
    perform public.notify_user(
      row.requester_id, 'friend_accepted',
      jsonb_build_object('user_id', auth.uid()), '/social');
    return 'accepted';
  end if;

  update public.friendships
     set status = 'declined', responded_at = now()
   where id = p_id;
  return 'declined';
end;
$$;

grant execute on function public.respond_friend_request(bigint, boolean) to authenticated;

create or replace function public.cancel_friend_request(p_id bigint)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  delete from public.friendships
   where id = p_id
     and requester_id = auth.uid()
     and status = 'pending';
  if not found then
    raise exception 'Request not found';
  end if;
end;
$$;

grant execute on function public.cancel_friend_request(bigint) to authenticated;

create or replace function public.unfriend(p_user uuid)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  delete from public.friendships
   where status = 'accepted'
     and ((requester_id = auth.uid() and addressee_id = p_user)
       or (addressee_id = auth.uid() and requester_id = p_user));
end;
$$;

grant execute on function public.unfriend(uuid) to authenticated;

-- ---------- 6. Lists ----------

create or replace function public.my_friends()
returns table (
  id uuid,
  username text,
  display_name text,
  class_level int,
  avatar_url text,
  friends_since timestamptz
)
language sql
security definer
stable
set search_path = public
as $$
  select
    p.id, p.username, p.display_name, p.class_level, p.avatar_url,
    coalesce(f.responded_at, f.created_at) as friends_since
  from friendships f
  join profiles p
    on p.id = case when f.requester_id = auth.uid() then f.addressee_id else f.requester_id end
  where f.status = 'accepted'
    and (f.requester_id = auth.uid() or f.addressee_id = auth.uid())
    and not is_blocked_between(auth.uid(), p.id)
  order by p.display_name;
$$;

grant execute on function public.my_friends() to authenticated;

create or replace function public.friend_requests()
returns table (
  id bigint,
  user_id uuid,
  username text,
  display_name text,
  class_level int,
  avatar_url text,
  direction text,
  created_at timestamptz
)
language sql
security definer
stable
set search_path = public
as $$
  select
    f.id, p.id, p.username, p.display_name, p.class_level, p.avatar_url,
    case when f.addressee_id = auth.uid() then 'incoming' else 'outgoing' end,
    f.created_at
  from friendships f
  join profiles p
    on p.id = case when f.requester_id = auth.uid() then f.addressee_id else f.requester_id end
  where f.status = 'pending'
    and (f.requester_id = auth.uid() or f.addressee_id = auth.uid())
    and not is_blocked_between(auth.uid(), p.id)
  order by f.created_at desc;
$$;

grant execute on function public.friend_requests() to authenticated;

-- ---------- 7. Blocking ----------

create or replace function public.block_user(p_user uuid)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  if p_user = auth.uid() then
    raise exception 'You cannot block yourself';
  end if;

  insert into public.blocks (blocker_id, blocked_id)
  values (auth.uid(), p_user)
  on conflict do nothing;

  -- A block ends any friendship or pending request in both directions.
  delete from public.friendships
   where (requester_id = auth.uid() and addressee_id = p_user)
      or (addressee_id = auth.uid() and requester_id = p_user);
end;
$$;

grant execute on function public.block_user(uuid) to authenticated;

create or replace function public.unblock_user(p_user uuid)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  delete from public.blocks
   where blocker_id = auth.uid() and blocked_id = p_user;
end;
$$;

grant execute on function public.unblock_user(uuid) to authenticated;

create or replace function public.blocked_users()
returns table (
  id uuid,
  username text,
  display_name text,
  avatar_url text,
  blocked_at timestamptz
)
language sql
security definer
stable
set search_path = public
as $$
  select p.id, p.username, p.display_name, p.avatar_url, b.created_at
  from blocks b
  join profiles p on p.id = b.blocked_id
  where b.blocker_id = auth.uid()
  order by b.created_at desc;
$$;

grant execute on function public.blocked_users() to authenticated;

-- ---------- 8. Reports ----------

-- Any student can report another. Every admin gets an inbox item.
create or replace function public.report_user(
  p_user uuid,
  p_reason text,
  p_details text default null
)
returns bigint
language plpgsql
security definer
set search_path = ''
as $$
declare
  new_id bigint;
  admin_id uuid;
begin
  if p_user = auth.uid() then
    raise exception 'You cannot report yourself';
  end if;
  if not public.is_approved() then
    raise exception 'Your account is not approved yet';
  end if;
  if p_reason not in ('harassment','spam','fake_account','inappropriate','other') then
    raise exception 'Unknown report reason';
  end if;

  insert into public.reports (reporter_id, target_user_id, reason, details)
  values (auth.uid(), p_user, p_reason, nullif(trim(p_details), ''))
  returning id into new_id;

  for admin_id in
    select r.user_id from public.user_roles r where r.role = 'admin'
  loop
    perform public.notify_user(
      admin_id, 'report_received',
      jsonb_build_object('report_id', new_id, 'target_user_id', p_user),
      '/admin');
  end loop;

  return new_id;
end;
$$;

grant execute on function public.report_user(uuid, text, text) to authenticated;

-- Admin triage list.
create or replace function public.admin_reports(p_limit int default 100)
returns table (
  id bigint,
  reporter_id uuid,
  reporter_username text,
  target_user_id uuid,
  target_username text,
  reason text,
  details text,
  status text,
  created_at timestamptz
)
language sql
security definer
stable
set search_path = public
as $$
  select
    r.id, r.reporter_id, rep.username, r.target_user_id, tgt.username,
    r.reason, r.details, r.status, r.created_at
  from reports r
  join profiles rep on rep.id = r.reporter_id
  join profiles tgt on tgt.id = r.target_user_id
  where is_admin()
  order by r.created_at desc
  limit least(coalesce(p_limit, 100), 200);
$$;

grant execute on function public.admin_reports(int) to authenticated;

create or replace function public.set_report_status(p_id bigint, p_status text)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  if not public.is_admin() then
    raise exception 'Admins only';
  end if;
  if p_status not in ('open','reviewed','actioned','dismissed') then
    raise exception 'Unknown report status';
  end if;

  update public.reports set status = p_status where id = p_id;
  perform public.log_admin_action('report_status', 'report', p_id::text,
                                  jsonb_build_object('status', p_status));
end;
$$;

grant execute on function public.set_report_status(bigint, text) to authenticated;
