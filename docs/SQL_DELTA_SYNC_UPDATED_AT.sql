-- Wisdom Tower Academy: Delta Sync Support (updated_at columns, triggers, and indexes)
-- Safe, idempotent SQL migration for Supabase PostgreSQL.
-- Run this in the Supabase SQL Editor to enable lightweight `updated_at > lastSyncedAt`
-- delta queries and fast version checks across resources and progress tables.
--
-- Note: The Android app gracefully falls back to a normal SELECT if `updated_at`
-- does not exist yet on a given table, so you can apply this migration at any time.

-- 1. Shared trigger function to keep `updated_at` current on every UPDATE
create or replace function public.wt_set_updated_at()
returns trigger
language plpgsql
as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

-- 2. free_resource_pages (guides, campus life, study techniques, custom pages)
alter table if exists public.free_resource_pages
  add column if not exists updated_at timestamptz not null default now();

drop trigger if exists trg_free_resource_pages_updated_at on public.free_resource_pages;
create trigger trg_free_resource_pages_updated_at
  before update on public.free_resource_pages
  for each row execute function public.wt_set_updated_at();

create index if not exists idx_free_resource_pages_updated_at
  on public.free_resource_pages (updated_at desc);

-- 3. free_resource_items (universities, departments, scholarships, stories, tips)
alter table if exists public.free_resource_items
  add column if not exists updated_at timestamptz not null default now();

drop trigger if exists trg_free_resource_items_updated_at on public.free_resource_items;
create trigger trg_free_resource_items_updated_at
  before update on public.free_resource_items
  for each row execute function public.wt_set_updated_at();

create index if not exists idx_free_resource_items_updated_at
  on public.free_resource_items (page_key, updated_at desc);

-- 4. learning_progress (per-student item reading/completion progress)
alter table if exists public.learning_progress
  add column if not exists updated_at timestamptz not null default now();

drop trigger if exists trg_learning_progress_updated_at on public.learning_progress;
create trigger trg_learning_progress_updated_at
  before update on public.learning_progress
  for each row execute function public.wt_set_updated_at();

create index if not exists idx_learning_progress_user_updated_at
  on public.learning_progress (user_id, updated_at desc);

-- 5. study_day_log (per-student daily study & focus totals)
alter table if exists public.study_day_log
  add column if not exists updated_at timestamptz not null default now();

drop trigger if exists trg_study_day_log_updated_at on public.study_day_log;
create trigger trg_study_day_log_updated_at
  before update on public.study_day_log
  for each row execute function public.wt_set_updated_at();

create index if not exists idx_study_day_log_user_updated_at
  on public.study_day_log (user_id, updated_at desc);

-- 6. Optional soft-delete / tombstones for delta-syncing removed items in free_resource_items
-- (Currently the app performs a full lightweight check on manual refresh or after 24h TTL.)
-- alter table if exists public.free_resource_items
--   add column if not exists is_published boolean not null default true;

-- 7. Optional lightweight version RPC (returns count + max updated_at in ~60 bytes)
create or replace function public.wt_resource_version()
returns jsonb
language sql
stable
security invoker
as $$
  select jsonb_build_object(
    'pages_count', (select count(*) from public.free_resource_pages),
    'pages_max_updated_at', (select max(updated_at) from public.free_resource_pages),
    'items_count', (select count(*) from public.free_resource_items),
    'items_max_updated_at', (select max(updated_at) from public.free_resource_items)
  );
$$;

grant execute on function public.wt_resource_version() to anon, authenticated;

-- 8. Appwrite Notes (no bucket change required for this plan)
-- Keep `paid-pdfs` as the single private bucket from the previous turn.
-- Enable HTTP caching headers / client-side caching for any public thumbnails or avatars
-- so Coil's 128 MB DiskCache (configured in WisdomTowerApplication.kt) prevents repeat downloads.
