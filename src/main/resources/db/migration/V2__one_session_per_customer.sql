-- Клиент не может занимать больше одной машины одновременно.
-- Симметрично uq_session_active_per_workstation: тот же набор статусов,
-- иначе два правила разойдутся в трактовке паузы.
create unique index uq_session_open_per_customer
    on game_session (customer_id)
    where status in ('ACTIVE', 'PAUSED');
