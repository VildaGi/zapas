-- Настройки уведомлений, push-подписки, очередь уведомлений, данные покупок и общий дом.

-- Настройки пользователя. active_household_id — какой дом сейчас открыт (если пользователь в нескольких).
create table public.user_settings (
    user_id uuid primary key references public.app_users(id) on delete cascade,
    notif_enabled boolean not null default true,
    daily_limit integer not null default 5 check (daily_limit between 1 and 50),
    quiet_start time not null default '22:00',
    quiet_end time not null default '08:00',
    timezone text not null default 'UTC',
    active_household_id uuid references public.households(id) on delete set null,
    updated_at timestamptz not null default now()
);

-- Подписки браузеров на Web Push
create table public.push_subscriptions (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.app_users(id) on delete cascade,
    endpoint text not null unique,
    p256dh text not null,
    auth text not null,
    user_agent text,
    created_at timestamptz not null default now()
);
create index push_subscriptions_user_idx on public.push_subscriptions(user_id);

-- VAPID-ключи сервера (одна строка). Если ключи не заданы переменными окружения,
-- сервер генерирует их при первом запуске и хранит здесь.
create table public.push_config (
    id integer primary key check (id = 1),
    public_key text not null,
    private_key text not null,
    created_at timestamptz not null default now()
);

-- Очередь уведомлений: напоминание сработало -> строка на каждого участника дома.
-- Фоновая задача отправляет их с учётом настроек (тихие часы, лимит в день).
create table public.notifications (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.app_users(id) on delete cascade,
    household_id uuid not null references public.households(id) on delete cascade,
    stock_item_id uuid references public.stock_items(id) on delete cascade,
    item_name text not null,
    status text not null default 'pending' check (status in ('pending', 'sent', 'dropped')),
    created_at timestamptz not null default now(),
    sent_at timestamptz
);
create index notifications_pending_idx on public.notifications(user_id) where status = 'pending';
create index notifications_sent_idx on public.notifications(user_id, sent_at) where status = 'sent';

-- Закрываем от PostgREST: тут ключи и токены
alter table public.user_settings enable row level security;
alter table public.push_subscriptions enable row level security;
alter table public.push_config enable row level security;
alter table public.notifications enable row level security;

-- Подсказка «уточнить срок»: какое значение пользователь уже отклонил
alter table public.stock_items add column if not exists suggestion_dismissed integer;

-- Цена и магазин. Магазин хранится текстом: таблица stores общая для всех домов.
alter table public.list_items add column if not exists price numeric(12,2)
    check (price is null or price >= 0);
alter table public.list_items add column if not exists store_name text
    check (store_name is null or length(store_name) <= 100);
alter table public.purchases add column if not exists store_name text;

-- Поиск по истории покупок
create index if not exists purchases_name_trgm_idx
    on public.purchases using gin (product_name gin_trgm_ops);
