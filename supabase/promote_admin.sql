-- ============================================================
-- NCTB Learn — promote the sole account to admin
-- Paste into Supabase → SQL Editor → Run (once).
-- Safe to run again: make_admin() upserts the role row.
-- ============================================================

do $$
declare
  v_count int;
  v_email text;
begin
  select count(*) into v_count from profiles;

  if v_count = 0 then
    raise exception 'No profiles yet — sign up in the app first, then run this again.';
  end if;

  if v_count > 1 then
    raise exception 'Found % profiles, refusing to guess. Run: select make_admin(''their@email.com'');', v_count;
  end if;

  select email into v_email from profiles;
  perform make_admin(v_email);
  raise notice 'Promoted % to admin', v_email;
end $$;

-- The admin console also needs status = 'approved' (SessionViewModel checks both).
-- If the proof query below says 'pending', run this once as well:
--   update profiles set status = 'approved', approved_at = now()
--   where lower(email) = lower('kabbo2514@gmail.com');

-- Proof: role must read 'admin'.
select p.email, p.status, coalesce(ur.role, 'student') as role
from profiles p
left join user_roles ur on ur.user_id = p.id
order by p.created_at;
