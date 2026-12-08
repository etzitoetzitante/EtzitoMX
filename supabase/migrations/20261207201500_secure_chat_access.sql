-- Keep one direct conversation per ordered pair of users.
-- Existing duplicate pairs were checked before applying this index.
create unique index if not exists conversations_user_pair_unique
on public.conversations (user_one_id, user_two_id);

-- The Android client only needs to read and create conversations/messages.
-- RLS remains responsible for restricting rows to the two participants.
revoke all privileges on table public.conversations, public.messages from anon;
grant select, insert on table public.conversations to authenticated;
grant select, insert on table public.messages to authenticated;
