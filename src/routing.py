import heapq


def plan_reference_route(graph, start_room_id, target_room_id, blocked_at, air_reserve_s):
    if start_room_id in blocked_at and blocked_at[start_room_id] <= 0:
        return None, None

    best_time = {start_room_id: 0}
    previous = {}
    visited = set()
    queue = [(0, start_room_id)]

    while queue:
        arrival_s, room_id = heapq.heappop(queue)
        if room_id in visited:
            continue
        visited.add(room_id)
        if room_id == target_room_id:
            break
        for neighbour, travel_time_s in graph[room_id]:
            next_s = arrival_s + travel_time_s
            if next_s > air_reserve_s:
                continue
            if neighbour in blocked_at and next_s >= blocked_at[neighbour]:
                continue
            if neighbour not in best_time or next_s < best_time[neighbour]:
                best_time[neighbour] = next_s
                previous[neighbour] = room_id
                heapq.heappush(queue, (next_s, neighbour))

    if target_room_id not in best_time:
        return None, None


    # Восстанавливаем путь от цели к входу.
    route = []
    room_id = target_room_id
    while room_id != start_room_id:
        route.append(room_id)
        room_id = previous[room_id]
    route.append(start_room_id)
    route.reverse()
    return route, best_time[target_room_id]


def route_names(route, rooms):
    names = []
    for room_id in route:
        room = None
        for item in rooms:
            if item['room_id'] == room_id:
                room = item
                break
        names.append(room['name'] if room else str(room_id))
    return names
