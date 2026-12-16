import os
import re
import zipfile

games = [
    # Starter Pack (5)
    {
        "orig": "Fruit Ninja",
        "alt": "Blade Orchard",
        "category": "Starter Pack",
        "rating": "Easy",
        "players": "1-2P (Co-op / Split-Screen)",
        "summary": "High-velocity hand and arm swiping across 2D screen space to slice arcing produce while avoiding explosive hazards.",
        "landmarks": "Wrists (15, 16) and Index Fingers (19, 20) with One-Euro Filter smoothing.",
        "mechanics": "Swept line-segment collision between previous and current wrist positions to prevent tunneling at high speed. Velocity threshold (>1.2 SH/s) activates active blade trail. Slicing 3+ fruits in one continuous swipe triggers a Combo Blitz.",
        "modes": "Classic (3 misses / bomb ends run), Zen (90s, no bombs), Arcade (60s, special freeze/frenzy bananas).",
        "progression": "Wave spawn count scales from 2 to 8 items per volley; bomb ratio increases from 10% to 25% over 2 minutes.",
        "ui": "Mirrored camera or stylized dojo backdrop, glowing katana trails, juice splatter decals, top-left score, top-right 3 X-markers."
    },
    {
        "orig": "Whac-a-Mole",
        "alt": "Bonk Burrow",
        "category": "Starter Pack",
        "rating": "Easy",
        "players": "1-2P",
        "summary": "Fast-paced 2D hand-to-target collision reaction game where players smack popping critters before they retreat.",
        "landmarks": "Wrists (15, 16) mapped to oversized 2D mallet hitboxes (radius 0.06 SH).",
        "mechanics": "3x3 or 4x3 grid of holes mapped across reachable upper-body space. Instant collision on overlap while target is in 'Exposed' state. Golden critters give 2x points; spiked helmets deduct time/combo.",
        "modes": "60s Score Attack, Endless Survival (miss 5 critters = game over), 2P Competitive.",
        "progression": "Pop-up dwell time shrinks from 1.4s down to 0.55s; simultaneous pop-ups increase from 1 to 4.",
        "ui": "Comic impact stars ('BONK!'), screen shake on combos, countdown bar at top."
    },
    {
        "orig": "Go Keeper",
        "alt": "Net Guardian",
        "category": "Starter Pack",
        "rating": "Easy",
        "players": "1-2P",
        "summary": "Full-body silhouette and limb blocking game where players dive, stretch, and jump to deflect incoming 3D shots.",
        "landmarks": "Full upper & lower body capsules: Head (0), Shoulders (11-12), Arms (11-15, 12-16), Torso, Legs (23-28).",
        "mechanics": "Balls spawn from a 3D depth plane (Z=10 to Z=0) with a shrinking target ring showing arrival time. At Z=0, check 2D intersection against player limb capsules. Deflecting with hands gives clean saves; catching requires holding both hands on the ball.",
        "modes": "Penalty Shootout (10 shots), Endless Swarm (3 goals conceded = over), 2P Shared Goal.",
        "progression": "Shot speed increases, curveballs/knuckleballs added, and decoy strikers appear.",
        "ui": "Goalpost frame overlay, incoming ball trajectory glow, crowd roar audio on fingertip saves."
    },
    {
        "orig": "Starri",
        "alt": "Pulse Slash",
        "category": "Starter Pack",
        "rating": "Normal",
        "players": "1-2P (Split-Screen)",
        "summary": "Beat-synced rhythm game featuring directional arm slashes, hand catches, and obstacle dodges in time with music.",
        "landmarks": "Wrists (15, 16), Elbows (13, 14), Shoulders (11, 12), Head (0) normalized by shoulder width.",
        "mechanics": "DSP-synced audio clock driving 3D approaching notes. Timing windows: Perfect (±55ms), Great (±105ms), Good (±155ms). Supports 7 note types: Directional Slash, Cross-Slash, Catch/Tap, Sustain/Slide, Spiral, Drum, and Dodge Wall.",
        "modes": "Slash Mode (3D lanes), Catch Mode (2D screen space), Easy/Normal/Hard beatmaps, 2P Duel.",
        "progression": "Song BPM and note density scale by chart difficulty; JSON beatmap loader for custom tracks.",
        "ui": "Neon highway, hit-timing popups, combo multiplier gauge, live accuracy percentage."
    },
    {
        "orig": "Party Fowl",
        "alt": "Barnyard Blitz",
        "category": "Starter Pack",
        "rating": "Normal",
        "players": "2P Competitive",
        "summary": "Rapid-fire 2-player competitive micro-game compilation testing squats, balance, screen-wiping, and goofy poses.",
        "landmarks": "Dual-person Pose Landmarker (split left/right screen zones to prevent ID swapping).",
        "mechanics": "Modular micro-game runner loading 15-second challenges (e.g., squat to pump balloons, wave hands to wipe mud off camera, balance on one foot, rapid arm flapping). First to 5 micro-game wins takes the crown.",
        "modes": "Quick Match (Best of 5), Tournament (Best of 9), Practice Single Mini-Game.",
        "progression": "Micro-games speed up by 15% in tie-breaker rounds.",
        "ui": "Split-screen score banners, 3-second visual instruction cards before each micro-game, celebratory confetti."
    },

    # Arcade & Classic Action (7)
    {
        "orig": "Active Arcade",
        "alt": "Reflex Lab",
        "category": "Arcade & Classic Action",
        "rating": "Easy",
        "players": "1-2P",
        "summary": "Minimalist 2D camera-overlay reaction drills involving touching glowing boxes, dodging sweeping lasers, and jumping.",
        "landmarks": "Wrists (15, 16), Ankles (27, 28), Head (0), Hip midpoint (23-24).",
        "mechanics": "Suite of lightweight 2D drills: Box Touch (hit lit tiles), Laser Dodge (duck/jump over moving red lines), Cone Sprint (lateral shuffle between left/right zones).",
        "modes": "60s High Score per drill, Daily Mix Playlist.",
        "progression": "Laser speed and target spawn cadence ramp linearly every 10 seconds.",
        "ui": "Clean AR camera feed with high-contrast vector shapes and crisp arcade synth SFX."
    },
    {
        "orig": "Brick Buster",
        "alt": "Paddle Smash",
        "category": "Arcade & Classic Action",
        "rating": "Easy",
        "players": "1-2P",
        "summary": "Breakout-style arcade game where lateral body movement or hand position controls the paddle to shatter brick formations.",
        "landmarks": "Hip midpoint X (23, 24) for full-body mode OR dominant Wrist X (15/16) for hand mode.",
        "mechanics": "2D rigid-body ball reflection off paddle (angle based on hit offset from paddle center) and destructible brick grid. Falling power-ups (Multi-ball, Wide Paddle, Laser) caught by moving into them.",
        "modes": "Stage Progression (30 levels), Endless Wall, 2P Co-op Dual Paddle.",
        "progression": "Multi-hit armored bricks, moving bumpers, and faster ball base speeds on higher stages.",
        "ui": "Retro neon brick grid, paddle energy glow, lives and stage counter at top."
    },
    {
        "orig": "Juglr",
        "alt": "AirKeep",
        "category": "Arcade & Classic Action",
        "rating": "Easy",
        "players": "1-2P (Co-op / Versus)",
        "summary": "Full-body silhouette physics game where players bounce and keep virtual balls and objects aloft using hands, head, and knees.",
        "landmarks": "Head (0), Wrists (15, 16), Elbows (13, 14), Knees (25, 26), Ankles (27, 28).",
        "mechanics": "Arcade upward-biased bounce physics (clamped ±40° from vertical, minimum upward pop +0.95 SH/s). Body-part multipliers: Hands 1x, Head 2x, Knees/Feet 3x. Includes Beach Balls, Balloons, Heavy Balls, Super Balls, and Bombs.",
        "modes": "Endless (3 lives), Time Attack (60s), 2P Co-op Pass, 2P Split-Screen Versus.",
        "progression": "Active objects scale from 1 to 6; gravity scales +5% every 30s in Chaos phase.",
        "ui": "Mirrored camera or neon silhouette shader, pitch-shifting combo chimes, floating limb bonus text."
    },
    {
        "orig": "Arrow Party",
        "alt": "Quiver Quest",
        "category": "Arcade & Classic Action",
        "rating": "Normal",
        "players": "1-2P",
        "summary": "Two-handed bow draw and release archery game across moving targets, balloons, and bullseye challenges.",
        "landmarks": "Both Wrists (15, 16) and Shoulders (11, 12).",
        "mechanics": "Lead hand positions the bow reticle; draw hand pulls away from lead hand to build tension (distance mapped to arrow velocity). Rapidly relaxing/opening or snapping draw hand releases the arrow along a 3D parabolic arc with wind factor.",
        "modes": "Target Range, Balloon Pop Blitz, Moving Bullseye Duel (2P).",
        "progression": "Smaller targets, faster lateral movement, crosswinds, and obstacle shields.",
        "ui": "Dynamic reticle with draw-tension ring, wind direction indicator, arrow trail."
    },
    {
        "orig": "Doodle Heads",
        "alt": "Sketch Invaders",
        "category": "Arcade & Classic Action",
        "rating": "Easy",
        "players": "1-2P",
        "summary": "2D Galaga-style arcade shooter where players move laterally to dodge enemy fire and raise hands to blast waves and bosses.",
        "landmarks": "Head (0) / Torso center for ship X-position; Wrists (15, 16) above Shoulders (11, 12) for firing.",
        "mechanics": "Player's live head cutout sits in a hand-drawn spaceship. Raising one hand fires standard blaster; raising both hands charges a mega-beam. Dodging requires stepping left/right.",
        "modes": "Wave Survival, Boss Rush, 2P Co-op Squadron.",
        "progression": "Enemy formations gain dive-bomb patterns, shields, and multi-phase notebook-doodle bosses.",
        "ui": "Notebook paper background, hand-drawn ink explosions, heart health bar."
    },
    {
        "orig": "PAC-MAN on Nex",
        "alt": "Maze Chomper",
        "category": "Arcade & Classic Action",
        "rating": "Normal",
        "players": "1-4P",
        "summary": "Maze-chase classic controlled by pointing your arm as a directional joystick and jumping to leap over pursuing ghosts.",
        "landmarks": "Dominant Shoulder-to-Wrist vector (12->16) for 4-way cardinal direction; Hip Y-velocity for jump.",
        "mechanics": "Arm angle quantized to Up/Down/Left/Right with a 15° deadzone to prevent accidental turns. Jumping triggers a brief invulnerable hop over ghosts (with cooldown). Power pellets turn ghosts vulnerable.",
        "modes": "Classic Maze, 2-4P Battle Royale (chomp pellets and bump rivals).",
        "progression": "Ghost scatter/chase AI speeds up per level; shorter power-pellet durations.",
        "ui": "Top-down neon maze, small corner pose-direction indicator, classic chomp audio."
    },
    {
        "orig": "Tumbobots",
        "alt": "Clank Brawlers",
        "category": "Arcade & Classic Action",
        "rating": "Normal",
        "players": "1-2P (1v1)",
        "summary": "1v1 ragdoll physics brawler and soccer arena where arm angles drive clumsy robot limbs to smash the opponent's head button.",
        "landmarks": "Shoulders (11, 12), Elbows (13, 14), Wrists (15, 16) mapped to 2D/3D physics hinge joints.",
        "mechanics": "Spring-damper torque controllers match robot arm angles to player arm angles. Leaning torso shifts robot center-of-mass to waddle/lunge. Hitting opponent's head-button triggers KO.",
        "modes": "1v1 Arena Brawl, Bot Soccer, Best-of-5 Rounds.",
        "progression": "Arena hazards (conveyor belts, bumpers, low-gravity floors) unlock across stages.",
        "ui": "Cartoon metallic sparks, slow-mo KO camera, round win pips."
    },

    # Sports & Active Competition (8)
    {
        "orig": "Basketball Knockout",
        "alt": "Hoop Streak",
        "category": "Sports & Active Competition",
        "rating": "Easy",
        "players": "1-2P",
        "summary": "Arc-based 3D basketball shooting game driven by upward shooting motions and wrist flick timing.",
        "landmarks": "Wrists (15, 16) and Elbows (13, 14) upward Y-velocity and release angle.",
        "mechanics": "Bringing hands to chest/forehead primes the shot; rapid upward extension launches the ball. Peak upward velocity maps to shot power; horizontal wrist offset maps to aim. Swishes build a 'On Fire' 2x streak.",
        "modes": "60s Shootout, Knockout (beat opponent's score), 3-Point Rack.",
        "progression": "Hoop begins moving side-to-side after 30s; bonus money-balls appear.",
        "ui": "3D backboard/rim, shot-arc preview meter, swish flame VFX."
    },
    {
        "orig": "Bowling Strike",
        "alt": "Alley Motion",
        "category": "Sports & Active Competition",
        "rating": "Normal",
        "players": "1-6P (Turn-Based)",
        "summary": "3D physics bowling using lateral foot positioning, an arm pendulum swing, and wrist twist for hook spin.",
        "landmarks": "Hip center X for lane alignment; dominant Shoulder (12), Elbow (14), Wrist (16) for pendulum arc.",
        "mechanics": "3-state machine: Aim (step left/right) -> Swing (backswing + forward swing velocity) -> Release (wrist crosses hip plane). Lateral wrist drift at release applies hook spin to the 3D RigidBody ball.",
        "modes": "5-Frame Quick Game, 10-Frame Classic, Spare Challenge, Obstacle Lanes.",
        "progression": "Oil pattern variations and moving lane bumpers in Challenge mode.",
        "ui": "Overhead bowling scoreboard, lane aim arrow, pin-action replay cam."
    },
    {
        "orig": "Homerun Heroes: StarStrikers",
        "alt": "Slugger Derby",
        "category": "Sports & Active Competition",
        "rating": "Normal",
        "players": "1-2P",
        "summary": "Two-handed baseball batting derby measuring swing plane, timing, and bat speed against varied pitches.",
        "landmarks": "Both Wrists (15, 16) held together + Shoulder rotation (11, 12).",
        "mechanics": "Pitcher throws fastballs, curveballs, and changeups with a shrinking strike-zone ring. Horizontal wrist sweep velocity across torso determines exit velocity; timing relative to zone determines pull/center/opposite-field angle.",
        "modes": "10-Out Home Run Derby, Arcade Target Bash, 2P Turn-Based Derby.",
        "progression": "Faster pitch speeds, breaking balls, and stadium wind shifts.",
        "ui": "Distance tracker (feet/meters), fiery home-run ball trail, stadium fireworks."
    },
    {
        "orig": "NHL Puck Rush",
        "alt": "Slapshot Blitz",
        "category": "Sports & Active Competition",
        "rating": "Normal",
        "players": "1-2P",
        "summary": "Fast-paced hockey shooting gallery using slapshot, wrist-shot, and rebound-timing motions against a goalie.",
        "landmarks": "Both Wrists (15, 16) low-to-high sweep vector + Torso twist.",
        "mechanics": "Low stick-swing gesture launches puck toward goalie net corners based on follow-through direction. Rebounds bounce back for one-timer bonus shots.",
        "modes": "60s Target Smash, Goalie Shootout, 2P Split-Net Rush.",
        "progression": "Goalie reaction speed improves; smaller corner targets and moving blockers appear.",
        "ui": "Ice rink perspective, puck speed radar (MPH), goal horn and red flashing light."
    },
    {
        "orig": "Tennis Smash: Racketville",
        "alt": "Court Swing",
        "category": "Sports & Active Competition",
        "rating": "Normal",
        "players": "1-2P",
        "summary": "3D court tennis recognizing forehands, backhands, and overhead serves combined with lateral footwork.",
        "landmarks": "Hip X for court positioning; dominant Wrist (15/16) swing vector relative to torso side.",
        "mechanics": "Ball approach triggers timing window. Swinging on dominant side = Forehand; crossing torso = Backhand; high overhead swing = Smash/Serve. Swing timing aims cross-court vs down-the-line.",
        "modes": "Exhibition Match, Rally Survival, Tournament Cup, 2P Split-Screen.",
        "progression": "AI opponents gain faster movement, drop shots, and heavy topspin.",
        "ui": "Court minimap, bounce landing ring, match score (15-30-40-Game)."
    },
    {
        "orig": "Dude Perfect: Trickshot Challenge",
        "alt": "Stunt Shot Arena",
        "category": "Sports & Active Competition",
        "rating": "Normal",
        "players": "1-2P",
        "summary": "Physics-based trickshot puzzle game using body alignment, aiming gestures, and timed throws across Rube Goldberg courses.",
        "landmarks": "Dominant Arm (12-14-16) for aim vector and throw release; Torso lean for bank angle.",
        "mechanics": "Aim parabolic trajectory line using arm angle, then execute throwing motion to launch basketballs, frisbees, or ping-pong balls off trampolines, fans, and ramps into targets.",
        "modes": "30 Stunt Stages, Freestyle Trick Builder, 2P HORSE.",
        "progression": "Multi-bounce chains, moving platforms, and wind fans.",
        "ui": "Dotted trajectory preview, slow-mo final bounce cam, 'SICK SHOT!' banners."
    },
    {
        "orig": "NBA Versus",
        "alt": "Court Kings 1v1",
        "category": "Sports & Active Competition",
        "rating": "Hard",
        "players": "1-2P",
        "summary": "1v1 3D street/pro basketball combining offensive dribble, crossover, and jump-shot gestures with defensive blocks and steals.",
        "landmarks": "Full-body Pose: Wrists (15, 16) for dribble/steal, Hip X for drive direction, Knee/Hip Y for jump shot/block.",
        "mechanics": "Complex offense/defense state machine. Rhythmic downward hand pats dribble; quick lateral step + arm cross triggers crossover ankle-breaker; jump + upward flick shoots. On defense, mirror attacker and raise hands to contest.",
        "modes": "First to 11, 2-Minute Quarter, AI Ladder, 2P Local Versus.",
        "progression": "AI adapts to repetitive moves and tightens defensive contests.",
        "ui": "Shot clock, stamina/heat meter, 3D broadcast camera angle."
    },
    {
        "orig": "NFL FLAG Heroes",
        "alt": "Gridiron Rush",
        "category": "Sports & Active Competition",
        "rating": "Hard",
        "players": "1-2P",
        "summary": "5v5 arcade flag football featuring quarterback passing motions, running in place to sprint, and leaning to juke defenders.",
        "landmarks": "Knees (25, 26) alternating lift for sprint speed; Torso lean for juke; Dominant arm (12-16) for QB throw.",
        "mechanics": "Phase 1 (QB): Point/look at receiver lane and throw to pass. Phase 2 (Runner): Run in place to accelerate, lean left/right to juke flag-pullers, jump to hurdle. Defense: Mirror runner and swipe to pull flags.",
        "modes": "Quick Drive, Full 4-Quarter Game, 2P Co-op.",
        "progression": "Faster blitzing defenders and tighter coverage zones.",
        "ui": "Down-and-distance HUD, receiver icon indicators, touchdown confetti."
    },

    # Adventure, Racing & Combat (14)
    {
        "orig": "Air Racer",
        "alt": "Sky Glider",
        "category": "Adventure, Racing & Combat",
        "rating": "Easy",
        "players": "1-2P",
        "summary": "Aerial ring-flying racer where spreading your arms like wings and tilting your torso banks and pitches your aircraft.",
        "landmarks": "Left/Right Wrists (15, 16) and Shoulders (11, 12).",
        "mechanics": "Line angle between Left and Right Wrists controls roll/bank; average wrist height relative to shoulders controls pitch (climb/dive). Flying through rings boosts speed.",
        "modes": "Time Trial, Ring Rush, 2P Split-Screen Race.",
        "progression": "Tighter canyons, moving rings, and wind turbulence.",
        "ui": "3D cockpit/chase cam, airspeed HUD, ring-combo multiplier."
    },
    {
        "orig": "Chroma Crew",
        "alt": "Neon Grind",
        "category": "Adventure, Racing & Combat",
        "rating": "Normal",
        "players": "1-2P",
        "summary": "Skateboarding action racer where leaning steers, jumping clears gaps, and crouching grinds rails while painting the course.",
        "landmarks": "Shoulder/Hip lean angle for steering; Hip Y-position for jump and crouch/grind.",
        "mechanics": "Forward-scrolling 3D urban course. Jumping onto rails triggers grind; tilting arms in mid-air performs grab tricks for paint-boost energy.",
        "modes": "Turf Paint Race, Trick Attack, 2P Paint Clash.",
        "progression": "Multi-tier rails, faster cruise speeds, and rival skaters.",
        "ui": "Paint coverage percentage bar, trick combo counter, vibrant ink trails."
    },
    {
        "orig": "Freefall Racers",
        "alt": "Wingsuit Drop",
        "category": "Adventure, Racing & Combat",
        "rating": "Normal",
        "players": "1-2P",
        "summary": "Vertical skydiving race where spreading arms glides, tucking arms dives faster, and leaning steers through sky hoops.",
        "landmarks": "Wrist-to-Wrist horizontal span (dive vs glide) + Shoulder tilt (steering).",
        "mechanics": "Arms tucked to sides = max dive speed, low maneuverability; arms spread wide = slower descent, sharp turning. Draft through wind tunnels for boosts.",
        "modes": "Vertical Grand Prix, Hoop Slalom, 2P Split-Screen.",
        "progression": "Narrower cloud canyons, floating balloons, and updraft hazards.",
        "ui": "Altimeter bar, vertical speed indicator, wind-streak screen edges."
    },
    {
        "orig": "Miniacs: Steering Madness",
        "alt": "Kart Wheelers",
        "category": "Adventure, Racing & Combat",
        "rating": "Normal",
        "players": "1-2P",
        "summary": "Arcade kart racer where holding hands like a steering wheel turns the kart and leaning/gesturing triggers drifts and items.",
        "landmarks": "Left/Right Wrists (15, 16) angle for steering wheel rotation; Torso lean for drift; Quick hand raise for item use.",
        "mechanics": "Auto-acceleration removes pedal complexity. Steering wheel angle maps smoothly to turn rate. Leaning into a turn initiates Mario-Kart-style drift boost.",
        "modes": "Grand Prix (3 Cups), Time Trial, 2P Split-Screen.",
        "progression": "Higher CC speed classes and smarter rubber-banding AI.",
        "ui": "Lap counter, position badge (1st-8th), item box slot, track minimap."
    },
    {
        "orig": "Pip's Tale",
        "alt": "Hopwood Forest",
        "category": "Adventure, Racing & Combat",
        "rating": "Normal",
        "players": "1P",
        "summary": "Whimsical side-scrolling platformer controlled by physical hopping, jumping, and leaning through an enchanted forest.",
        "landmarks": "Hip/Knee Y-velocity for jump height; Torso lean for walk/run speed.",
        "mechanics": "Small hop = short jump; big jump = high leap. Reaching up grabs overhead vines; crouching slides under thorns.",
        "modes": "Story Adventure (15 stages), Acorn Time Trial.",
        "progression": "Moving platforms, bouncing mushrooms, and gentle forest boss chases.",
        "ui": "Storybook art style, acorn counter, heart health icons."
    },
    {
        "orig": "Aeon Guard",
        "alt": "Starlight Sentinel",
        "category": "Adventure, Racing & Combat",
        "rating": "Normal",
        "players": "1-2P",
        "summary": "Sci-fi action combat game using arm slashes, palm energy blasts, and crossed-arm shields against cosmic waves.",
        "landmarks": "Wrists (15, 16), Elbows (13, 14), Shoulders (11, 12).",
        "mechanics": "Fast arm slash = melee plasma blade; thrusting both palms forward = energy beam; crossing forearms in front of chest = energy shield to deflect projectiles.",
        "modes": "Wave Defense, Campaign Missions, 2P Co-op.",
        "progression": "Shielded enemies requiring heavy blasts, flanking drones, and boss fights.",
        "ui": "Sci-fi visor HUD, shield durability bar, wave counter."
    },
    {
        "orig": "Avatar: The Last Airbender Earth Rumble",
        "alt": "Terra Benders",
        "category": "Adventure, Racing & Combat",
        "rating": "Hard",
        "players": "1-2P",
        "summary": "Martial-arts combat arena where stomps, punches, and raised-arm stances summon elemental rock walls and boulders.",
        "landmarks": "Full-body Pose: Ankles (27, 28) for stomp, Wrists (15, 16) for punches/pushes, Knees (25, 26) for horse stance.",
        "mechanics": "Gesture-to-ability classifier: Foot stomp raises a rock pillar; forward punch launches it; raising both arms pulls up a defensive stone wall. Combos chain stances together.",
        "modes": "Rumble Tournament, Training Dojo, 2P Duel.",
        "progression": "Opponents with distinct elemental timing patterns and unblockable attacks.",
        "ui": "Elemental chi meter, health bars, dust/rock particle effects."
    },
    {
        "orig": "How to Train Your Dragon: Riders of the Skies",
        "alt": "Drake Riders",
        "category": "Adventure, Racing & Combat",
        "rating": "Hard",
        "players": "1-2P",
        "summary": "3D dragon-flight adventure combining arm banking/flapping with aerial fireball targeting and island exploration.",
        "landmarks": "Arms (11-15, 12-16) for banking/flapping; Forward punch/nod for fireball release.",
        "mechanics": "Flap arms to gain altitude/speed, tilt arms to steer through sea stacks, aim reticle with torso/head to blast floating targets and enemy ships.",
        "modes": "Island Quests, Sky Race, Target Blitz.",
        "progression": "Storm weather, moving fleet targets, and unlockable dragon flight stats.",
        "ui": "3D open-sky HUD, fireball cooldown gauge, compass objective markers."
    },
    {
        "orig": "Kung Fu Panda: Train Like a Master",
        "alt": "Dojo Strike",
        "category": "Adventure, Racing & Combat",
        "rating": "Normal",
        "players": "1-2P",
        "summary": "Martial-arts training game recognizing strikes, chops, kicks, and blocks against wooden dummies and incoming targets.",
        "landmarks": "Wrists (15, 16), Elbows (13, 14), Knees (25, 26), Ankles (27, 28).",
        "mechanics": "Color-coded target zones appear around the player: Punch high pads, chop side boards, kick low targets, and hold guard pose when red warning flashes.",
        "modes": "Master Trials, Endless Dummy Rush, 2P Co-op.",
        "progression": "Multi-hit martial-arts sequences and faster reaction windows.",
        "ui": "Scroll-style combo counter, ink-brush strike trails, gong SFX."
    },
    {
        "orig": "Miraculous Ladybug: Paris Dash",
        "alt": "Rooftop Runner",
        "category": "Adventure, Racing & Combat",
        "rating": "Normal",
        "players": "1-2P",
        "summary": "3D endless rooftop runner using running-in-place, jumping, ducking, lane leaning, and yo-yo swing gestures.",
        "landmarks": "Hip X (3-lane switch), Hip Y (jump/duck), Dominant Wrist upward flick (grapple swing).",
        "mechanics": "3-lane runner over rooftops. Jump over chimneys, duck under clotheslines, lean to collect tokens, and flick wrist upward at grapple icons to swing across wide streets.",
        "modes": "Endless Dash, Villain Chase Stages, 2P Co-op.",
        "progression": "Speed increases every 500m; tighter obstacle combos.",
        "ui": "Distance meter, token count, speed-boost gauge."
    },
    {
        "orig": "Sonic Forces: Rival Rush",
        "alt": "Turbo Sprint",
        "category": "Adventure, Racing & Combat",
        "rating": "Normal",
        "players": "1-2P",
        "summary": "High-speed 3D lane racer where players lean left/right to switch lanes, jump/squat over hazards, and raise an arm for boosts.",
        "landmarks": "Torso X (lane position), Hip Y (jump/roll), Raised Wrist (boost trigger).",
        "mechanics": "Fast 3-lane track with speed pads, ring lines, and rival racers. Collecting rings fills boost bar; raising an arm activates invulnerable turbo dash.",
        "modes": "Rival Race, Endless Sprint, 2P Split-Screen.",
        "progression": "Loop-de-loops, laser barriers, and faster rival AI.",
        "ui": "Ring counter, boost meter, race placement indicator."
    },
    {
        "orig": "Sword Slash Adventure",
        "alt": "Blade Quest RPG",
        "category": "Adventure, Racing & Combat",
        "rating": "Hard",
        "players": "1P",
        "summary": "First-person fantasy action-RPG using directional sword slashes, shield blocks, and spell gestures against monsters.",
        "landmarks": "Dominant Wrist (16) for sword slash vector; Off-hand Wrist (15) raised across chest for shield.",
        "mechanics": "Enemies telegraph directional openings (horizontal, vertical, diagonal). Matching the slash direction breaks armor; raising off-hand blocks counterattacks. Level up gear between encounters.",
        "modes": "Campaign Map, Endless Dungeon, Boss Arena.",
        "progression": "Multi-phase bosses, elemental weaknesses, and upgradeable swords.",
        "ui": "HP/Stamina bars, enemy telegraph arrows, loot popups."
    },
    {
        "orig": "Teenage Mutant Ninja Turtles: Rooftop Mayhem",
        "alt": "Sewer Strikers",
        "category": "Adventure, Racing & Combat",
        "rating": "Hard",
        "players": "1-2P (Co-op)",
        "summary": "Side-scrolling beat-'em-up runner combining jumping, ducking, and punching/slicing through waves of minions and bosses.",
        "landmarks": "Wrists (15, 16) for rapid strikes/combos; Hip Y for jump/duck.",
        "mechanics": "Auto-scrolling brawler. Punch/slice left or right when enemies enter strike range; jump over traps; perform dual-arm special move when meter is full.",
        "modes": "Story Stages, Survival Brawl, 2P Co-op.",
        "progression": "Armored foot-soldiers, projectile throwers, and multi-stage sewer bosses.",
        "ui": "Comic-book hit words ('POW!', 'WHAM!'), health pizza slices, special meter."
    },
    {
        "orig": "Unicorn Academy: Friendship Adventures",
        "alt": "Starlight Riders",
        "category": "Adventure, Racing & Combat",
        "rating": "Hard",
        "players": "1P",
        "summary": "3D magical riding and questing adventure using leaning to steer, jumping over obstacles, and wand/magic casting gestures.",
        "landmarks": "Torso lean (steering), Hip Y (jump), Wrist circle/wave (magic cast).",
        "mechanics": "Ride through 3D forest trails, jump fallen logs, lean to collect starlight crystals, and trace glowing shapes with your hand to cast spells and solve gentle puzzles.",
        "modes": "Story Quests, Free Ride, Crystal Trail.",
        "progression": "New magical trails and spell gestures unlock across chapters.",
        "ui": "Sparkle trail VFX, quest objective tracker, bond meter."
    },

    # Party, Trivia & Mini-Game Collections (7)
    {
        "orig": "Mirrorama",
        "alt": "Filter Funhouse",
        "category": "Party, Trivia & Mini-Game Collections",
        "rating": "Easy",
        "players": "1-4+P (Unlimited)",
        "summary": "Open-ended AR camera sandbox with real-time face/body filters, hats, and interactive physics props.",
        "landmarks": "Face Mesh / Nose (0) + Ears (7, 8) for hats/masks; Wrists (15, 16) to swat floating physics props.",
        "mechanics": "Sandbox scene manager swapping 20-30 lightweight AR shaders and 2D/3D physics toys (bubbles, confetti cannons, giant googly eyes, animal ears).",
        "modes": "Free Play Sandbox, Photo Booth Timer.",
        "progression": "N/A (Creative toy sandbox).",
        "ui": "Side carousel of filter icons selectable by hand hover."
    },
    {
        "orig": "Copy Cat Deluxe",
        "alt": "Pose Mimic",
        "category": "Party, Trivia & Mini-Game Collections",
        "rating": "Easy",
        "players": "1-2P",
        "summary": "Static and dynamic pose-matching game where players fit their body into on-screen silhouettes before the timer expires.",
        "landmarks": "12 key upper/lower body joints normalized by torso scale.",
        "mechanics": "Computes cosine similarity between player limb vectors and target pose vectors. Holding >85% match for 0.8s locks in a 'PERFECT!' clear.",
        "modes": "Classic Wall (3 misses), 60s Pose Blitz, 2P Mirror Duel.",
        "progression": "More asymmetric poses (one-leg balances, wide squats) and shorter timers.",
        "ui": "Glowing silhouette outline turning green as joints align, camera snapshot gallery at end."
    },
    {
        "orig": "Dragon Jumpers",
        "alt": "Flame Hop",
        "category": "Party, Trivia & Mini-Game Collections",
        "rating": "Easy",
        "players": "1-4P",
        "summary": "1-4 player survival jumper where players time vertical jumps to clear sweeping flame bars and rolling hazards.",
        "landmarks": "Hip/Ankle Y-position per player zone (up to 4 horizontal lanes).",
        "mechanics": "Calibrate standing baseline Hip Y per player. When sweeping hazard reaches player X, Hip Y must exceed baseline + 0.08 SH to clear safely.",
        "modes": "Last Jumper Standing, Endless Co-op Jump Counter.",
        "progression": "Sweeper speed increases, double-jumps and direction reversals added.",
        "ui": "Player avatar rings at feet, jump-streak counter, dramatic slow-mo elimination."
    },
    {
        "orig": "Connect 4 Bounce",
        "alt": "Four-in-a-Row Toss",
        "category": "Party, Trivia & Mini-Game Collections",
        "rating": "Easy",
        "players": "1-2P",
        "summary": "Active tabletop twist where players move laterally to aim and toss/bounce discs into a vertical Connect 4 grid.",
        "landmarks": "Torso X for column selection; Dominant Wrist upward flick for disc toss.",
        "mechanics": "Step left/right to align with one of 7 columns; flick wrist to bounce a disc into the slot. Standard 4-in-a-row win detection (horizontal, vertical, diagonal).",
        "modes": "1P vs AI, 2P Turn-Based, 2P Simultaneous Speed-Bounce.",
        "progression": "AI difficulty levels (Easy/Medium/Hard minimax).",
        "ui": "3D vertical grid, highlighted column indicator, winning line glow."
    },
    {
        "orig": "Hungry Hungry Hippos Move N' Munch",
        "alt": "Chomp Frenzy",
        "category": "Party, Trivia & Mini-Game Collections",
        "rating": "Easy",
        "players": "1-4P",
        "summary": "Frantic competitive game using rapid arm/body chomping and lunging motions to gobble marbles.",
        "landmarks": "Wrists (15, 16) vertical clap/chomp oscillation frequency OR rapid forward/downward lunges.",
        "mechanics": "Each completed chomp cycle extends the player's hippo neck into the center pit to swallow colliding marbles. Golden marbles = 3 pts; spicy peppers stun for 1.5s.",
        "modes": "Classic Marble Pit, Golden Rush, 2-4P Party.",
        "progression": "Faster marble spawning and bouncing bonus rounds.",
        "ui": "Top-down arena, marble counters per corner, energetic chomp SFX."
    },
    {
        "orig": "What on Earth?",
        "alt": "Jump Trivia",
        "category": "Party, Trivia & Mini-Game Collections",
        "rating": "Easy",
        "players": "1-4P",
        "summary": "Active trivia game show where players jump quickly to buzz in, then step or point to select their answer.",
        "landmarks": "Hip Y-velocity (jump buzz-in); Wrist/Torso X (zone selection A/B/C/D).",
        "mechanics": "Question appears with 4 answer zones. First player to jump buzzes in (or all players run to their chosen answer zone before timer hits 0). JSON question bank.",
        "modes": "Family Trivia, Kids Edition, Lightning Round.",
        "progression": "Double-point final round.",
        "ui": "TV game show stage, buzz-in spotlight, streak multiplier."
    },
    {
        "orig": "Candy Land Sugary Sprint",
        "alt": "Sweet Dash",
        "category": "Party, Trivia & Mini-Game Collections",
        "rating": "Normal",
        "players": "1-2P",
        "summary": "Colorful endless runner and board-game dash where players run in place, lean, jump, and collect treats.",
        "landmarks": "Knees (25, 26) for running speed; Torso X for lane; Hip Y for jump.",
        "mechanics": "Run through themed candy biomes (Peppermint Forest, Gumdrop Mountains), jump sticky molasses puddles, and grab color-matched candy bonuses.",
        "modes": "Castle Race, Endless Sweet Run, 2P Co-op.",
        "progression": "Faster track segments and branching shortcut ramps.",
        "ui": "Pastel 3D world, candy jar score meter, map progress bar."
    },

    # Puzzle & Brain Games (8)
    {
        "orig": "2048 Arms",
        "alt": "Swipe 2048",
        "category": "Puzzle & Brain Games",
        "rating": "Easy",
        "players": "1P",
        "summary": "Classic 2048 sliding-tile number puzzle controlled entirely by crisp directional arm swipes.",
        "landmarks": "Dominant Wrist (15/16) displacement vector.",
        "mechanics": "Fast wrist displacement >0.25 SH within 0.3s triggers a cardinal swipe (Up/Down/Left/Right) with a 0.4s debounce cooldown to prevent double-moves.",
        "modes": "Classic 4x4, Speed 2048 (3-min timer), Zen.",
        "progression": "Tile values scale exponentially (2 -> 2048+).",
        "ui": "Clean 4x4 grid overlay, directional swipe arrow feedback, undo gesture (wave both hands)."
    },
    {
        "orig": "Luminous",
        "alt": "Aether Flow",
        "category": "Puzzle & Brain Games",
        "rating": "Easy",
        "players": "1-2P",
        "summary": "Relaxing zen experience where slow, smooth hand orbiting guides glowing light trails and ambient chimes.",
        "landmarks": "Both Wrists (15, 16) with heavy smoothing for fluid particle attraction.",
        "mechanics": "GPU particle system attracted to wrist coordinates. Guiding light ribbons through floating chime nodes generates generative pentatonic melodies.",
        "modes": "Zen Freeflow, Constellation Connect, 2P Harmony.",
        "progression": "Unlockable color palettes and ambient soundscapes.",
        "ui": "Minimalist dark backdrop, bloom shaders, zero stressful timers."
    },
    {
        "orig": "Starzzle",
        "alt": "Constellation Match",
        "category": "Puzzle & Brain Games",
        "rating": "Easy",
        "players": "1-2P",
        "summary": "Speed puzzle where players move hands and body to connect glowing star nodes into matching geometric patterns.",
        "landmarks": "Wrists (15, 16) and Head (0) as star-node anchors.",
        "mechanics": "A target geometric pattern is shown; player moves hands to touch/hold star nodes in sequence or simultaneously to complete the shape faster than the clock or opponent.",
        "modes": "60s Star Blitz, 2P Split-Screen Race.",
        "progression": "More complex 4- to 6-point shapes and rotating patterns.",
        "ui": "Starfield canvas, glowing laser lines connecting touched nodes."
    },
    {
        "orig": "Mingle",
        "alt": "Crowd Match",
        "category": "Puzzle & Brain Games",
        "rating": "Easy",
        "players": "1-2P",
        "summary": "Active hidden-object match-and-merge game where players hover hands over identical characters across bustling maps.",
        "landmarks": "Both Wrists (15, 16) as dual 2D cursors.",
        "mechanics": "Place left hand on Character A and right hand on matching Character B for 0.6s to merge/clear them from a crowded illustrated scene.",
        "modes": "25 Themed Maps, Timed Clear, 2P Co-op.",
        "progression": "Denser crowds and more similar-looking decoy characters.",
        "ui": "Dual glowing magnifying-glass cursors, remaining pairs counter."
    },
    {
        "orig": "Brainy Inc.",
        "alt": "Mind Sprint",
        "category": "Puzzle & Brain Games",
        "rating": "Normal",
        "players": "1-3P",
        "summary": "Rapid-fire brain teasers (memory, quick math, color-word Stroop tests, pattern logic) answered via body zones.",
        "landmarks": "Torso X (zone stepping) and Wrists (15, 16) for tapping floating answer orbs.",
        "mechanics": "Rotates through 6 cognitive micro-tests (e.g., hit the higher sum, memorize flashing grid, match color not word) under a 90-second brain-age timer.",
        "modes": "Daily Brain Check, Endless Logic, 2-3P Quiz Off.",
        "progression": "Higher arithmetic complexity and shorter memory flash durations.",
        "ui": "Clean corporate-cartoon lab aesthetic, Brain Score summary card."
    },
    {
        "orig": "GALAX",
        "alt": "Orbit Logic",
        "category": "Puzzle & Brain Games",
        "rating": "Normal",
        "players": "1-2P (Co-op)",
        "summary": "Spatial logic puzzle where players move laterally and squat to pilot ships and solve grid-based board layouts.",
        "landmarks": "Torso X (column), Hip Y squat (lock/slide piece), Wrist point (select ship).",
        "mechanics": "Slide-block spatial puzzle (inspired by SmartGames) where ships only stop when hitting another ship or asteroid. Co-op players coordinate alternating moves.",
        "modes": "50 Puzzle Stages, 2P Co-op.",
        "progression": "Larger grids and multi-step move solutions (5 to 15 moves).",
        "ui": "Top-down sci-fi grid, move counter, hint button."
    },
    {
        "orig": "Rubik's Showdown",
        "alt": "Cube Twist",
        "category": "Puzzle & Brain Games",
        "rating": "Normal",
        "players": "1-2P",
        "summary": "Two-handed twisting and rotating gestures to manipulate and solve virtual 2x2 and 3x3 puzzle cubes.",
        "landmarks": "Both Wrists (15, 16) relative rotation and swipe vectors.",
        "mechanics": "Left hand selects/holds cube face; right hand swipes up/down/left/right to rotate that slice. Includes guided beginner face-matching challenges.",
        "modes": "Single-Face Race, 2x2 Cube, 3x3 Classic, 2P Showdown.",
        "progression": "Scramble depth increases from 3-move solves to full scrambles.",
        "ui": "Crisp 3D cube with highlighted active slice and move timer."
    },
    {
        "orig": "Angry Birds: Once Upon a Slingshot",
        "alt": "Fling Flock",
        "category": "Puzzle & Brain Games",
        "rating": "Normal",
        "players": "1-2P",
        "summary": "Physics destruction puzzle using two-handed grab-and-pull slingshot gestures and mid-air claps for special bird powers.",
        "landmarks": "Both Wrists (15, 16) distance/angle for slingshot pull; Wrist-to-Wrist clap detection mid-flight.",
        "mechanics": "Bring hands together to grab pouch, pull apart to aim trajectory line, snap hands apart/open to fire. Clapping while bird is airborne triggers split/dash/bomb ability.",
        "modes": "30 Destruction Stages, 2P Turn-Based Score Battle.",
        "progression": "Wood, glass, and stone towers with TNT and moving platforms.",
        "ui": "3D destructible physics towers, dotted aim arc, 3-star rating screen."
    },

    # Fitness, Rhythm & Dance (6)
    {
        "orig": "BoxFlow Fitness",
        "alt": "Jab & Weave",
        "category": "Fitness, Rhythm & Dance",
        "rating": "Normal",
        "players": "1P",
        "summary": "Cardio shadowboxing workout throwing jabs, crosses, hooks, and uppercuts while bobbing and weaving under bars.",
        "landmarks": "Wrists (15, 16), Elbows (13, 14), Head (0), Shoulders (11, 12).",
        "mechanics": "Incoming targets approach on beat: Straight pads (jab/cross), angled side pads (hooks), low upward pads (uppercuts), and red overhead bars (squat/slip). Measures punch velocity for power bonus.",
        "modes": "3-Min Cardio Round, 15-Min HIIT Session, Endless Flow.",
        "progression": "Faster combo chains and higher punch density.",
        "ui": "Neon gym tunnel, estimated calories burned, combo streak, heart-pumping beat."
    },
    {
        "orig": "Family Fitness Challenge",
        "alt": "Living Room Fit",
        "category": "Fitness, Rhythm & Dance",
        "rating": "Normal",
        "players": "1-2P",
        "summary": "Guided bodyweight exercise party game counting squats, jumping jacks, lunges, and high-knees with family scoring.",
        "landmarks": "Full-body Pose: Knee angles (squats/lunges), Wrist-above-head + Ankle-spread (jumping jacks).",
        "mechanics": "State-machine rep counters with hysteresis thresholds (e.g., Squat: Hip Y drops below Knee Y -> returns to standing = 1 rep). Awards points for form depth and consistency.",
        "modes": "5-Min Family Circuit, Squat Off (2P), Custom Workout.",
        "progression": "Longer intervals and higher rep targets.",
        "ui": "Animated coach avatar, live rep counter, form-check green/yellow rings."
    },
    {
        "orig": "NexGym",
        "alt": "PoseCoach AI",
        "category": "Fitness, Rhythm & Dance",
        "rating": "Normal",
        "players": "1P",
        "summary": "Structured personal workout tracker with real-time rep counting, joint-angle form feedback, and multi-week programs.",
        "landmarks": "Full 33-landmark Pose with joint angle calculations (Knee, Hip, Elbow, Shoulder).",
        "mechanics": "Real-time angle heuristics give audio/visual form cues ('Go lower on squat', 'Keep back straight'). Logs workout history, total reps, and streaks locally.",
        "modes": "Strength, Cardio, Mobility, 4-Week Guided Plans.",
        "progression": "Progressive overload (more sets/reps each week).",
        "ui": "Clean fitness dashboard, skeleton overlay with angle arcs, rest timer."
    },
    {
        "orig": "Training Ground",
        "alt": "Agility Pro",
        "category": "Fitness, Rhythm & Dance",
        "rating": "Normal",
        "players": "1P",
        "summary": "Youth athletic agility, footwork, and reaction drills using AR floor markers and split-second timing.",
        "landmarks": "Ankles (27, 28), Knees (25, 26), Hip center (23-24), Wrists (15, 16).",
        "mechanics": "40+ sports drills: Lateral shuttle touches, quick-feet ladder steps, reaction color sprints, and single-leg balance holds. Scores reaction time in milliseconds.",
        "modes": "Soccer Agility, Basketball Footwork, Reaction Combine.",
        "progression": "Faster stimulus cues and stricter balance tolerances.",
        "ui": "AR floor cones/ladders, millisecond reaction timer, athlete grade (A-F)."
    },
    {
        "orig": "Barbie Dance Party",
        "alt": "Groove Spotlight",
        "category": "Fitness, Rhythm & Dance",
        "rating": "Hard",
        "players": "1-2P",
        "summary": "Follow-the-leader dance choreography game scoring full-body pose similarity against on-screen dancers.",
        "landmarks": "Full-body Pose normalized limb vectors compared against pre-recorded reference animation keyframes.",
        "mechanics": "Every beat, compute cosine similarity + velocity match between player skeleton and reference dancer. Awards OK / Good / Super / Perfect per move.",
        "modes": "Solo Dance, 2P Duet, Party Playlist.",
        "progression": "Easy, Medium, and Pro choreography tracks.",
        "ui": "Upcoming move pictograms along bottom, star meter, glowing stage lights."
    },
    {
        "orig": "Zumba Fitness Party",
        "alt": "Rhythm Sweat",
        "category": "Fitness, Rhythm & Dance",
        "rating": "Hard",
        "players": "1-2P",
        "summary": "High-energy dance fitness routines tracking full-body rhythm, hip/arm movement intensity, and continuous cardio flow.",
        "landmarks": "Full-body Pose velocity magnitude + upper/lower body rhythm sync.",
        "mechanics": "Combines pose-matching with continuous kinetic energy tracking so players are rewarded for keeping intensity high even if a step is slightly imperfect.",
        "modes": "Quick 15-Min Class, 30-Min Sweat, Single Song.",
        "progression": "Low, Medium, and High-Intensity routines.",
        "ui": "Instructor video/3D avatar, cardio intensity meter, calorie estimate."
    },

    # Kids, Preschool & Licensed IP (11)
    {
        "orig": "Sesame Street's Elmo Says",
        "alt": "Sunny Says",
        "category": "Kids, Preschool & Licensed IP",
        "rating": "Easy",
        "players": "1-2P",
        "summary": "Preschool Simon Says game detecting simple poses like raising hands, touching head, freezing, and jumping.",
        "landmarks": "Wrists (15, 16), Head (0), Hip Y (jump/freeze velocity).",
        "mechanics": "Friendly voice prompt + visual icon ('Touch your head!', 'Freeze like a statue!'). Very forgiving thresholds for young kids.",
        "modes": "Guided Play, Freeze Dance.",
        "progression": "Gentle speed-up with celebratory praise on every success.",
        "ui": "Large friendly character, big colorful stars, zero fail states."
    },
    {
        "orig": "Sesame Street's Move & Groove with Grover",
        "alt": "Wiggle & Giggle",
        "category": "Kids, Preschool & Licensed IP",
        "rating": "Easy",
        "players": "1-2P",
        "summary": "Simple guided wiggles, claps, and joyful movement prompts designed for toddlers.",
        "landmarks": "Overall body motion energy + Wrist claps.",
        "mechanics": "Any enthusiastic wiggling or clapping fills a rainbow meter and triggers silly animations and musical instruments.",
        "modes": "Play Along Songs, Free Wiggle.",
        "progression": "N/A (Toddler-friendly positive reinforcement).",
        "ui": "Bright pastel visuals, musical notes bursting from hands."
    },
    {
        "orig": "Sesame Street's Elmo & Abby's Magical Letter Hunt",
        "alt": "Sky Alphabet",
        "category": "Kids, Preschool & Licensed IP",
        "rating": "Easy",
        "players": "1-2P",
        "summary": "Flap arms to fly through the sky and touch floating letter clouds to spell simple words.",
        "landmarks": "Wrists (15, 16) flapping Y-motion (altitude) + Torso X (steering).",
        "mechanics": "Flapping lifts character up; gliding floats down. Colliding with the spoken target letter cloud pops it with phonics audio.",
        "modes": "A-Z Letter Hunt, 3-Letter Word Builder.",
        "progression": "Single letters -> simple CVC words (CAT, DOG, SUN).",
        "ui": "Fluffy cloud sky, phonics voiceover, rainbow trail."
    },
    {
        "orig": "Sesame Street's Cookie Monster's Cookie Factory",
        "alt": "Bakery Sort",
        "category": "Kids, Preschool & Licensed IP",
        "rating": "Easy",
        "players": "1-2P",
        "summary": "Catch and sort falling bakery ingredients into mixing bowls using simple physical reaching and sorting motions.",
        "landmarks": "Wrists (15, 16) as 2D catchers.",
        "mechanics": "Ingredients fall down conveyor chutes; catch requested items (e.g., chocolate chips, flour) and drop them into the matching colored bowl.",
        "modes": "Cookie Orders, Free Bake.",
        "progression": "Slightly faster conveyor belts and 2-ingredient recipes.",
        "ui": "Cartoon kitchen, happy munching SFX, giant cookie reward."
    },
    {
        "orig": "Peppa Pig: Jump & Giggle",
        "alt": "Puddle Hopper",
        "category": "Kids, Preschool & Licensed IP",
        "rating": "Easy",
        "players": "1-2P",
        "summary": "Vertical jump detection for splashing in muddy puddles plus simple wave and point preschool mini-games.",
        "landmarks": "Hip Y-velocity (jumping) + Wrists (15, 16) for waving/popping bubbles.",
        "mechanics": "Each jump creates a bigger mud splash with giggles and duck animations. Alternating mini-games include bubble popping and rainbow painting.",
        "modes": "Puddle Splash, Bubble Pop, Rainbow Wave.",
        "progression": "Gentle combo splashes.",
        "ui": "2D storybook art, bright splash particles, cheerful narration."
    },
    {
        "orig": "Dora: Star Explorer",
        "alt": "Jungle Star Seeker",
        "category": "Kids, Preschool & Licensed IP",
        "rating": "Easy",
        "players": "1-2P",
        "summary": "Interactive exploration game where kids reach, wave, jump, and point to catch stars and clear jungle paths.",
        "landmarks": "Wrists (15, 16) for reaching/waving; Hip Y for jumping.",
        "mechanics": "Guided adventure prompts: Reach high to grab stars, jump over logs, wave to clear vines. Optional bilingual vocabulary callouts.",
        "modes": "Jungle Trail, Star Catch.",
        "progression": "3-step mini-adventures ending in a celebration dance.",
        "ui": "Vibrant jungle backdrop, star backpack counter."
    },
    {
        "orig": "Care Bears: Rainbow Ride",
        "alt": "Cloud Gliders",
        "category": "Kids, Preschool & Licensed IP",
        "rating": "Normal",
        "players": "1-2P",
        "summary": "Cheerful lane-based endless glider where players lean left/right and jump/duck to collect hearts on a rainbow track.",
        "landmarks": "Torso X (lane steering), Hip Y (jump/duck).",
        "mechanics": "Glide down a 3D rainbow slide, leaning to collect floating hearts and stars while hopping over grumpy storm clouds.",
        "modes": "Rainbow Run, 2P Co-op.",
        "progression": "Gentle speed-up and bonus cloud-bounce ramps.",
        "ui": "Sparkling rainbow track, heart meter, cheerful music."
    },
    {
        "orig": "Bluey: Bust-a-Move",
        "alt": "Backyard Playtime",
        "category": "Kids, Preschool & Licensed IP",
        "rating": "Normal",
        "players": "1-3P",
        "summary": "Collection of 5 playful family mini-games including Keepy Uppy balloon bouncing, Musical Statues, and virtual cooking.",
        "landmarks": "Wrists/Head (balloon bounce), Full-body velocity (Musical Statues freeze), Arm swings (Squash/Cooking).",
        "mechanics": "5 distinct playful modules: Keepy Uppy (floaty balloon physics), Musical Statues (freeze when music stops), Kitchen Toss, Backyard Squash, and Dance Mode.",
        "modes": "Play All 5, Pick a Game, 1-3P Family Play.",
        "progression": "Extra balloons and faster music pauses.",
        "ui": "Warm cartoon backyard aesthetic, playful sound effects."
    },
    {
        "orig": "Gabby's Dollhouse: A-meow-zing Moves",
        "alt": "Crafty Playhouse",
        "category": "Kids, Preschool & Licensed IP",
        "rating": "Normal",
        "players": "1-2P",
        "summary": "8 themed rooms, each offering a distinct simple motor-skill mini-game like baking, crafting, gardening, and dancing.",
        "landmarks": "Wrists (15, 16) for stirring/painting/catching; Full body for dance room.",
        "mechanics": "Hub-and-spoke room selector. Each room has a 60-second tactile gesture activity (stirring batter in circles, watering plants, matching music notes).",
        "modes": "Free Room Explore, Dollhouse Party.",
        "progression": "Collectible room stickers earned after each activity.",
        "ui": "Colorful dollhouse cross-section hub, sticker book."
    },
    {
        "orig": "Nickelodeon The Tiny Chef Show: Cooking with Fwends",
        "alt": "Mini Kitchen",
        "category": "Kids, Preschool & Licensed IP",
        "rating": "Normal",
        "players": "1-2P",
        "summary": "Cozy cooking gesture game where players chop, stir, pour, and toss ingredients to complete whimsical recipes.",
        "landmarks": "Wrists (15, 16) vertical chop, circular stir, tilt pour, upward toss.",
        "mechanics": "Step-by-step recipe state machine: Chop veggies (rhythmic vertical wrist motion) -> Stir pot (circular wrist path) -> Flip/Toss (upward flick).",
        "modes": "Recipe Book (10 dishes), 2P Sous-Chef Co-op.",
        "progression": "More recipe steps and tighter timing for 3-star dishes.",
        "ui": "Cozy stop-motion-inspired kitchen, step progress icons."
    },
    {
        "orig": "NexPets: Puppies",
        "alt": "AR Puppies",
        "category": "Kids, Preschool & Licensed IP",
        "rating": "Hard",
        "players": "1-2P",
        "summary": "Virtual pet simulator where players crouch and reach to pet, wash, feed, and throw toys for reactive 3D puppies.",
        "landmarks": "Wrists (15, 16) for petting/washing/throwing; Hip Y crouch to interact at floor level.",
        "mechanics": "3D pet AI with needs (Happiness, Cleanliness, Hunger). Moving hand over puppy's head triggers petting purrs/hearts; circular scrubbing washes bubbles; throwing motion launches fetch ball.",
        "modes": "Pet Care Sandbox, Fetch Mini-Game.",
        "progression": "Unlockable toys, collars, and puppy tricks.",
        "ui": "AR living room overlay, pet mood bubbles, heart meter."
    }
]

