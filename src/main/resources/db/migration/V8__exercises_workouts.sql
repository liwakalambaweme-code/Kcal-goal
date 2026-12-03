-- Slice 6: exercise catalogue, workouts (manual and live) and the sets inside them.
-- exercises has NO foreign key to users on purpose (same rule as foods): catalogue rows belong to nobody,
-- custom exercises carry a plain owner_user_id that code cleans up when an account is deleted.
-- workout_sets keep a copy of the exercise name, so history survives if a custom exercise is deleted.

CREATE TABLE exercises (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name             VARCHAR(80)   NOT NULL,
    muscle_group     VARCHAR(15)   NOT NULL,
    focus            VARCHAR(40),
    secondary_groups VARCHAR(120),
    equipment        VARCHAR(60),
    description      VARCHAR(400),
    instructions     VARCHAR(1500),
    owner_user_id    UUID,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT ck_exercises_group CHECK (muscle_group IN
        ('CHEST', 'BACK', 'SHOULDERS', 'ARMS', 'ABDOMINALS', 'QUADRICEPS', 'HAMSTRINGS', 'CALVES', 'GLUTES'))
);
CREATE INDEX idx_exercises_group ON exercises (muscle_group);
CREATE INDEX idx_exercises_name ON exercises (lower(name));
CREATE INDEX idx_exercises_owner ON exercises (owner_user_id);

CREATE TABLE workouts (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id          UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title            VARCHAR(80),
    status           VARCHAR(10)  NOT NULL,
    workout_date     DATE         NOT NULL,
    started_at       TIMESTAMPTZ  NOT NULL,
    paused_at        TIMESTAMPTZ,
    paused_seconds   INTEGER      NOT NULL DEFAULT 0,
    ended_at         TIMESTAMPTZ,
    duration_seconds INTEGER,
    notes            VARCHAR(500),
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_workouts_status CHECK (status IN ('ACTIVE', 'PAUSED', 'COMPLETED'))
);
CREATE INDEX idx_workouts_user_date ON workouts (user_id, workout_date DESC, started_at DESC);
-- at most one unfinished workout per person
CREATE UNIQUE INDEX uq_workouts_one_open ON workouts (user_id) WHERE status IN ('ACTIVE', 'PAUSED');

