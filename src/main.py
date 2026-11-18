import datetime

import grading
import routing
import smoke
import storage


def load_data():
    rooms = storage.read_table('rooms.csv')
    passages = storage.read_table('passages.csv')
    return {
        'objects': storage.read_table('objects.csv'),
        'rooms': rooms,
        'passages': passages,
        'scenarios': storage.read_table('scenarios.csv'),
        'groups': storage.read_table('groups.csv'),
        'trainees': storage.read_table('trainees.csv'),
        'graph': storage.build_adjacency(rooms, passages),
    }


def ask_line(prompt):
    try:
        return input(prompt).strip()
    except EOFError:
        print('\nВвод закончился, работа завершена.')
        raise SystemExit(0)


def ask_int(prompt, allowed):
    while True:
        answer = ask_line(prompt)
        if not answer.isdigit() or int(answer) not in allowed:
            print('  Нужно ввести одно из значений: %s'
                  % ', '.join(str(value) for value in sorted(allowed)))
            continue
        return int(answer)


def choose_scenario(data):
    print('\nСценарии:')
    for scenario in data['scenarios']:
        print('  %d. %s' % (scenario['scenario_id'], scenario['name']))
    ids = set(scenario['scenario_id'] for scenario in data['scenarios'])
    scenario_id = ask_int('Номер сценария: ', ids)
    return storage.find_row(data['scenarios'], 'scenario_id', scenario_id)


def scenario_context(data, scenario):
    smoke_map, blocked_at = smoke.simulate_smoke(
        data['graph'], scenario['fire_room_id'],
        scenario['smoke_step_s'], scenario['air_reserve_s'])
    target_room = storage.find_row(data['rooms'], 'room_id', scenario['victim_room_id'])
    start_room_id = storage.entrance_room_id(data['rooms'], target_room['object_id'])
    route, time_s = routing.plan_reference_route(
        data['graph'], start_room_id, scenario['victim_room_id'],
        blocked_at, scenario['air_reserve_s'])
    return smoke_map, blocked_at, route, time_s


def show_rooms(data):
    print('\nПомещения объекта:')
    for room in data['rooms']:
        mark = ' (вход)' if room['is_entrance'] == 1 else ''
        print('  %2d. %-24s этаж %d%s' % (room['room_id'], room['name'], room['floor'], mark))
    print('Проходов между помещениями: %d' % len(data['passages']))


def show_smoke(data):
    scenario = choose_scenario(data)
    smoke_map, blocked_at, route, time_s = scenario_context(data, scenario)
    print('\nОчаг: помещение %d, шаг моделирования %d c, горизонт %d c'
          % (scenario['fire_room_id'], scenario['smoke_step_s'], scenario['air_reserve_s']))
    for line in smoke.smoke_report(smoke_map, blocked_at, data['rooms']):
        print(line)


def show_route(data):
    scenario = choose_scenario(data)
    smoke_map, blocked_at, route, time_s = scenario_context(data, scenario)
    if route is None:
        print('\nДопустимого маршрута нет: помещение пострадавшего недостижимо '
              'при текущем запасе воздуха и скорости задымления.')
        return
    print('\nУчебная задача: %s' % scenario['name'])
    print('Эталонный маршрут: %s' % ' -> '.join(routing.route_names(route, data['rooms'])))
    print('Эталонное время: %d c, запас воздуха: %d c' % (time_s, scenario['air_reserve_s']))


def parse_run_route(text, graph, start_room_id, target_room_id):
    parts = text.split()
    if len(parts) < 2:
        return None, 'Маршрут должен содержать хотя бы два помещения.'
    route = []
    for part in parts:
        if not part.isdigit() or int(part) not in graph:
            return None, 'Маршрут содержит неверный номер помещения: %s.' % part
        route.append(int(part))
    if route[0] != start_room_id:
        return None, 'Маршрут должен начинаться во входном помещении.'
    if route[-1] != target_room_id:
        return None, 'Маршрут должен заканчиваться в помещении пострадавшего.'
    return route, None


def register_run(data):
    scenario = choose_scenario(data)
    smoke_map, blocked_at, reference_route, reference_time_s = scenario_context(data, scenario)
    if reference_route is None:
        print('\nПо этому сценарию нет допустимого эталонного маршрута, зачесть прогон нельзя.')
        return

    print('\nОбучаемые:')
    for trainee in data['trainees']:
        print('  %d. %s' % (trainee['trainee_id'], trainee['name']))
    trainee_id = ask_int('Номер обучаемого: ',
                         set(item['trainee_id'] for item in data['trainees']))

    print('Введите маршрут звена – номера помещений через пробел,')
    print('начиная с входного (эталон: %s).'
          % ' '.join(str(room_id) for room_id in reference_route))
    route, error = parse_run_route(
        ask_line('Маршрут: '), data['graph'], reference_route[0],
        scenario['victim_room_id'])
    if error:
        print('  ' + error + ' Прогон не сохранён.')
        return

    spent_time_s, errors = grading.track_run(
        data['graph'], blocked_at, scenario['air_reserve_s'], route)
    mark = grading.grade_run(spent_time_s, reference_time_s,
                             scenario['air_reserve_s'], errors)
    air_left_s = scenario['air_reserve_s'] - spent_time_s
    if air_left_s < 0:
        air_left_s = 0

    print('\nЗатраченное время: %d c (эталон %d c)' % (spent_time_s, reference_time_s))
    print('Остаток воздуха: %d c' % air_left_s)
    if errors:
        print('Ошибки:')
        for text in errors:
            print('  - %s' % text)
    else:
        print('Ошибок нет.')
    print('Оценка: %d' % mark)

    run_date = datetime.date.today().isoformat()
    run_id = grading.save_run_result(trainee_id, scenario['scenario_id'],
                                     run_date, spent_time_s, mark, errors)
    print('Результат внесён в учебную документацию, номер прогона %d.' % run_id)


def show_runs(data):
    runs = storage.read_table('runs.csv')
    if not runs:
        print('\nЖурнал пуст.')
        return
    print('\n%-4s %-20s %-36s %-12s %-8s %s' % ('№', 'Обучаемый', 'Сценарий', 'Дата', 'Время', 'Оценка'))
    violations = storage.read_table('run_violations.csv')
    for run in runs:
        trainee = storage.find_row(data['trainees'], 'trainee_id', run['trainee_id'])
        scenario = storage.find_row(data['scenarios'], 'scenario_id', run['scenario_id'])
        print('%-4d %-20s %-36s %-12s %-8d %d'
              % (run['run_id'],
                 trainee['name'] if trainee else '-',
                 scenario['name'] if scenario else '-',
                 run['run_date'], run['spent_time_s'], run['mark']))
        for violation in violations:
            if violation['run_id'] == run['run_id']:
                print('  шаг %d: %s' % (violation['step_number'], violation['description']))


def main():
    data = load_data()
    actions = {
        1: show_rooms,
        2: show_smoke,
        3: show_route,
        4: register_run,
        5: show_runs,
    }
    while True:
        print('\n=== Тренажёр подготовки спасателей ===')
        print('  1 – помещения объекта')
        print('  2 – расчёт задымления по сценарию')
        print('  3 – объявить учебную задачу (эталонный маршрут)')
        print('  4 – зачесть прогон обучаемого')
        print('  5 – журнал прогонов')
        print('  0 – выход')
        choice = ask_int('Выбор: ', {0, 1, 2, 3, 4, 5})
        if choice == 0:
            print('Завершение работы.')
            return
        actions[choice](data)


if __name__ == '__main__':
    main()
