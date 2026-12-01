begin;

create table public.bookings (
    id bigint generated always as identity primary key,
    user_id uuid not null references auth.users (id) on delete cascade,
    car_id uuid not null,
    request_id uuid not null,
    brand text not null,
    model text not null,
    image_path text not null,
    address text not null,
    daily_price numeric not null check (daily_price > 0),
    daily_insurance numeric not null check (daily_insurance >= 0),
    deposit numeric not null check (deposit >= 0),
    start_at_ms bigint not null,
    end_at_ms bigint not null check (end_at_ms > start_at_ms),
    driver_name text not null check (btrim(driver_name) <> ''),
    license_number text not null check (license_number ~ '^[0-9]{10}$'),
    cancelled_at_ms bigint,
    unique (user_id, request_id)
);

create index bookings_user_list_idx on public.bookings (user_id, start_at_ms desc, id desc);

alter table public.bookings enable row level security;
revoke all on public.bookings from public, anon, authenticated;
grant select on public.bookings to authenticated;

create policy "Users can read their bookings" on public.bookings
    for select to authenticated using ((select auth.uid()) = user_id);

create function public.create_booking(
    p_car_id uuid,
    p_start_at_ms bigint,
    p_end_at_ms bigint,
    p_driver_name text,
    p_license_number text,
    p_request_id uuid
) returns jsonb
language plpgsql security definer set search_path = ''
as $$
declare
    account_id uuid := auth.uid();
    booking_id bigint;
begin
    if account_id is null then
        raise insufficient_privilege;
    end if;

    -- Retrying a completed request also works after the rental has started.
    select id into booking_id from public.bookings
    where user_id = account_id and request_id = p_request_id;

    if booking_id is not null then
        return jsonb_build_object('id', booking_id);
    end if;

    if p_start_at_ms is null or p_end_at_ms is null
       or p_start_at_ms < floor(extract(epoch from clock_timestamp()) * 1000)
       or p_end_at_ms <= p_start_at_ms then
        raise exception 'Invalid rental period' using errcode = '22023';
    end if;

    insert into public.bookings (
        user_id, car_id, request_id, brand, model, image_path, address, daily_price,
        daily_insurance, deposit, start_at_ms, end_at_ms, driver_name, license_number
    )
    select account_id, c.id, p_request_id, c.brand, c.model, c.image_path, c.address,
           c.price_per_day, c.insurance_per_day, c.deposit, p_start_at_ms, p_end_at_ms,
           btrim(p_driver_name), p_license_number
    from public.cars as c
    where c.id = p_car_id and c.is_available
    on conflict (user_id, request_id) do nothing
    returning id into booking_id;

    if booking_id is null then
        select id into booking_id from public.bookings
        where user_id = account_id and request_id = p_request_id;
    end if;

    if booking_id is null then
        raise exception 'Car unavailable' using errcode = '22023';
    end if;

    return jsonb_build_object('id', booking_id);
end;
$$;

create function public.cancel_booking(p_id bigint) returns jsonb
language plpgsql security definer set search_path = ''
as $$
declare
    account_id uuid := auth.uid();
    now_ms bigint := floor(extract(epoch from clock_timestamp()) * 1000);
begin
    if account_id is null then
        raise insufficient_privilege;
    end if;

    update public.bookings set cancelled_at_ms = now_ms
    where id = p_id and user_id = account_id and end_at_ms > now_ms
      and cancelled_at_ms is null;

    if not found and not exists (
        select 1 from public.bookings
        where id = p_id and user_id = account_id and cancelled_at_ms is not null
    ) then
        raise exception 'Booking cannot be cancelled' using errcode = '22023';
    end if;

    return jsonb_build_object('id', p_id);
end;
$$;

revoke all on function public.create_booking(uuid, bigint, bigint, text, text, uuid)
    from public, anon, authenticated;
revoke all on function public.cancel_booking(bigint) from public, anon, authenticated;
grant execute on function public.create_booking(uuid, bigint, bigint, text, text, uuid) to authenticated;
grant execute on function public.cancel_booking(bigint) to authenticated;

notify pgrst, 'reload schema';
commit;
