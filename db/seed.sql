BEGIN;

INSERT INTO objects (object_id, name, address, floors) VALUES
    (1, 'Учебно-тренировочный комплекс "Огневой полигон"', 'г. Москва, ул. Полигонная, д. 4', 2);

INSERT INTO rooms (room_id, object_id, name, floor, is_entrance) VALUES
    (1, 1, 'Входной тамбур', 1, true),
    (2, 1, 'Коридор 1 этажа', 1, false),
    (3, 1, 'Насосная', 1, false),
    (4, 1, 'Складское помещение', 1, false),
    (5, 1, 'Лестничная клетка', 1, false),
    (6, 1, 'Коридор 2 этажа', 2, false),
    (7, 1, 'Учебный класс', 2, false),
    (8, 1, 'Щитовая', 2, false),
    (9, 1, 'Венткамера', 2, false),
    (10, 1, 'Техническая галерея', 2, false);

INSERT INTO passages (passage_id, room_id_1, room_id_2, travel_time_s) VALUES
    (1, 1, 2, 15),
    (2, 2, 3, 20),
    (3, 2, 4, 25),
    (4, 2, 5, 18),
    (5, 3, 4, 30),
    (6, 5, 6, 22),
    (7, 6, 7, 16),
    (8, 6, 8, 24),
    (9, 7, 9, 35),
    (10, 8, 9, 19),
    (11, 6, 10, 28),
    (12, 9, 10, 21),
    (13, 4, 5, 40);

INSERT INTO scenarios (scenario_id, name, victim_room_id, fire_room_id, smoke_step_s, air_reserve_s) VALUES
    (1, 'Поиск пострадавшего в венткамере', 9, 3, 45, 300),
    (2, 'Поиск пострадавшего в учебном классе', 7, 4, 60, 240);

INSERT INTO groups (group_id, code, course) VALUES
    (1, 'ПС-21', 3),
    (2, 'ПС-22', 2);

INSERT INTO trainees (trainee_id, group_id, name, admission_date) VALUES
    (1, 1, 'Авдеев А. А.', '2026-09-01'),
    (2, 1, 'Белов Б. Б.', '2026-09-01'),
    (3, 2, 'Волков В. В.', '2026-09-15');

COMMIT;
