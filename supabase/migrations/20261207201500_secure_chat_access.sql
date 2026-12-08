-- Keep one direct conversation per ordered pair of users.
-- Existing duplicate pairs were checked before applying this index.
create unique index if not exists conversations_user_pair_unique
on public.conversations (user_one_id, user_two_id);

-- The Android client only needs to read and create conversations/messages.
-- RLS remains responsible for restricting rows to the two participants.
revoke all privileges on table public.conversations, public.messages from anon, authenticated;
grant select, insert on table public.conversations to authenticated;
grant select, insert on table public.messages to authenticated;

 
-- Blocking either participant hides the direct conversation and its history.
drop policy if exists "Participants can view conversations" on public.conversations;
create policy "Participants can view conversations"
on public.conversations
for select
to authenticated
using (
  (user_one_id = (select auth.uid()) or user_two_id = (select auth.uid()))
  and not private.is_blocked_between(user_one_id, user_two_id)
);

drop policy if exists "Participants can view messages" on public.messages;
create policy "Participants can view messages"
on public.messages
for select
to authenticated
using (
  exists (
    select 1
    from public.conversations c
    where c.id = messages.conversation_id
      and (c.user_one_id = (select auth.uid()) or c.user_two_id = (select auth.uid()))
      and not private.is_blocked_between(c.user_one_id, c.user_two_id)
  )
);

-- Allow a participant to view the other participant's profile even when
-- that profile is not discoverable. Existing block checks still apply.
drop policy if exists "Users can view profiles of chat participants" on public.profiles;
create policy "Users can view profiles of chat participants"
on public.profiles
for select
to authenticated
using (
  exists (
    select 1
    from public.conversations c
    where (
      (c.user_one_id = profiles.id and c.user_two_id = (select auth.uid()))
      or
      (c.user_two_id = profiles.id and c.user_one_id = (select auth.uid()))
    )
    and not private.is_blocked_between(c.user_one_id, c.user_two_id)
  )
);
