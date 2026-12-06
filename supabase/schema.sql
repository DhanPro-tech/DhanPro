-- ============================================================================
-- DhanPro — Personal Productivity Workspace Schema (Supabase PostgreSQL + RLS)
-- 100% Personal Workspace: Every table enforces per-user Row Level Security
-- ============================================================================

create extension if not exists "pgcrypto";

-- 1. Roadmap Folders & Learning Roadmaps
create table if not exists public.roadmap_folders (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  name text not null check (char_length(name) between 1 and 80),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.roadmaps (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  folder_id uuid references public.roadmap_folders(id) on delete set null,
  title text not null check (char_length(title) between 1 and 120),
  description text not null default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.roadmap_nodes (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  roadmap_id uuid not null references public.roadmaps(id) on delete cascade,
  parent_id uuid references public.roadmap_nodes(id) on delete set null,
  title text not null check (char_length(title) between 1 and 140),
  status text not null default 'NOT_STARTED' check (status in ('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED')),
  notes text not null default '',
  summary text not null default '',
  reference_links jsonb not null default '[]'::jsonb,
  checklist jsonb not null default '[]'::jsonb,
  milestone_date text not null default '',
  order_index integer not null default 0,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.roadmap_edges (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  roadmap_id uuid not null references public.roadmaps(id) on delete cascade,
  source_node_id uuid not null references public.roadmap_nodes(id) on delete cascade,
  target_node_id uuid not null references public.roadmap_nodes(id) on delete cascade,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 2. Mind Map Folders & Mind Maps
create table if not exists public.mind_map_folders (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  name text not null check (char_length(name) between 1 and 80),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.mind_maps (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  folder_id uuid references public.mind_map_folders(id) on delete set null,
  title text not null check (char_length(title) between 1 and 120),
  nodes jsonb not null default '[]'::jsonb,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 3. Note Folders & Notebook Notes
create table if not exists public.note_folders (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  name text not null check (char_length(name) between 1 and 80),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.notes (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  folder_id uuid references public.note_folders(id) on delete set null,
  title text not null check (char_length(title) between 1 and 160),
  content text not null default '',
  category text not null default 'Umum',
  paper_color text not null default 'WHITE',
  pinned boolean not null default false,
  checklist jsonb not null default '[]'::jsonb,
  photo_uris jsonb not null default '[]'::jsonb,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 4. AI Assistant Chat Sessions & Messages
create table if not exists public.chat_sessions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null check (char_length(title) between 1 and 140),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.chat_messages (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  session_id uuid not null references public.chat_sessions(id) on delete cascade,
  role text not null check (role in ('USER', 'MODEL')),
  content text not null,
  order_index integer not null default 0,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 5. Schedule / To-Do, Calendar Events, Focus Sessions & Personal Wishes
create table if not exists public.todos (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null check (char_length(title) between 1 and 200),
  notes text not null default '',
  due_date text not null,
  time_slot text not null default '',
  category text not null default 'Umum',
  priority text not null default 'MEDIUM' check (priority in ('LOW', 'MEDIUM', 'HIGH')),
  reminder_time text not null default '',
  completed boolean not null default false,
  completed_date text not null default '',
  focus_minutes integer not null default 0,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.calendar_events (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null check (char_length(title) between 1 and 160),
  date text not null,
  time_slot text not null default '',
  category text not null default 'Agenda',
  notes text not null default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.personal_wishes (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null check (char_length(title) between 1 and 160),
  notes text not null default '',
  status text not null default 'IN_PROGRESS' check (status in ('IN_PROGRESS', 'ACHIEVED')),
  reflections jsonb not null default '[]'::jsonb,
  leaf_x double precision not null default 0.5,
  leaf_y double precision not null default 0.4,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.focus_sessions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  date text not null,
  duration_minutes integer not null check (duration_minutes between 1 and 720),
  topic text not null default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- Enable Row Level Security (RLS) on every table
alter table public.roadmap_folders enable row level security;
alter table public.roadmaps enable row level security;
alter table public.roadmap_nodes enable row level security;
alter table public.roadmap_edges enable row level security;
alter table public.mind_map_folders enable row level security;
alter table public.mind_maps enable row level security;
alter table public.note_folders enable row level security;
alter table public.notes enable row level security;
alter table public.chat_sessions enable row level security;
alter table public.chat_messages enable row level security;
alter table public.todos enable row level security;
alter table public.calendar_events enable row level security;
alter table public.personal_wishes enable row level security;
alter table public.focus_sessions enable row level security;

-- Per-user strict RLS policies
do $$
declare
  tbl text;
begin
  foreach tbl in array array[
    'roadmap_folders', 'roadmaps', 'roadmap_nodes', 'roadmap_edges',
    'mind_map_folders', 'mind_maps', 'note_folders', 'notes',
    'chat_sessions', 'chat_messages', 'todos', 'calendar_events',
    'personal_wishes', 'focus_sessions'
  ]
  loop
    execute format('drop policy if exists "owner_all_%I" on public.%I', tbl, tbl);
    execute format(
      'create policy "owner_all_%I" on public.%I for all using (auth.uid() = user_id) with check (auth.uid() = user_id)',
      tbl, tbl
    );
  end loop;
end $$;

-- Storage bucket for Notes photo attachments
insert into storage.buckets (id, name, public)
values ('note-images', 'note-images', false)
on conflict (id) do nothing;

create policy "note_images_owner_access" on storage.objects
for all
using (bucket_id = 'note-images' and auth.uid()::text = (storage.foldername(name))[1])
with check (bucket_id = 'note-images' and auth.uid()::text = (storage.foldername(name))[1]);