CREATE TABLE workout_sets (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    workout_id    UUID          NOT NULL REFERENCES workouts (id) ON DELETE CASCADE,
    user_id       UUID          NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    exercise_id   UUID          NOT NULL,
    exercise_name VARCHAR(80)   NOT NULL,
    muscle_group  VARCHAR(15)   NOT NULL,
    seq           INTEGER       NOT NULL,
    set_number    INTEGER       NOT NULL,
    weight_kg     NUMERIC(6,2)  NOT NULL CHECK (weight_kg >= 0),
    reps          INTEGER       NOT NULL CHECK (reps > 0),
    performed_on  DATE          NOT NULL,
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX idx_sets_workout ON workout_sets (workout_id, seq);
CREATE INDEX idx_sets_user_exercise ON workout_sets (user_id, exercise_id, performed_on DESC);
CREATE INDEX idx_sets_user_date ON workout_sets (user_id, performed_on DESC);

INSERT INTO exercises (name, muscle_group, focus, secondary_groups, equipment, description, instructions) VALUES
    ('Barbell Bench Press', 'CHEST', 'Chest', 'SHOULDERS,ARMS', 'Barbell', 'A flat pressing movement for the chest.', 'Lie on a flat bench with your eyes under the bar.
Lower the bar to your mid-chest with control.
Press the bar up until your arms are straight.'),
    ('Incline Dumbbell Press', 'CHEST', 'Upper chest', 'SHOULDERS,ARMS', 'Dumbbells', 'A pressing movement on an inclined bench.', 'Set the bench to a slight incline and hold a dumbbell in each hand.
Lower the dumbbells to the sides of your chest.
Press them up and slightly together.'),
    ('Push-up', 'CHEST', 'Chest', 'SHOULDERS,ARMS', 'Bodyweight', 'A bodyweight press you can do anywhere.', 'Place your hands slightly wider than your shoulders and keep your body in a straight line.
Lower your chest to just above the floor.
Push back up to straight arms.'),
    ('Dumbbell Fly', 'CHEST', 'Chest', 'SHOULDERS', 'Dumbbells', 'An isolation movement that opens and closes the arms.', 'Lie on a bench with the dumbbells above your chest and elbows slightly bent.
Open your arms in a wide arc until you feel a stretch.
Bring the dumbbells back together above your chest.'),
    ('Cable Crossover', 'CHEST', 'Chest', 'SHOULDERS', 'Cable machine', 'A standing cable movement bringing the hands together.', 'Stand between two high pulleys with a handle in each hand.
Step forward and lean slightly.
Bring your hands together in front of your waist, then return slowly.'),
    ('Chest Dip', 'CHEST', 'Lower chest', 'ARMS,SHOULDERS', 'Dip bars', 'A bodyweight dip with the torso leaning forward.', 'Support yourself on the bars and lean forward a little.
Lower until your upper arms are about parallel to the floor.
Press back up to straight arms.'),
    ('Pull-up', 'BACK', 'Lats', 'ARMS', 'Pull-up bar', 'A hanging pull with an overhand grip.', 'Hang from the bar with hands just outside shoulder width.
Pull your chest toward the bar.
Lower yourself with control to a full hang.'),
    ('Lat Pulldown', 'BACK', 'Lats', 'ARMS', 'Cable machine', 'A machine version of the pull-up.', 'Sit with your thighs under the pads and grip the bar wide.
Pull the bar down to your upper chest.
Let it rise slowly until your arms are straight.'),
    ('Barbell Row', 'BACK', 'Mid back', 'ARMS,HAMSTRINGS', 'Barbell', 'A bent-over rowing movement.', 'Hinge forward at the hips with a flat back and hold the bar.
Pull the bar to your lower ribs.
Lower it with control.'),
    ('Seated Cable Row', 'BACK', 'Mid back', 'ARMS', 'Cable machine', 'A seated horizontal pull.', 'Sit upright with your feet on the platform and hold the handle.
Pull the handle to your stomach, squeezing your shoulder blades together.
Return slowly until your arms are straight.'),
    ('One-arm Dumbbell Row', 'BACK', 'Lats', 'ARMS', 'Dumbbell', 'A single-arm row supported on a bench.', 'Place one hand and knee on a bench and hold a dumbbell in the other hand.
Pull the dumbbell to your hip.
Lower it with control and repeat before switching sides.'),
    ('Deadlift', 'BACK', 'Lower back', 'GLUTES,HAMSTRINGS', 'Barbell', 'A full-body lift from the floor.', 'Stand with the bar over your mid-foot and grip it just outside your legs.
Keep your back flat and push the floor away to stand up.
Lower the bar along your legs with control.'),
    ('Overhead Press', 'SHOULDERS', 'Front shoulders', 'ARMS', 'Barbell', 'A standing press above the head.', 'Hold the bar at shoulder height with your core tight.
Press the bar overhead until your arms are straight.
Lower it back to your shoulders.'),
    ('Dumbbell Lateral Raise', 'SHOULDERS', 'Side shoulders', NULL, 'Dumbbells', 'A raise to the side that targets the outer shoulder.', 'Stand holding light dumbbells at your sides.
Raise your arms out to the side to shoulder height.
Lower slowly.'),
    ('Face Pull', 'SHOULDERS', 'Rear shoulders', 'BACK', 'Cable machine', 'A cable pull toward the face.', 'Set a rope at upper-chest height and step back.
Pull the rope toward your face, elbows high.
Return slowly.'),
    ('Arnold Press', 'SHOULDERS', 'Shoulders', 'ARMS', 'Dumbbells', 'A rotating dumbbell press.', 'Start with the dumbbells in front of your chest, palms facing you.
Rotate your palms outward as you press overhead.
Reverse the movement as you lower.'),
    ('Rear Delt Fly', 'SHOULDERS', 'Rear shoulders', 'BACK', 'Dumbbells', 'A bent-over raise for the back of the shoulders.', 'Hinge forward holding light dumbbells.
Raise your arms out to the sides with slightly bent elbows.
Lower slowly.'),
    ('Barbell Curl', 'ARMS', 'Biceps', NULL, 'Barbell', 'A standing curl for the front of the arm.', 'Stand holding the bar with an underhand grip.
Curl the bar toward your shoulders without swinging.
Lower it with control.'),
    ('Dumbbell Hammer Curl', 'ARMS', 'Biceps', NULL, 'Dumbbells', 'A curl with the palms facing each other.', 'Stand holding dumbbells with palms facing in.
Curl the dumbbells up keeping your elbows by your sides.
Lower slowly.'),
    ('Preacher Curl', 'ARMS', 'Biceps', NULL, 'Barbell or dumbbells', 'A curl with the upper arms supported on a pad.', 'Rest your upper arms on the preacher pad.
Curl the weight up.
Lower it until your arms are almost straight.'),
    ('Triceps Pushdown', 'ARMS', 'Triceps', NULL, 'Cable machine', 'A cable press down for the back of the arm.', 'Stand at a high pulley and hold the bar with elbows at your sides.
Push the bar down until your arms are straight.
Let it rise slowly.'),
    ('Skull Crusher', 'ARMS', 'Triceps', NULL, 'Barbell or EZ bar', 'A lying triceps extension.', 'Lie on a bench holding the bar above your chest.
Bend your elbows to lower the bar toward your forehead.
Extend your arms back up.'),
    ('Overhead Triceps Extension', 'ARMS', 'Triceps', NULL, 'Dumbbell', 'A triceps extension held behind the head.', 'Hold one dumbbell with both hands overhead.
Bend your elbows to lower it behind your head.
Extend your arms back up.'),
    ('Close-grip Bench Press', 'ARMS', 'Triceps', 'CHEST,SHOULDERS', 'Barbell', 'A bench press with a narrower grip.', 'Lie on a bench and grip the bar about shoulder width.
Lower the bar to your lower chest with elbows close to your body.
Press up to straight arms.'),
    ('Plank', 'ABDOMINALS', 'Core', 'SHOULDERS', 'Bodyweight', 'A static hold for the trunk.', 'Rest on your forearms and toes with your body in a straight line.
Keep your core tight and do not let your hips sag.
Hold, then rest. For a plank, log the seconds as reps.'),
    ('Crunch', 'ABDOMINALS', 'Upper abs', NULL, 'Bodyweight', 'A short curl-up of the upper body.', 'Lie on your back with your knees bent.
Curl your shoulders off the floor.
Lower with control.'),
    ('Hanging Leg Raise', 'ABDOMINALS', 'Lower abs', NULL, 'Pull-up bar', 'A raise of the legs while hanging.', 'Hang from a bar with your legs straight.
Raise your legs as high as you can control.
Lower slowly without swinging.'),
    ('Russian Twist', 'ABDOMINALS', 'Obliques', NULL, 'Bodyweight or plate', 'A rotation of the trunk while seated.', 'Sit leaning back slightly with your feet raised or on the floor.
Rotate your torso to one side, then the other.
Keep the movement controlled.'),
    ('Cable Crunch', 'ABDOMINALS', 'Abs', NULL, 'Cable machine', 'A weighted crunch from a kneeling position.', 'Kneel facing a high cable and hold the rope by your head.
Curl your trunk down toward your knees.
Return slowly.'),
    ('Mountain Climber', 'ABDOMINALS', 'Core', 'SHOULDERS,QUADRICEPS', 'Bodyweight', 'A fast alternating knee drive in a plank position.', 'Start in a high plank.
Drive one knee toward your chest, then switch legs.
Keep your hips low and steady.'),
    ('Barbell Back Squat', 'QUADRICEPS', 'Quadriceps', 'GLUTES,HAMSTRINGS', 'Barbell', 'A squat with the bar on your upper back.', 'Set the bar on your upper back and stand with feet shoulder width apart.
Sit down and back until your thighs are about parallel to the floor.
Drive up through your whole foot.'),
    ('Leg Press', 'QUADRICEPS', 'Quadriceps', 'GLUTES', 'Machine', 'A seated pressing movement for the legs.', 'Sit in the machine with your feet shoulder width apart on the platform.
Lower the platform until your knees are bent to about 90 degrees.
Press back up without locking your knees hard.'),
    ('Leg Extension', 'QUADRICEPS', 'Quadriceps', NULL, 'Machine', 'A seated knee extension.', 'Sit with the pad on your lower shins.
Extend your knees until your legs are straight.
Lower slowly.'),
    ('Bulgarian Split Squat', 'QUADRICEPS', 'Quadriceps', 'GLUTES', 'Dumbbells or bodyweight', 'A single-leg squat with the back foot raised.', 'Place your back foot on a bench behind you.
Lower straight down on your front leg.
Push up through your front foot.'),
    ('Goblet Squat', 'QUADRICEPS', 'Quadriceps', 'GLUTES', 'Dumbbell', 'A squat holding one weight at the chest.', 'Hold a dumbbell at your chest.
Squat down between your knees with an upright chest.
Stand back up.'),
    ('Walking Lunge', 'QUADRICEPS', 'Quadriceps', 'GLUTES,HAMSTRINGS', 'Bodyweight or dumbbells', 'A lunge that moves forward with each step.', 'Step forward into a lunge.
Lower your back knee toward the floor.
Push through your front foot to step into the next lunge.'),
    ('Romanian Deadlift', 'HAMSTRINGS', 'Hamstrings', 'GLUTES,BACK', 'Barbell or dumbbells', 'A hip hinge with nearly straight legs.', 'Hold the weight in front of your thighs with soft knees.
Push your hips back and lower the weight along your legs.
Squeeze your hips forward to stand.'),
    ('Lying Leg Curl', 'HAMSTRINGS', 'Hamstrings', 'CALVES', 'Machine', 'A leg curl lying face down.', 'Lie face down with the pad above your heels.
Curl your heels toward your glutes.
Lower slowly.'),
    ('Seated Leg Curl', 'HAMSTRINGS', 'Hamstrings', NULL, 'Machine', 'A leg curl in a seated position.', 'Sit with the pad above your heels and the thigh pad secure.
Curl your legs back and down.
Return slowly.'),
    ('Nordic Hamstring Curl', 'HAMSTRINGS', 'Hamstrings', 'GLUTES', 'Bodyweight', 'A kneeling lowering movement for the back of the thigh.', 'Kneel with your ankles held firmly.
Lower your body forward as slowly as you can.
Use your hands to catch yourself and push back up.'),
    ('Standing Calf Raise', 'CALVES', 'Calves', NULL, 'Machine or dumbbells', 'A raise onto the toes while standing.', 'Stand with the balls of your feet on an edge.
Rise up as high as you can.
Lower until you feel a stretch.'),
    ('Seated Calf Raise', 'CALVES', 'Calves', NULL, 'Machine', 'A calf raise with the knees bent.', 'Sit with the pad on your thighs and the balls of your feet on the platform.
Raise your heels as high as you can.
Lower slowly.'),
    ('Leg Press Calf Raise', 'CALVES', 'Calves', NULL, 'Machine', 'A calf raise on the leg press.', 'Place the balls of your feet low on the platform with legs almost straight.
Press the platform away with your toes.
Return slowly.'),
    ('Hip Thrust', 'GLUTES', 'Glutes', 'HAMSTRINGS', 'Barbell', 'A hip raise with your upper back on a bench.', 'Sit with your upper back against a bench and the bar over your hips.
Drive your hips up until your body is in a straight line.
Lower with control.'),
    ('Glute Bridge', 'GLUTES', 'Glutes', 'HAMSTRINGS', 'Bodyweight', 'A hip raise lying on the floor.', 'Lie on your back with your knees bent.
Lift your hips until your body is straight from shoulder to knee.
Lower slowly.'),
    ('Cable Kickback', 'GLUTES', 'Glutes', 'HAMSTRINGS', 'Cable machine', 'A leg kick backward on a cable.', 'Attach the cuff to one ankle and face the machine.
Kick your leg straight back.
Return slowly.'),
    ('Step-up', 'GLUTES', 'Glutes', 'QUADRICEPS', 'Dumbbells or bodyweight', 'A step onto a raised platform.', 'Place one foot fully on a box or bench.
Drive through that foot to stand up on the box.
Step down with control.'),
    ('Sumo Deadlift', 'GLUTES', 'Glutes', 'HAMSTRINGS,BACK', 'Barbell', 'A deadlift with a wide stance.', 'Stand with feet wide and toes turned out, gripping the bar between your legs.
Keep your chest up and push the floor apart as you stand.
Lower the bar with control.')
;
