# Shikkha (শিক্ষা) — Android app

An Android app for NCTB students in Bangladesh: admin-approved accounts, curriculum browsing,
MCQ practice, mistake review, timed exams scored on the server, creative questions, a server-side
XP ledger, and an in-app admin console.

Built with Kotlin, Jetpack Compose (Material 3), MVVM + Hilt, and Supabase
(Postgres + Auth + RLS). Package id stays `com.nctb.learn` for continuity; the product name is
**Shikkha**.

**Status:** the backend is live at `https://dwflxatamlpbrhgznpdt.supabase.co`.
`supabase/schema.sql`, `admin.sql`, `stats.sql`, `leaderboard.sql` and `foundation.sql` are applied.
The app compiles (`:app:assembleDebug`), but this redesign and the new shell have not been run on a
device, so layout, Bangla wrapping and the light theme are unverified visually.

## What exists today

| Area | State |
|---|---|
| Accounts, admin approval, roles | done |
| Curriculum, MCQ practice, mistakes, CQ, exams | done |
| Admin console (approve, roles, MCQ/CQ authoring) | done |
| Design system + 5-tab shell (Home / Practice / Battle / Social / Me) | done |
| English + Bangla string resources | done for the shell, Home, Social, Battle, Notifications, Settings; Practice, Exams, CQ, Mistakes, Admin and Auth still use inline English |
| Server-side XP ledger (`xp_ledger` + triggers) | done — Home and Me both read `my_xp_info()`; no client-side XP math remains |
| `audit_log` + admin logging RPC | done (writes happen in admin RPCs from here on) |
| In-app notifications (`notifications`, `device_tokens`, `notification_prefs`) | data + inbox screen done; **FCM delivery is not wired** (needs a Firebase project) |
| Friends: search, requests, accept/decline, unfriend, blocking | done (schema + RPCs live, Friends tab wired) |
| Chat, live matches, video lessons, Premium entitlements | not built yet — see “Not built yet” |

## Architecture

```
app/src/main/java/com/nctb/learn/
  MainActivity.kt          Hilt entry point, language/theme provider, session gate, nav host
  ShikkhaApp.kt            @HiltAndroidApp
  core/di/AppModule.kt     provides SupabaseClient + Repo
  core/network/            Supabase client (publishable key only)
  core/data/               models + Repo (every backend call)
  core/i18n/               language/theme persistence, Bangla numerals
  feature/session/         SessionViewModel (auth + approval gate), PrefsViewModel (language, theme)
  feature/social/          Social tab: Ranks | Friends | Chats (Ranks live, others empty states)
  feature/battle/          Battle tab shell (no fake data)
  feature/notifications/   inbox + ViewModel
  feature/settings/        Settings & privacy + ViewModel
  feature/auth             signup, login, pending/rejected
  feature/home             dashboard
  feature/curriculum       subject list, subject detail, chapter detail
  feature/mcq              practice + result
  feature/exam             exam list + runner + result
  feature/mistakes         mistake library
  feature/cq               CQ list + detail
  feature/profile          Me tab
  feature/admin            console, users, question bank, CQ bank, editors
  ui/theme                 design tokens (dark + light), type, shapes
  ui/components/Shikkha.kt shared kit (card, hero, tile, pill, seg, nav, toggle, menu row, …)
  ui/components/Common.kt  older components still used by inner screens
supabase/schema.sql        tables, policies, functions, seed data
supabase/admin.sql         admin RPCs
supabase/stats.sql         read-only history RPCs
supabase/leaderboard.sql   legacy leaderboard (superseded by foundation.sql)
supabase/foundation.sql    config, audit_log, xp_ledger, notifications, device tokens, prefs
supabase/friends.sql       friendships, blocks, reports, search RPCs
supabase/chat.sql          1:1 chat table, chat_thread/chat_send, chat-media bucket
```

Rules the code follows:

- The client never decides permissions, scores, XP, approval or access. Every one of those is a
  `security definer` function in Postgres with `set search_path = ''`.
