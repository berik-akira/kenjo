-- Денежные суммы везде хранятся в минорных единицах (тиын), bigint.
-- Никаких numeric/double для денег — только целые.

create extension if not exists btree_gist;

create table club
(
    id         bigserial primary key,
    name       varchar(255) not null,
    address    varchar(500),
    created_at timestamptz  not null default now()
);

create table workstation
(
    id         bigserial primary key,
    club_id    bigint      not null references club (id),
    number     int         not null,
    zone       varchar(32) not null,
    status     varchar(32) not null default 'OFFLINE',
    -- Секрет, которым агент на клиентском ПК представляется серверу.
    agent_token varchar(64) not null,
    created_at timestamptz not null default now(),
    constraint uq_workstation_number unique (club_id, number),
    constraint uq_workstation_agent_token unique (agent_token),
    constraint chk_workstation_zone check (zone in ('STANDARD', 'VIP', 'PS5', 'BOOTCAMP')),
    constraint chk_workstation_status check (status in ('OFFLINE', 'FREE', 'BUSY', 'LOCKED', 'MAINTENANCE'))
);

create table customer
(
    id            bigserial primary key,
    club_id       bigint       not null references club (id),
    login         varchar(64)  not null,
    phone         varchar(32),
    password_hash varchar(255) not null,
    balance_minor bigint       not null default 0,
    loyalty_level varchar(32)  not null default 'BASE',
    version       bigint       not null default 0,
    created_at    timestamptz  not null default now(),
    -- Логин уникален глобально, а не в пределах клуба: иначе по одному лишь логину
    -- нельзя аутентифицировать — пришлось бы ещё спрашивать клуб.
    constraint uq_customer_login unique (login),
    constraint chk_customer_loyalty check (loyalty_level in ('BASE', 'SILVER', 'GOLD')),
    -- Уйти в минус нельзя: биллинг обязан остановить сессию раньше.
    constraint chk_customer_balance check (balance_minor >= 0)
);

create table tariff
(
    id                   bigserial primary key,
    club_id              bigint       not null references club (id),
    name                 varchar(128) not null,
    type                 varchar(32)  not null,
    zone                 varchar(32)  not null,
    price_minor_per_hour bigint,
    package_minutes      int,
    package_price_minor  bigint,
    active_from          time,
    active_to            time,
    active               boolean      not null default true,
    created_at           timestamptz  not null default now(),
    constraint chk_tariff_type check (type in ('HOURLY', 'PACKAGE')),
    constraint chk_tariff_zone check (zone in ('STANDARD', 'VIP', 'PS5', 'BOOTCAMP')),
    -- У почасового обязательна цена часа, у пакетного — длительность и цена пакета.
    constraint chk_tariff_shape check (
        (type = 'HOURLY' and price_minor_per_hour is not null)
            or (type = 'PACKAGE' and package_minutes is not null and package_price_minor is not null)
        )
);

create table game_session
(
    id             bigserial primary key,
    workstation_id bigint      not null references workstation (id),
    customer_id    bigint      not null references customer (id),
    tariff_id      bigint      not null references tariff (id),
    status         varchar(32) not null default 'ACTIVE',
    started_at     timestamptz not null default now(),
    -- До какого момента время уже оплачено. Планировщик двигает эту границу вперёд,
    -- поэтому списание идемпотентно и переживает перезапуск приложения.
    charged_until  timestamptz not null,
    ended_at       timestamptz,
    -- Сколько минут суммарно затарифицировано. Отдельно от (now - started_at),
    -- потому что пауза не должна попадать в оплату.
    billed_minutes bigint      not null default 0,
    charged_minor  bigint      not null default 0,
    version        bigint      not null default 0,
    constraint chk_session_status check (status in ('ACTIVE', 'PAUSED', 'FINISHED')),
    constraint chk_session_ended check ((status = 'FINISHED') = (ended_at is not null))
);

-- На одном ПК не может быть двух незакрытых сессий.
create unique index uq_session_active_per_workstation
    on game_session (workstation_id)
    where status in ('ACTIVE', 'PAUSED');

create index ix_session_customer on game_session (customer_id);
create index ix_session_due on game_session (charged_until) where status = 'ACTIVE';

create table booking
(
    id             bigserial primary key,
    workstation_id bigint      not null references workstation (id),
    customer_id    bigint      not null references customer (id),
    starts_at      timestamptz not null,
    ends_at        timestamptz not null,
    status         varchar(32) not null default 'ACTIVE',
    created_at     timestamptz not null default now(),
    constraint chk_booking_status check (status in ('ACTIVE', 'CANCELLED', 'FULFILLED', 'EXPIRED')),
    constraint chk_booking_range check (ends_at > starts_at)
);

-- Двойное бронирование одного ПК на пересекающийся интервал невозможно на уровне БД.
alter table booking
    add constraint excl_booking_overlap
        exclude using gist (
        workstation_id with =,
        tstzrange(starts_at, ends_at) with &&
        ) where (status = 'ACTIVE');

create index ix_booking_window on booking (starts_at, ends_at) where status = 'ACTIVE';

-- Append-only журнал движения денег. Строки отсюда не обновляются и не удаляются.
create table account_tx
(
    id           bigserial primary key,
    customer_id  bigint      not null references customer (id),
    type         varchar(32) not null,
    -- Знаковая величина: пополнение > 0, списание < 0.
    amount_minor bigint      not null,
    session_id   bigint references game_session (id),
    comment      varchar(500),
    created_at   timestamptz not null default now(),
    constraint chk_tx_type check (type in ('DEPOSIT', 'SESSION_CHARGE', 'REFUND', 'BONUS', 'CORRECTION')),
    constraint chk_tx_amount check (amount_minor <> 0)
);

create index ix_tx_customer on account_tx (customer_id, created_at desc);
create index ix_tx_session on account_tx (session_id) where session_id is not null;
