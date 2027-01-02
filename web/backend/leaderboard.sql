create table public.godline_runs (
 id uuid primary key default gen_random_uuid(),
 token_hash text not null,
 board text not null check (board in ('abc-52','rail-1-10','rail-11-20') or board ~ '^pipe-([1-9]|[1-6][0-9]|7[0-7])$'),
 started_at timestamptz not null default now(),
 finished_at timestamptz,
 elapsed_ms bigint check(elapsed_ms between 1000 and 86400000),
 player_name text check(char_length(player_name) between 1 and 24),
 submitted_at timestamptz
);
alter table public.godline_runs enable row level security;
revoke all on public.godline_runs from anon, authenticated;
grant select,insert,update on public.godline_runs to service_role;
create index godline_ranking_idx on public.godline_runs(board,elapsed_ms,submitted_at) where submitted_at is not null;
comment on table public.godline_runs is 'God Line casual leaderboard. Only Edge Function service role may access sessions. Public responses include submitted nicknames and elapsed time only.';