- No `service_role` key anywhere in the app; only the publishable key, from `local.properties`.
- UI state lives in ViewModels (`SessionViewModel`, `SocialViewModel`, `NotificationsViewModel`,
  `SettingsViewModel`, `PrefsViewModel`). Legacy inner screens still use `remember` state and are
  being migrated screen by screen.

## Design language

Ported from the reference `Shikkha-edu-v0.0.3.html`:

- dark: bg `#0B1310`, card `#131E19`, ink `#EDF3EA`, muted `#8FA196`, line `#22322B`, green
  `#0E3B2E`, lime `#C6F24E`; nav `#1B2A23`, soft fills `#22322B`. Primary buttons are lime with
  dark-green text.
- light: bg `#F4F3EE`, card `#FFFFFF`, ink `#10190F`, muted `#6B7468`, line `#E4E3DB`; primary
  buttons are green with light text. Follows the system by default, with a Dark mode switch in
  Settings, exactly like the demo.
- Geist for Latin, Hind Siliguri for Bangla; cards 22dp, hero 28dp, buttons 50dp/16dp, pills fully
  rounded, rows split by a 1dp line.
- Bangla screens show Bangla numerals (০১২৩) via `core/i18n/Language.kt`.

## Database

All files below are already applied to the live project. To repeat on another project:

```bash
SUPABASE_PAT=sbp_... bun run supabase/apply.js supabase/schema.sql
SUPABASE_PAT=sbp_... bun run supabase/apply.js supabase/admin.sql
SUPABASE_PAT=sbp_... bun run supabase/apply.js supabase/stats.sql
SUPABASE_PAT=sbp_... bun run supabase/apply.js supabase/foundation.sql
SUPABASE_PAT=sbp_... bun run supabase/apply.js supabase/friends.sql
```

or paste each file into **SQL Editor → New query → Run**. Every file is re-runnable.

### `foundation.sql`

| Table | Purpose |
|---|---|
| `app_config` | server-owned tunables (XP amounts, match/chat limits, `monetization_enabled`) |
| `audit_log` | permanent record of privileged actions; admins read, nobody writes directly |
| `xp_ledger` | one row per XP event, `unique(user_id, source_key)` makes every grant idempotent |
| `notifications` | in-app inbox rows, written only by `notify_user()` |
| `device_tokens` | one row per device (token, lock-screen preview flag) |
| `notification_prefs` | per-account switches (`show_online`, `show_message_text`, `quiet_hours`, push categories) |

Key functions: `award_xp`, `my_xp`, `my_xp_info`, `my_notifications`, `unread_notifications`,
`mark_notifications_read`, `notify_user` (revoked from clients), `my_prefs`,
`set_notification_pref` (whitelisted keys), `register_device_token`, `log_admin_action`,
`admin_audit_log`.

XP is awarded only by triggers: **2** per correct practice answer (`practice:<attempt id>`) and
**10** per exam point on submission (`exam:<attempt id>`). Both keys are unique per user, so a
retried request can never pay twice. Historical attempts were backfilled, and `leaderboard()` now
reads `xp_ledger`, so every point on the board has an audit trail.

Config values live in `app_config` and can be changed without shipping a build:

| Key | Default | Meaning |
|---|---|---|
| `xp.correct_answer` | 2 | XP per correct practice answer |
| `xp.exam_point` | 10 | XP per exam point |
| `xp.match_win` / `draw` / `loss` | 120 / 70 / 20 | live match rewards (phase D) |
| `match.question_count`, `match.question_seconds` | 15, 10 | match format |
| `match.disconnect_grace_s`, `match.rated_per_day` | 30, 3 | forfeit grace, anti-collusion |
| `chat.messages_per_minute`, `chat.group_max_members`, `chat.report_days` | 30, 180, 10 | chat limits |
| `video.max_downloads` | 3 | offline downloads (phase F) |
| `monetization_enabled` | false | hides any payment UI |

## Point the app at your project

`local.properties` holds the URL and publishable key (git-ignored):

