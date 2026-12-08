create table if not exists public.conversation_reads (
  conversation_id uuid not null references public.conversations(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  last_read_at timestamptz not null default now(),
  primary key (conversation_id, user_id)
);

alter table public.conversation_reads enable row level security;
revoke all on table public.conversation_reads from anon, authenticated;
grant select, insert, update on table public.conversation_reads to authenticated;

drop policy if exists "Users can view their own conversation read markers" on public.conversation_reads;
create policy "Users can view their own conversation read markers"
on public.conversation_reads for select to authenticated
using (
  user_id = (select auth.uid())
  and exists (
    select 1 from public.conversations c
    where c.id = conversation_reads.conversation_id
      and (c.user_one_id = (select auth.uid()) or c.user_two_id = (select auth.uid()))
      and not private.is_blocked_between(c.user_one_id, c.user_two_id)
  )
);

drop policy if exists "Users can create their own conversation read markers" on public.conversation_reads;
create policy "Users can create their own conversation read markers"
on public.conversation_reads for insert to authenticated
with check (
  user_id = (select auth.uid())
  and exists (
    select 1 from public.conversations c
    where c.id = conversation_reads.conversation_id
      and (c.user_one_id = (select auth.uid()) or c.user_two_id = (select auth.uid()))
      and not private.is_blocked_between(c.user_one_id, c.user_two_id)
  )
);

drop policy if exists "Users can update their own conversation read markers" on public.conversation_reads;
create policy "Users can update their own conversation read markers"
on public.conversation_reads for update to authenticated
using (
  user_id = (select auth.uid())
  and exists (
    select 1 from public.conversations c
    where c.id = conversation_reads.conversation_id
      and (c.user_one_id = (select auth.uid()) or c.user_two_id = (select auth.uid()))
      and not private.is_blocked_between(c.user_one_id, c.user_two_id)
  )
)
with check (
  user_id = (select auth.uid())
  and exists (
    select 1 from public.conversations c
    where c.id = conversation_reads.conversation_id
      and (c.user_one_id = (select auth.uid()) or c.user_two_id = (select auth.uid()))
      and not private.is_blocked_between(c.user_one_id, c.user_two_id)
  )
);

create or replace function public.get_my_unread_counts()
returns table (conversation_id uuid, unread_count bigint)
language sql
stable
security invoker
set search_path = ''
as $$
  select m.conversation_id, count(*)::bigint
  from public.messages m
  join public.conversations c on c.id = m.conversation_id
  left join public.conversation_reads r
    on r.conversation_id = c.id and r.user_id = (select auth.uid())
  where (c.user_one_id = (select auth.uid()) or c.user_two_id = (select auth.uid()))
    and m.sender_id <> (select auth.uid())
    and m.created_at > coalesce(r.last_read_at, '-infinity'::timestamptz)
    and not private.is_blocked_between(c.user_one_id, c.user_two_id)
  group by m.conversation_id;
$$;

create or replace function public.mark_conversation_read(p_conversation_id uuid)
returns void
language sql
security invoker
set search_path = ''
as $$
  insert into public.conversation_reads (conversation_id, user_id, last_read_at)
  select c.id, (select auth.uid()), now()
  from public.conversations c
  where c.id = p_conversation_id
    and (c.user_one_id = (select auth.uid()) or c.user_two_id = (select auth.uid()))
    and not private.is_blocked_between(c.user_one_id, c.user_two_id)
  on conflict (conversation_id, user_id)
  do update set last_read_at = excluded.last_read_at;
$$;

revoke all on function public.get_my_unread_counts() from public, anon;
revoke all on function public.mark_conversation_read(uuid) from public, anon;
grant execute on function public.get_my_unread_counts() to authenticated;
grant execute on function public.mark_conversation_read(uuid) to authenticated;
