-- ============================================================
-- Shikkha — chat attachments: voice notes and documents
-- Paste this whole file into Supabase → SQL Editor → Run.
-- Safe to run more than once.
--
-- Adds two media kinds to chat_messages:
--   audio — a recorded voice message (m4a in chat-media)
--   file  — a PDF or document the student picked
--
-- The rules stay the same: only friends can send, blocks stop the
-- conversation, unapproved accounts are refused, and rows are written
-- only by chat_send().
--
-- The message body keeps its two jobs:
--   * audio → the clip length in seconds, for the bubble timer
--   * file  → "file name|size in bytes", for the document card
-- ============================================================

alter table public.chat_messages
  drop constraint if exists chat_messages_media_kind_check;

alter table public.chat_messages
  add constraint chat_messages_media_kind_check
  check (media_kind is null or media_kind in ('video', 'image', 'audio', 'file'));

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
    raise exception 'Write a message or attach a file';
  end if;

  if p_media_kind is not null
     and p_media_kind not in ('video', 'image', 'audio', 'file') then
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

-- Proof: the constraint and the function are in place.
select
  pg_get_constraintdef(c.oid) as media_kind_check,
  position('''audio''' in pg_get_functiondef(p.oid)) > 0 as function_accepts_audio
from pg_constraint c
join pg_class t on t.oid = c.conrelid
join pg_namespace n on n.oid = t.relnamespace
join pg_proc p on p.proname = 'chat_send'
where n.nspname = 'public'
  and t.relname = 'chat_messages'
  and c.conname = 'chat_messages_media_kind_check'
  and p.pronamespace = 'public'::regnamespace;