```properties
SUPABASE_URL=https://dwflxatamlpbrhgznpdt.supabase.co
SUPABASE_KEY=sb_publishable_...
```

Email confirmation is off on this project; admin approval is what gates access.

## Build

The build needs a **JDK 21 with `javac`** — KSP/Hilt compile Kotlin and Java, so a bare JRE is not
enough. Android Studio ships one at `…/Android Studio/jbr`; without Studio, install Temurin 21.

```bash
export JAVA_HOME=/path/to/jdk-21
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Admin console

Admin is a server-side role, not a screen: the console opens only when `admin_my_role()` returns
`admin`, and every admin RPC re-checks `is_admin()` inside Postgres. Bootstrap the first admin once:

```sql
select make_admin('your@email.com');
```

`make_admin` is revoked from `anon`/`authenticated`. `kabbo2514@gmail.com` is already an admin.

From the console an admin can see pending/approved counts, approve/reject/suspend accounts, promote
or demote users, search students, and author/edit/delete MCQs and CQs.

## Security (why the app can't cheat)

- Account status and role live in `profiles` / `user_roles`; students cannot write either.
- `record_practice_answer()` reads the answer key and decides correctness server side.
- `start_exam()` returns questions without `correct_index`; `submit_exam()` scores in Postgres.
- `my_practice_log()` / `my_exam_log()` only return rows for `auth.uid()`.
- XP, notifications and audit rows have no client insert path; only definer functions write them.
- Admin RPCs are `security definer` and start with `if not is_admin() then raise exception`.

Known open issue: `mcq_questions.correct_index` is still selectable by students through PostgREST.
Practice must be moved onto a question RPC that omits the key before this ships.

### `friends.sql`

| Table | Purpose |
|---|---|
| `friendships` | one row per pair; `status` is `pending` / `accepted` / `declined` |
| `blocks` | who blocked whom; a block also deletes the friendship in both directions |
| `reports` | student reports with a reason, read by admins only |

Key functions: `search_students` (public fields only — never email), `send_friend_request`
(accepts automatically if they already asked you), `respond_friend_request`,
`cancel_friend_request`, `unfriend`, `my_friends`, `friend_requests`, `block_user`,
`unblock_user`, `blocked_users`, `report_user` (notifies every admin), `admin_reports`,
`set_report_status`.

Clients have **select** policies only on all three tables; every write goes through a
security-definer function that checks `auth.uid()`.

### `chat.sql`

| Table | Purpose |
|---|---|
| `chat_messages` | one row per message; `body`, or `media_url` + `media_kind` (`video`/`image`) |

Key functions: `are_friends` (internal), `chat_thread(p_user)` (both directions, 500 newest),
`chat_send(p_to, p_body, p_media_url, p_media_kind)` — refuses non-friends, blocked pairs and
unapproved accounts. Attachments are uploaded by the app to the public `chat-media` bucket under
`<uid>/<uuid>.<ext>`; the bucket policy only lets a user write inside their own folder.

Run `chat.sql` **after** `schema.sql`, `admin.sql` and `friends.sql`.

## Not built yet

Group chat with moderation · live 1v1 matches · video lessons (Cloudflare R2 + Worker) ·
Premium entitlements · offline sync · FCM push delivery · the in-app report dialog (the
`report_user` RPC exists and is tested; no screen calls it yet) · registration fields for full
name, city, school, WhatsApp number and verification photo.

## Troubleshooting

- **No admin console** — run `select make_admin('your@email.com')`, then sign out/in.
- **“Could not load” everywhere** — check `SUPABASE_URL` / `SUPABASE_KEY`, then rebuild.
- **Stuck on “Waiting for approval”** — correct behaviour; an admin must approve you.
- **Build fails with `Toolchain … does not provide JAVA_COMPILER`** — `JAVA_HOME` points at a JRE.
  Point it at a full JDK 21.
- **Dashboard shows zero stats** — apply `supabase/stats.sql`; the app falls back to empty lists.