out_dir = "game_specs"
os.makedirs(out_dir, exist_ok=True)

def slugify(text):
    text = text.lower()
    text = re.sub(r"[^a-z0-9]+", "_", text).strip("_")
    return text

file_list = []
for idx, g in enumerate(games, 1):
    fname = f"{idx:02d}_{slugify(g['alt'])}.md"
    fpath = os.path.join(out_dir, fname)
    content = f"""# {g['alt']}
**Reference Inspiration:** {g['orig']}  
**Category:** {g['category']}  
**Build Difficulty:** {g['rating']}  
**Players:** {g['players']}  

---

## 1. Overview & Core Loop
{g['summary']}

## 2. Body-Tracking & MediaPipe Specifications
* **Primary Landmarks:** {g['landmarks']}
* **Coordinate Space:** Mirrored 2D normalized screen coordinates `(x, y in [0, 1])` with Screen-Height (`SH`) relative physics units.
* **Filtering:** Apply a **One-Euro Filter** to raw landmarks before computing velocities or angles to eliminate camera jitter while preserving fast-movement responsiveness.

## 3. Core Mechanics & Physics
{g['mechanics']}

## 4. Game Modes
{g['modes']}

## 5. Difficulty Progression
{g['progression']}

## 6. UI / HUD & Game Feel
{g['ui']}
* **Menu Navigation:** Hands-free dwell-to-select (hover wrist over UI button for `1.2s` with radial fill ring).
* **Calibration:** 3-second framing check ensuring required landmarks are detected with confidence `> 0.7`.

## 7. Technical Stack & Performance Targets
* **Engine:** Unity (C# + `MediaPipeUnityPlugin`) or Godot 4 (GDScript/C# + ONNX/MediaPipe).
* **Threading:** Game/Physics loop locked at `60 FPS`; Camera + Pose Inference decoupled on an asynchronous background thread at `30 FPS` (`256x256` or `320x240` input).
* **Target Latency:** `< 50ms` from physical movement to on-screen response.
"""
    with open(fpath, "w", encoding="utf-8") as f:
        f.write(content)
    file_list.append(fpath)

zip_name = "nex_playground_66_game_specs.zip"
with zipfile.ZipFile(zip_name, "w", zipfile.ZIP_DEFLATED) as zf:
    for fpath in file_list:
        zf.write(fpath, arcname=os.path.basename(fpath))

print(f"Generated {len(file_list)} markdown files and exported to {zip_name}")