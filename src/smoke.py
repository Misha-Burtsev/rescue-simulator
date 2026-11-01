def simulate_smoke(graph, fire_room_id, smoke_step_s, horizon_s):
    steps = horizon_s // smoke_step_s + 1


    state = {}
    for room_id in graph:
        state[room_id] = 0
    state[fire_room_id] = 1

    smoke_map = [dict(state)]
    blocked_at = {fire_room_id: 0}

    for step in range(1, steps):
        # За один шаг дым переходит только в соседние помещения.
        new_state = dict(state)
        for room_id in graph:
            if state[room_id] == 1:
                for neighbour, travel_time_s in graph[room_id]:
                    if new_state[neighbour] == 0:
                        new_state[neighbour] = 1
                        blocked_at[neighbour] = step * smoke_step_s
        state = new_state
        smoke_map.append(dict(state))

    return smoke_map, blocked_at


def smoke_report(smoke_map, blocked_at, rooms):
    lines = []
    for room in rooms:
        room_id = room['room_id']
        if room_id in blocked_at:
            lines.append('  %-24s блокируется на %4d c' % (room['name'], blocked_at[room_id]))
        else:
            lines.append('  %-24s не блокируется' % room['name'])
    lines.append('  шагов моделирования: %d, задымлено к концу: %d из %d'
                 % (len(smoke_map),
                    sum(smoke_map[-1].values()),
                    len(smoke_map[-1])))
    return lines
