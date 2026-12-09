-- Исходные данные сценария 1 для контрольного расчёта.
SELECT s.scenario_id, e.room_id AS entrance_room_id, s.victim_room_id,
       s.fire_room_id, s.smoke_step_s, s.air_reserve_s
FROM scenarios AS s
JOIN rooms AS v ON v.room_id = s.victim_room_id
JOIN rooms AS e ON e.object_id = v.object_id AND e.is_entrance
WHERE s.scenario_id = 1;

-- Записи журнала обучаемого 1 после контрольных прогонов.
SELECT r.run_id, r.run_date, r.scenario_id, r.spent_time_s,
       GREATEST(0, s.air_reserve_s - r.spent_time_s) AS air_left_s, r.mark
FROM runs AS r
JOIN scenarios AS s ON s.scenario_id = r.scenario_id
WHERE r.trainee_id = 1
ORDER BY r.run_date, r.run_id;

-- Нарушения выбранного обучаемого с привязкой к прогону и шагу.
SELECT v.run_id, v.step_number, v.description
FROM runs AS r
JOIN run_violations AS v ON v.run_id = r.run_id
WHERE r.trainee_id = 1
ORDER BY v.run_id, v.step_number, v.violation_id;
