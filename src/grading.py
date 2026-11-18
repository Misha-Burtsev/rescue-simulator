import storage

RUN_FIELDS = ('run_id', 'trainee_id', 'scenario_id', 'run_date',
              'spent_time_s', 'mark')


def track_run_step(graph, blocked_at, air_reserve_s, current_room_id, next_room_id, elapsed_s):
    errors = []

    travel_time_s = None
    for neighbour, passage_time_s in graph[current_room_id]:
        if neighbour == next_room_id:
            travel_time_s = passage_time_s
            break

    if travel_time_s is None:
        errors.append('переход между помещениями, не соединёнными проходом')
        return elapsed_s, errors

    elapsed_s = elapsed_s + travel_time_s

    if next_room_id in blocked_at and elapsed_s >= blocked_at[next_room_id]:
        errors.append('вход в помещение, заблокированное задымлением')
    if elapsed_s > air_reserve_s:
        errors.append('превышен запас воздуха')

    return elapsed_s, errors


def track_run(graph, blocked_at, air_reserve_s, route):
    elapsed_s = 0
    errors = []
    for i in range(len(route) - 1):
        elapsed_s, step_errors = track_run_step(
            graph, blocked_at, air_reserve_s, route[i], route[i + 1], elapsed_s)
        for text in step_errors:
            errors.append('шаг %d: %s' % (i + 1, text))
    return elapsed_s, errors


def grade_run(spent_time_s, reference_time_s, air_reserve_s, errors):
    for text in errors:
        if 'задымлением' in text or 'воздуха' in text or 'проходом' in text:
            return 2
    if spent_time_s > air_reserve_s:
        return 2
    ratio = spent_time_s / reference_time_s
    if ratio <= 1.2:
        return 5
    if ratio <= 1.5:
        return 4
    if ratio <= 2.0:
        return 3
    return 2


def save_run_result(trainee_id, scenario_id, run_date, spent_time_s, mark, errors):
    runs = storage.read_table('runs.csv')
    row = {
        'run_id': storage.next_id(runs, 'run_id'),
        'trainee_id': trainee_id,
        'scenario_id': scenario_id,
        'run_date': run_date,
        'spent_time_s': spent_time_s,
        'mark': mark,
    }
    storage.append_row('runs.csv', RUN_FIELDS, row)
    violations = storage.read_table('run_violations.csv')
    violation_id = storage.next_id(violations, 'violation_id')
    for text in errors:
        step_text, description = text.split(': ', 1)
        violation = {
            'violation_id': violation_id,
            'run_id': row['run_id'],
            'step_number': int(step_text.split()[1]),
            'description': description,
        }
        storage.append_row('run_violations.csv',
                           ('violation_id', 'run_id', 'step_number', 'description'), violation)
        violation_id += 1
    return row['run_id']
