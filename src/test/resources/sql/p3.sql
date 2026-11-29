-- LAB 04, P3: transakcje o stalych datach (UTC), tylko dla testu granic okresu (cofane po tescie).
-- Do stycznia 2020 naleza cztery srodkowe wiersze; pierwszy jest tuz przed okresem, ostatni dokladnie na jego koncu.
insert into wallet_transaction (wallet_id, type, amount, balance_after, game_code, spin_round_id, created_at) values
    ((select min(id) from wallet), 'WELCOME_BONUS', 7777, 7777, null, null,
     timestamp with time zone '2019-12-31 23:59:59+00:00'),
    ((select min(id) from wallet), 'BET', -300, 7477, 'cebulowy-777', null,
     timestamp with time zone '2020-01-01 00:00:00+00:00'),
    ((select min(id) from wallet), 'WIN', 500, 7977, 'cebulowy-777', null,
     timestamp with time zone '2020-01-10 12:00:00+00:00'),
    ((select min(id) from wallet), 'BET', -200, 7777, 'cebulowy-777', null,
     timestamp with time zone '2020-01-20 12:00:00+00:00'),
    ((select min(id) from wallet), 'RESCUE_BONUS', 10000, 17777, null, null,
     timestamp with time zone '2020-01-31 23:59:59+00:00'),
    ((select min(id) from wallet), 'WIN', 99999, 117776, 'cebulowy-777', null,
     timestamp with time zone '2020-02-01 00:00:00+00:00');
