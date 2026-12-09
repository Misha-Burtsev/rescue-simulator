BEGIN;

CREATE TABLE objects (
    object_id integer PRIMARY KEY,
    name text NOT NULL,
    address text NOT NULL,
    floors integer NOT NULL CHECK (floors > 0)
);

CREATE TABLE rooms (
    room_id integer PRIMARY KEY,
    object_id integer NOT NULL REFERENCES objects ON DELETE RESTRICT,
    name text NOT NULL,
    floor integer NOT NULL,
    is_entrance boolean NOT NULL
);

CREATE UNIQUE INDEX rooms_one_entrance ON rooms (object_id) WHERE is_entrance;

CREATE TABLE passages (
    passage_id integer PRIMARY KEY,
    room_id_1 integer NOT NULL REFERENCES rooms ON DELETE RESTRICT,
    room_id_2 integer NOT NULL REFERENCES rooms ON DELETE RESTRICT,
    travel_time_s integer NOT NULL CHECK (travel_time_s > 0),
    CHECK (room_id_1 <> room_id_2)
);

CREATE TABLE scenarios (
    scenario_id integer PRIMARY KEY,
    name text NOT NULL,
    victim_room_id integer NOT NULL REFERENCES rooms ON DELETE RESTRICT,
    fire_room_id integer NOT NULL REFERENCES rooms ON DELETE RESTRICT,
    smoke_step_s integer NOT NULL CHECK (smoke_step_s > 0),
    air_reserve_s integer NOT NULL CHECK (air_reserve_s > 0)
);

CREATE TABLE groups (
    group_id integer PRIMARY KEY,
    code text NOT NULL UNIQUE,
    course integer NOT NULL CHECK (course > 0)
);

CREATE TABLE trainees (
    trainee_id integer PRIMARY KEY,
    group_id integer NOT NULL REFERENCES groups ON DELETE RESTRICT,
    name text NOT NULL,
    admission_date date NOT NULL
);

CREATE TABLE runs (
    run_id integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    trainee_id integer NOT NULL REFERENCES trainees ON DELETE RESTRICT,
    scenario_id integer NOT NULL REFERENCES scenarios ON DELETE RESTRICT,
    run_date date NOT NULL,
    spent_time_s integer NOT NULL CHECK (spent_time_s >= 0),
    mark integer NOT NULL CHECK (mark BETWEEN 2 AND 5)
);

CREATE TABLE run_violations (
    violation_id integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    run_id integer NOT NULL REFERENCES runs ON DELETE CASCADE,
    step_number integer NOT NULL CHECK (step_number > 0),
    description text NOT NULL
);

CREATE INDEX runs_trainee_date_idx ON runs (trainee_id, run_date);
CREATE INDEX run_violations_run_idx ON run_violations (run_id);

COMMIT;
