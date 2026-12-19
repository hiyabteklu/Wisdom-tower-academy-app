-- B2 (live as migration lr_normalize_pdf_path_20261219): old app builds can never write an insecure "appwrite:" PDF path.
create or replace function private.lr_normalize_pdf_path()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  if new.storage_path like 'appwrite:%' then
    -- keep the 86 old unpublished backup rows (files are gone) exactly as they are
    if new.published = false
       and exists (select 1 from public.bak_free_books_20261219 b where b.id = new.id) then
      return new;
    end if;
    new.storage_path := 'appwrite-paid:' || substr(new.storage_path, length('appwrite:') + 1);
  end if;
  return new;
end;
$$;

drop trigger if exists lr_normalize_pdf_path on public.learning_resources;
create trigger lr_normalize_pdf_path
before insert or update of storage_path on public.learning_resources
for each row execute function private.lr_normalize_pdf_path();

-- B3 TEST (run as one block; it always ends with an exception on purpose so nothing is kept).
-- Expected: book_locked=locked/package_required | lifesaver_locked=locked/package_required | book_unlocked=ok | lifesaver_unlocked=ok
-- Admin check (same block style, admin email taken from private.admin_emails): locked book -> ok.
do $$
declare bid uuid; lid uuid; s1 jsonb; s2 jsonb; s3 jsonb; s4 jsonb; uid uuid := gen_random_uuid();
begin
  insert into public.learning_resources(package_id, scope_path, hub, title, content_type, storage_path, published)
  values ('grade-9', 'grade-9/test', 'books', 'ZZ lock test book', 'pdf', 'appwrite-paid:TESTBOOK1', true) returning id into bid;
  insert into public.learning_resources(package_id, scope_path, hub, title, content_type, storage_path, published)
  values ('grade-9', 'grade-9/test', 'life-savers', 'ZZ lock test ls', 'pdf', 'appwrite-paid:TESTLS1', true) returning id into lid;
  perform set_config('request.jwt.claims', json_build_object('sub', uid, 'email', 'zz-student-test@example.invalid', 'role', 'authenticated')::text, true);
  s1 := public.open_book_v2(bid, 2147483647);
  s2 := public.open_book_v2(lid, 2147483647);
  insert into public.content_locks(lock_key, mode) values ('item:' || bid::text, 'open'), ('item:' || lid::text, 'open');
  s3 := public.open_book_v2(bid, 2147483647);
  s4 := public.open_book_v2(lid, 2147483647);
  raise exception 'RESULT book_locked=% | lifesaver_locked=% | book_unlocked=% | lifesaver_unlocked=%', s1->>'status'||'/'||coalesce(s1->>'gate',''), s2->>'status'||'/'||coalesce(s2->>'gate',''), s3->>'status', s4->>'status';
end $$;
