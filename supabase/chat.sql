-- ============================================================
-- Shikkha — Phase C: one-to-one chat with photo / video attachments
-- Paste this whole file into Supabase → SQL Editor → Run.
-- Safe to run more than once.
--
-- Needs schema.sql, admin.sql and friends.sql to be applied first
-- (it reuses is_approved(), is_admin(), is_blocked_between() and the
-- friendships table).
--
-- Rules this file enforces:
--   * Only friends can message each other, and only approved accounts.
--   * A block stops the conversation in both directions.
--   * Rows are written only by chat_send(); the client never inserts
--     straight into the table.
--   * Attachments live in the public "chat-media" bucket, under a folder
--     named after the sender's user id, so nobody can upload into
--     somebody else's folder.
-- ============================================================

-- ---------- 1. Table ----------

create table if not exists public.chat_messages (
  id bigint generated always as identity primary key,
  sender_id uuid not null references public.profiles(id) on delete cascade,
  recipient_id uuid not null references public.profiles(id) on delete cascade,
  body text check (body is null or char_length(body) <= 2000),
  media_url text,
  media_kind text check (media_kind is null or media_kind in ('video', 'image')),
  created_at timestamptz not null default now(),
  constraint chat_messages_not_self check (sender_id <> recipient_id),
  constraint chat_messages_not_empty
    check (nullif(trim(coalesce(body, '')), '') is not null or media_url is not null)
);

create index if not exists chat_messages_pair_idx
  on public.chat_messages (sender_id, recipient_id, created_at);
create index if not exists chat_messages_recipient_idx
  on public.chat_messages (recipient_id, created_at desc);

-- ---------- 2. Row Level Security ----------
-- Read-only for the two people involved (and admins). All writes go
-- through chat_send() below.

alter table public.chat_messages enable row level security;

drop policy if exists chat_messages_own_read on public.chat_messages;
create policy chat_messages_own_read on public.chat_messages
  for select to authenticated
  using (sender_id = auth.uid() or recipient_id = auth.uid() or public.is_admin());

-- ---------- 3. Helpers ----------

create or replace function public.are_friends(a uuid, b uuid)
returns boolean
language sql
security definer
stable
set search_path = public
as $$
  select exists (
    select 1 from friendships f
     where f.status = 'accepted'
       and ((f.requester_id = a and f.addressee_id = b)
         or (f.requester_id = b and f.addressee_id = a))
  );
$$;

revoke all on function public.are_friends(uuid, uuid) from public, authenticated, anon;

-- ---------- 4. Reading a thread ----------

create or replace function public.chat_thread(p_user uuid)
returns table (
  id bigint,
  sender_id uuid,
  body text,
  media_url text,
  media_kind text,
  created_at timestamptz
)
language sql
security definer
stable
set search_path = public
as $$
  select m.id, m.sender_id, m.body, m.media_url, m.media_kind, m.created_at
    from chat_messages m
   where (m.sender_id = auth.uid() and m.recipient_id = p_user)
      or (m.sender_id = p_user and m.recipient_id = auth.uid())
   order by m.created_at
   limit 500;
$$;

grant execute on function public.chat_thread(uuid) to authenticated;

-- ---------- 5. Sending ----------

create or replace function public.chat_send(
  p_to uuid,
  p_body text default null,
  p_media_url text default null,
  p_media_kind text default null
)
returns bigint
language plpgsql
security definer
set search_path = ''
as $$
declare
  new_id bigint;
  text_body text := nullif(trim(coalesce(p_body, '')), '');
begin
  if not public.is_approved() then
    raise exception 'Your account is not approved yet';
  end if;

  if p_to is null or p_to = auth.uid() then
    raise exception 'Pick a classmate to message';
  end if;

  if text_body is null and p_media_url is null then
    raise exception 'Write a message or attach a video';
  end if;

  if p_media_kind is not null and p_media_kind not in ('video', 'image') then
    raise exception 'Unsupported attachment type';
  end if;

  if not public.are_friends(auth.uid(), p_to) then
    raise exception 'You can only message friends';
  end if;

  if public.is_blocked_between(auth.uid(), p_to) then
    raise exception 'This conversation is blocked';
  end if;

  insert into public.chat_messages (sender_id, recipient_id, body, media_url, media_kind)
  values (auth.uid(), p_to, text_body, p_media_url, p_media_kind)
  returning id into new_id;

  return new_id;
end;
$$;

grant execute on function public.chat_send(uuid, text, text, text) to authenticated;

-- ---------- 6. Storage bucket for attachments ----------

insert into storage.buckets (id, name, public)
values ('chat-media', 'chat-media', true)
on conflict (id) do update set public = true;

drop policy if exists chat_media_read on storage.objects;
create policy chat_media_read on storage.objects
  for select to authenticated
  using (bucket_id = 'chat-media');

drop policy if exists chat_media_insert on storage.objects;
create policy chat_media_insert on storage.objects
  for insert to authenticated
  with check (
    bucket_id = 'chat-media'
    and (storage.foldername(name))[1] = auth.uid()::text
  );
