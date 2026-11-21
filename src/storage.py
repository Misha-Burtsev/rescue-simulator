import csv
import io
import os

DATA_DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'data')


INT_FIELDS = frozenset({
    'object_id', 'floors', 'room_id', 'floor', 'is_entrance',
    'passage_id', 'room_id_1', 'room_id_2', 'travel_time_s',
    'scenario_id', 'victim_room_id', 'fire_room_id', 'smoke_step_s',
    'air_reserve_s', 'group_id', 'course', 'trainee_id',
    'run_id', 'spent_time_s', 'mark', 'violation_id', 'step_number',
})


def read_table(file_name):
    path = os.path.join(DATA_DIR, file_name)
    rows = []
    with open(path, encoding='utf-8', newline='') as f:
        for row in csv.DictReader(f):
            for key in row:
                if key in INT_FIELDS and row[key] != '':
                    row[key] = int(row[key])
            rows.append(row)
    return rows


def append_row(file_name, fields, row):
    path = os.path.join(DATA_DIR, file_name)
    record = io.StringIO()
    csv.DictWriter(record, fieldnames=fields).writerow(row)
    with open(path, 'a+b') as f:
        separator = ''
        if f.seek(0, os.SEEK_END) > 0:
            f.seek(-1, os.SEEK_END)
            if f.read(1) not in (b'\n', b'\r'):
                separator = '\r\n'
        f.write((separator + record.getvalue()).encode('utf-8'))


def next_id(rows, key):
    if not rows:
        return 1
    return max(row[key] for row in rows) + 1


def find_row(rows, key, value):
    for row in rows:
        if row[key] == value:
            return row
    return None


def build_adjacency(rooms, passages):
    graph = {}
    for room in rooms:
        graph[room['room_id']] = []
    for passage in passages:
        a = passage['room_id_1']
        b = passage['room_id_2']
        graph[a].append((b, passage['travel_time_s']))
        graph[b].append((a, passage['travel_time_s']))
    return graph


def entrance_room_id(rooms, object_id):
    for room in rooms:
        if room['object_id'] == object_id and room['is_entrance'] == 1:
            return room['room_id']
    return None
