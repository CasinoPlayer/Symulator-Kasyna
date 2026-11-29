-- LAB 04, P2: dodatkowe rundy MEGA, tylko dla testu (cofane po tescie razem z transakcja).
-- Konrad: druga wygrana MEGA (sprawdza distinct), Dominik: pierwsza, Dawid: runda przerwana (FAILED).
insert into spin_round (user_id, slot_machine_id, bet, total_win, multiplier, tier, status, seed,
                        result_json, idempotency_key, created_at, settled_at) values
    ((select id from user_account where email = 's428425@student.wroclaw.merito.pl'),
     (select id from slot_machine where code = 'cebulowy-777'), 100, 4000, 40.00, 'MEGA', 'SETTLED', 900001,
     null, null, current_timestamp, current_timestamp),
    ((select id from user_account where email = 's433776@student.wroclaw.merito.pl'),
     (select id from slot_machine where code = 'cebulowy-777'), 100, 3500, 35.00, 'MEGA', 'SETTLED', 900002,
     null, null, current_timestamp, current_timestamp),
    ((select id from user_account where email = 's156704@student.wroclaw.merito.pl'),
     (select id from slot_machine where code = 'cebulowy-777'), 100, 5000, 50.00, 'MEGA', 'FAILED', 900003,
     null, null, current_timestamp, current_timestamp);
