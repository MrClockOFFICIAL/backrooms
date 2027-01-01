"""The achievements: their data (data/backrooms/advancement), their names in en_us.json, and the tab's background;
the sheet of paper they come up on, and its rustle; and the look of a paper that has been in the water.
python3 tools/make_achievements.py
A new one is a line here, and (unless the mod's code already says when it happens) one Feats.fire(...) where it does.
id | title | parent | marks | icon | criterion | description
marks: c challenge, h hidden until earned (its place or creature is a secret, or it would spoil itself), g goal
criterion: feat what [at least]; or drink/eat item; effect id; recipe id; paper title"""
import json, os, glob, re, math, subprocess
import numpy as np
from PIL import Image
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources/")
RAW = """
root|Wrong Turn|-||level0_wallpaper|entered_level level0|Noclip into Level 0.
humming|Humming|root||level0_light|counted level0_ticks 12000|Listen to the lights for ten minutes.
mono_yellow|Mono-Yellow|humming||level0_carpet|counted level0_walked 1000|Walk 1,000 blocks in Level 0. It's still yellow.
lost_count|Lost Count|mono_yellow|c|minecraft:compass|counted level0_walked_visit 10000|Walk 10,000 blocks of Level 0 in one go. You haven't been here before. You might have.
still_here|Still Here|humming||l1_clock|counted visit_ticks 24000|Last a whole day in the backrooms, going by a clock that isn't.
upstairs|Upstairs|root||level0_carpet_stairs|reached_place upstairs|Reach an upper floor. It's the same up here.
top_of_the_stairs|Top of the Stairs|upstairs||level0_metal_ladder|reached_place upstairs_top|Reach the highest upper floor, and find out what's above it. Nothing is.
office_hours|Office Hours|upstairs||level0_office_chair|entered_level offices|Find the Office Floors. Everyone has just left, or is about to arrive.
downstairs|Downstairs|off_air|h|basement_iron_door|reached_place basement|Go below what was already below.
mind_the_water|Mind the Water|off_air|h|minecraft:water_bucket|reached_place water_damage|Stand in the water at the bottom. It's coming from somewhere.
lights_out|Lights Out|humming||light_switch|happened lights_out|Turn the lights off yourself, and stay there for a minute.
best_before|Best Before|root||can_beans|interacted supply_shelf|Take something off a Level 0 shelf.
gone_off|Gone Off|best_before||bad_can_soup|interacted gone_off|Eat food that has gone off. It said so on the tin.
stockroom|Stockroom|best_before||supply_shelf|reached_place stockroom|Find one of the big stockrooms. Somebody keeps it stocked.
every_size|Every Size|best_before||supply_box_large|completed box_sizes|Open a supply box of every size there is.
closing_time|Closing Time|root||es_sign_hanging|happened closing_time|Be in the shop at The End Is Near when its countdown reaches zero.
between_the_shelves|Read Between the Shelves|closing_time|h|es_shelf_wrong|noclipped shelf|Go into the shelf that isn't one.
you_got_out|You got out.|root|hg|minecraft:iron_door|used_exit real|Find the way out.
fooled_you|Fooled You|root|h|l1_exit_sign_left|used_exit fake|Go through an exit that wasn't.
fool_me_twice|Fool Me Twice|fooled_you|h|l1_exit_sign_right|used_exit fake 5|Go through five of them.
untouchable|Untouchable|you_got_out|c|minecraft:totem_of_undying|used_exit untouched|Get out of the backrooms without having died in them once.
speedrun|Speedrun|you_got_out|c|minecraft:clock|used_exit quick|Get out within half an hour of coming in.
back_again|Back Again|you_got_out||level0_wallpaper_door_frame|happened back_again|Come back, after all that.
park_anywhere|Park Anywhere|root||l1_pillar|entered_level level1|Reach the Parking Lot. There's plenty of room.
top_floor_parking|Floor A|park_anywhere||hall_letter|reached_place floor_a|Reach the Parking Lot's top floor. There's no roof to come out on.
keep_looking|Pick One and Keep Looking|park_anywhere||minecraft:spyglass|counted landmark_blocks 200|Cross 200 blocks of the Halls without losing sight of a landmark.
behind_you|Behind You|park_anywhere||hall_crate|happened crate_came|Find a crate that wasn't there a moment ago.
look_before_you_reach|Look Before You Reach|behind_you||glass_shards|interacted crate_looked|Look into a crate before putting your hand in it, and be glad.
didnt_see_that|Didn't See That|behind_you|h|l1_crate|happened crate_gone|Come back to a crate you've opened. There's no crate.
push_bar|Push Bar|park_anywhere||hall_push_door|reached_place corridors|Enter the Corridors. The door says push.
safe_room|Safe Room|push_bar||hall_folding_chair|counted corridor_ticks 12000|Stay a night's length in the Corridors. Nothing came. That's what's bothering you.
green_thumb|Green Thumb|park_anywhere|h|minecraft:vine|happened green_thumb|Start putting out leaves, and think better of it.
follow_the_cloth|Follow the Cloth|park_anywhere||hall_cloth|happened followed_the_cloth|Follow the cloths tied to the pillars to where the people are.
escort|Escort|follow_the_cloth||l94_lantern|happened escorted|Be walked in by a patrol. They don't ask where you've been.
fair_trade|Fair Trade|follow_the_cloth||minecraft:emerald|traded settlement|Trade at a settlement.
patched_up|Patched Up|follow_the_cloth||bandage|interacted medic|Have the medics see to you.
odd_jobs|Odd Jobs|follow_the_cloth||duct_tape|happened job_done|Do a job for a settlement.
bunk_mate|Bunk Mate|follow_the_cloth||hall_bunk|happened bunk|Sleep in a settlement's bunk. It's still warm.
all_three|All Three|follow_the_cloth|c|minecraft:map|completed settlements|Find every settlement in the Parking Lot.
under_construction|Under Construction|park_anywhere||folded_road_cone|reached_place ouroboros|Enter the Ouroboros Sector. It was finished once.
overtime|Overtime|under_construction||l1_welder|counted overtime_ticks 6000|Spend five minutes in the Ouroboros Sector without a worker laying a hand on you.
three_hundred_years|Three Hundred Years|park_anywhere|h|l1_fabled_post|reached_place fabled|Find the part of the car park that's older than cars.
scrap_collector|Scrap Collector|park_anywhere||scrap_alloy|interacted car_stripped|Strip a dead car of all it has.
honk_honk|Honk Honk|scrap_collector||key_fob|happened smiler_lured|Let a dead car call a Smiler away from you.
heatstroke|Heatstroke|park_anywhere||l1_thermostat|event_survived heat|Live through a heat spike.
bad_idea|Bad Idea|park_anywhere||puddle_water|eat puddle_water|Drink from a puddle in a car park.
chlorine|Chlorine|root||pool_tile|entered_level poolrooms|Reach the poolrooms. Nobody's swimming.
deep_end|Deep End|chlorine||col_drain|reached_place pools_deepest|Reach the lowest floor of the poolrooms.
slide|Slide|chlorine||pr_slide_yellow|interacted slide|Go down a slide. There isn't a queue.
archive_on_waters|Archive On Waters|chlorine|c|rdd_document|completed wet_papers|And that was the last page, and the water closed over it, and it was read.
grist|Grist|root||fisher_mill_sacks|entered_level fisher_mill|Reach the Fisher Mill.
est_1911|Est. 1911|grist||minecraft:gold_ingot|happened brass_plate|Read the brass plate by the mill's main stair.
no_way_back|No Way Back|grist||fisher_mill_brick|noclipped wall|Walk into the mill through a hole torn in Level 0's wall. It isn't there from this side.
spark|Spark|grist||minecraft:coal|interacted mill_generator|Get the mill's old generator going.
power_to_the_floors|Power to the People|spark||l1_breaker_box|completed breakers|Have every milling floor running at once.
hands_off|Hands Off|spark||fisher_mill_roller_mill|happened machinery|Be hurt by a running machine. There was a sign.
up_the_tower|Up the Tower|grist||minecraft:ladder|happened up_the_tower|Climb the mill's stairs from the first floor to the tenth without giving up.
fifteen_floors|Fifteen Floors|up_the_tower||fisher_mill_gearbox|reached_place mill_top|Reach the mill's top floor.
man_lift|Going Up?|spark||minecraft:chain_command_block|interacted man_lift|Ride the man-lift. It doesn't stop for you.
down_the_chute|Down the Chute|grist||hall_sack|interacted chute|Go the way the sacks go.
foreman|Foreman|spark||col_cast_studio_mic|interacted microphone|Speak into the control room's microphone. All fifteen floors heard you.
weigh_in|Weigh In|grist||minecraft:heavy_weighted_pressure_plate|interacted truck_scale|Stand on the truck scale. You're lighter than a truck.
what_they_were_looking_for|What They Were Looking For|power_to_the_floors|h|mill_whistle|interacted hidden_chest|Find what the mill was built around.
the_den|The Den|grist||fisher_mill_momo_poster|reached_place den|Find where Momo lives.
home_sweet_home|Home Sweet Home|office_hours||l94_house_door|entered_level liminal_home|Go through the glowing door.
too_many_stairs|Too Many Stairs|home_sweet_home||minecraft:oak_stairs|counted flights 20|Climb twenty flights in a house.
front_door|Front Door|home_sweet_home|c|minecraft:dark_oak_door|used_exit front_door|Leave by the front door, like anyone would.
smile|= )|home_sweet_home||dream_balloon_yellow|entered_level level_fun|Come to the party =)
youre_invited|You're Invited|smile||lf_invitation|interacted invitation|Hand over an invitation with your own name on it.
party_pooper|Party Pooper|smile||lf_ticket|traded partypooper|Trade with the Partypooper.
ball_pit|Ball Pit|smile||l94_ball_pit|reached_place pit_bottom|Dive to the bottom of a ball pit. It has one.
rave_fuel|Rave Fuel|smile|h|lf_rave_fuel|eat lf_rave_fuel|Drink what was in the punch bowl.
partys_over|Party's Over|smile|c|minecraft:firework_rocket|event_survived party|Still be standing when the music stops.
sixty_four_bit|64-Bit|between_the_shelves||lattice_white_stairs|entered_level level_64bit|Reach the staircase.
one_step_at_a_time|One Step at a Time|sixty_four_bit||dream_white_stairs|staircase climbed 1000|Climb 1,000 steps. On foot.
same_stairs|Same Stairs|one_step_at_a_time|h|minecraft:quartz_stairs|staircase turns 1|Go once round the staircase, and arrive where you were. The number is different.
twenty_one|Twenty-One|one_step_at_a_time||minecraft:smooth_quartz_stairs|staircase turns 21|Go round the staircase twenty-one times.
leap_of_faith|Leap of Faith|twenty_one|c|minecraft:feather|staircase leapt|After twenty-one times round, jump down the middle, and wake up.
motion_picture|Motion Picture|root||l94_door|entered_level level94|Reach Motion.
glass_mountain|Glass Mountain|motion_picture||l94_castle_window|reached_place castle|Reach the castle.
long_live_the_king|Long Live the King|glass_mountain||animated_king_spawn_egg|happened trial_passed|Win the Animated King's game.
you_were_warned|You Were Warned|glass_mountain||minecraft:iron_block|happened warned|Be hit by a Robo-Man. It did say.
moth_to_a_flame|Moth to a Flame|motion_picture||minecraft:torch|survived_hunt deathmoth|Be bitten by a Deathmoth, and outlast it.
sweet_dreams|Sweet Dreams|motion_picture||dream_planks|entered_level dreamworld|Reach the Dreamworld.
dream_tourist|Dream Tourist|sweet_dreams|c|dream_poppy|completed dream_places|Find every one of the Dreamworld's rare places.
uneven_ground|Uneven Ground|root||potholes_gravel|entered_level potholes|Reach the Potholes. Watch where you put your feet.
dust_bowl|Dust Bowl|uneven_ground||minecraft:sand|event_survived dust_storm|Be out in the dust storm, and be there when it has gone.
pipe_dreams|Pipe Dreams|park_anywhere||hall_red_pipe|entered_level pipe_dreams|Follow the pipes out of the Parking Lot.
as_far_as_they_go|As Far As They Go|pipe_dreams||l1_valve|reached_place pipes_deepest|Reach the deepest part of Pipe Dreams. The pipes go on.
off_air|Off Air|root||cassette|entered_level studio|Find the Studio. They're still set up to record.
white_out|White Out|sweet_dreams|h|lattice_white|entered_level lattice|Go where there's nothing but the lines.
secret_level|Secret Level|root|h|lattice_black|happened secret_level|Find a level nobody has told you about.
all_secrets|All Secrets|secret_level|ch|lattice_mirror|completed secret_levels|Find every level nobody has told you about.
room_for_one_more|Room for One More|secret_level|h|col_exit_door|happened out_of_there|Leave, alive, a place that had already made room for you.
tourist|Tourist|root|c|minecraft:filled_map|completed levels|Visit every level there is.
ten_past|Ten Past|white_out|h|shielded_anomalous_alloy|entered_level clock|Break what was shielding it, and go through. You're late.
do_not_pass_go|Do Not Pass Go|ten_past|h|minecraft:iron_bars|arrested|Be arrested. They were very polite about it.
i_surrender|I Surrender|do_not_pass_go|h|minecraft:white_banner|surrendered|Get down, stay down, and be taken in.
trespasser|Trespasser|ten_past|h|minecraft:spectral_arrow|happened shot_at|Be shot at. The fence was there for a reason.
key_holder|Key Holder|ten_past|h|base_key|interacted base_chest|Take the key off a soldier, and open what it opens.
bunker|Bunker|ten_past|h|gate_lamp_3|reached_place bunker|Find what's under the Base.
the_shed|The Shed|ten_past|h|minecraft:oak_trapdoor|reached_place shed|Look in the garden shed.
somethings_off|Something's Off|ten_past|h|clock_crack|happened town_odd|See the town do something it shouldn't.
one_too_many|One Too Many|ten_past|h|clock_ring|event_survived thirteen|Live through an hour that isn't on any clock.
being_watched|Being Watched|root||momo_spawn_egg|momo seen|See Momo for the first time. It wasn't hers.
stare_down|Stare Down|being_watched||minecraft:ender_eye|momo stared_down|Look at her until she leaves.
close_call|Close Call|being_watched||minecraft:feather|survived_hunt momo|Be hunted by Momo, and still be here when she stops.
five_times_lucky|Five Times Lucky|close_call|c|minecraft:rabbit_foot|momo hunts 5|Survive five of her hunts in one visit to the backrooms.
teachers_pet|Teacher's Pet|being_watched|h|momo_note|momo gift|Pick up what she left for you.
dont_trust_it|Don't Trust It|being_watched|h|minecraft:tripwire_hook|momo trap|Pick up what she left for you. It wasn't a present.
new_message|New Message|being_watched|h|es_phone|momo text|Get a text from a number you didn't give yours to.
not_my_taste|Not My Taste|being_watched|h|blank_cassette|momo phonk|Play phonk near her. She has opinions.
babysitter|Babysitter|the_den|h|momoling_spawn_egg|happened momoling_angry|Take something of theirs, and have the little ones come after you.
it_heard_you|It Heard You|root||bacteria_spawn_egg|survived_hunt bacteria|Be hunted by the Bacteria, and lose it.
not_in_the_dark|Not In The Dark|park_anywhere||flashlight|happened smiler_beamed|Put a flashlight on a Smiler until there's only dark there.
it_watched_first|It Watched First|not_in_the_dark||smiler_spawn_egg|survived_hunt smiler|Have a Smiler come for you, and get away.
wall_decor|Wall Decor|secret_level|h|minecraft:painting|survived_hunt wallflower|Get away from something you'd taken for part of the wall.
above_you|Above You|root|h|level0_ceiling_tile|happened above_you|Look up, and see it looking down.
dont_blink|Don't Blink|off_air|h|minecraft:armor_stand|survived_hunt still_life|Get away from a dummy that moved.
break_free|Break Free|white_out|h|minecraft:lead|happened broke_free|Get out of its grip.
climbing_out|Climbing Out|grist||minecraft:slime_ball|happened climbing_out|Watch the Lifeform climb out of the blob.
scene_stealer|Scene Stealer|root||minecraft:skeleton_skull|jumpscared death|Be killed by something that wanted you to see it.
collect_them_all|Collect Them All|scene_stealer|c|minecraft:wither_skeleton_skull|completed killers|Be killed by everything that wants you to see it.
almond_water|Almond Water|root||almond_water|eat almond_water|Drink Almond Water. It's the only thing down here that's good for you.
on_empty|On Empty|almond_water||minecraft:glass_bottle|vital_changed on_empty|Go a minute with nothing left to drink, and then find something.
out_of_breath|Out of Breath|root||minecraft:leather_boots|vital_changed exhausted|Run until you can't.
losing_it|Losing It|root||minecraft:glass_pane|sanity_changed below_25|Let your sanity drop below 25.
hold_it_together|Hold It Together|losing_it||almond_milk|sanity_changed back_to_75|Come back from under 10 sanity to 75, in one life.
seeing_things|Seeing Things|losing_it|h|minecraft:ender_pearl|jumpscared low_sanity|See something that wasn't there. It saw you.
hydrolitis|Hydrolitis|bad_idea||minecraft:poisonous_potato|effect hydrolitis|Get Hydrolitis. It was the puddle.
arts_and_crafts|Arts and Crafts|scrap_collector||alloy_pipe|recipe alloy_pipe|Craft the Alloy Pipe.
pry_bar|Pry Bar|arts_and_crafts||crowbar|interacted locker_pried|Open a maintenance locker with a crowbar.
battery_life|Battery Life|root||battery|happened flashlight_flat|Run a flashlight until it's dead. You were still using it.
camp_out|Camp Out|root||sleeping_bag|happened camped|Make a camp and spend a night in it.
glow_up|Glow Up|not_in_the_dark||glow_stick|happened glow_in_blackout|Snap a glow stick in a blackout.
read_the_room|Read the Room|root||minecraft:paper|read_paper - 25|Read 25 papers. Somebody was here.
bookworm|Bookworm|read_the_room||minecraft:book|read_paper - 100|Read 100 papers. A lot of people were here.
union_member|Union Member|read_the_room||minecraft:paper|paper Union Notice|Read a union notice.
archivist|Archivist|bookworm|c|minecraft:bookshelf|completed papers|Read every paper there is. (/backrooms papers keeps count.)
tape_deck|Tape Deck|root||boombox|found_tape|Find a very rare tape.
mixtape|Mixtape|tape_deck|c|walkman|completed tapes|Find every very rare tape.
let_me_out|Let Me Out|root|h|minecraft:recovery_compass|happened let_me_out|Die within thirty seconds of coming in.
too_comfortable|Too Comfortable|still_here|h|home_red_armchair|counted ticks 720000|Spend ten hours in the backrooms, all told.
baylin|Baylin!|root|h|baylin_spawn_egg|happened baylin|Meet Baylin.
big_spender|Big Spender|baylin|h|minecraft:emerald_block|traded baylin 50|Spend 50 emeralds with Baylin.
nirvana|Nirvana|almond_water|h|bong|interacted bong|Sit down for a minute.
out_of_hand|Out of Hand|losing_it|h|minecraft:barrier|vital_changed all_gone|Have your sanity, your thirst and your stamina all run out at once.
"""
FEATS = {"entered_level", "reached_place", "noclipped", "used_exit", "read_paper", "found_tape", "survived_hunt", "jumpscared", "sanity_changed", "vital_changed", "momo", "staircase",
         "event_survived", "interacted", "traded", "arrested", "surrendered", "counted", "completed", "happened"}


def criterion(c):
    k, _, rest = c.partition(" ")
    if k == "eat": return {"trigger": "minecraft:consume_item", "conditions": {"item": {"items": "backrooms:" + rest}}}
    if k == "effect": return {"trigger": "minecraft:effects_changed", "conditions": {"effects": {"backrooms:" + rest: {}}}}
    if k == "recipe": return {"trigger": "minecraft:recipe_crafted", "conditions": {"recipes": "backrooms:" + rest}}
    if k == "paper": return {"trigger": "backrooms:read_paper", "conditions": {"what": rest}}
    assert k in FEATS, c
    a = rest.split()
    cond = {}
    if a and a[0] != "-": cond["what"] = a[0]
    if len(a) > 1: cond["at_least"] = int(a[1])
    return {"trigger": "backrooms:" + k, **({"conditions": cond} if cond else {})}


def first_wet():
    """The number of the first paper from the poolrooms: they're counted from 21, and only ever added to."""
    j = os.path.join(R, "../java/net/lal/backrooms/rdd/")
    consts = dict(re.findall(r'(?:String |, )(\w+) = "(\w+)"', open(j + "Lore.java").read()))
    places = re.findall(r'new (?:Lore\.)?Entry\(("?)(\w+)', open(j + "Lore.java").read() + open(j + "Stories.java").read())
    return 21 + [p if q else consts.get(p) for q, p in places].index("poolrooms")


def paper(size, seed, base=(226, 217, 190)):
    r = np.random.default_rng(seed)
    w, h = size
    fine, wide = r.normal(0, 3, (h, w)), np.asarray(Image.fromarray(r.normal(0, 40, (max(2, h // 8), max(2, w // 8)))).resize((w, h), Image.BICUBIC)) * .12
    return np.clip(np.array(base, float)[None, None] + (fine + wide)[..., None], 0, 255)


def toast():
    """The folded sheet: two creases where it was folded in three, a softer one across, worn edges."""
    w, h = 160, 32
    a, r = paper((w, h), 11), np.random.default_rng(12)
    for x in (54, 108): a[:, x - 1] *= .84; a[:, x] *= 1.05; a[:, x + 1] *= .95
    a[16] *= .955
    a[0] *= .8; a[-1] *= .72; a[:, 0] *= .8; a[:, -1] *= .72
    al = np.full((h, w), 255.)
    for x in range(w):
        if r.random() < .16: al[0, x] = 0
        if r.random() < .16: al[-1, x] = 0
    for y in range(h):
        if r.random() < .25: al[y, 0] = 0
        if r.random() < .25: al[y, -1] = 0
    Image.fromarray(np.dstack([np.clip(a, 0, 255), al]).astype("uint8"), "RGBA").save(R + "assets/backrooms/textures/gui/paper_toast.png")


def wet():
    """What the water did to a paper: over its page (224x184, with the edge), and to its picture in the hand."""
    r, (w, h) = np.random.default_rng(5), (224, 184)
    y, x = np.mgrid[0:h, 0:w].astype(float)
    out = np.zeros((h, w, 4))
    wob = lambda k: np.asarray(Image.fromarray(r.normal(0, 1, (k, k)).astype("float32")).resize((w, h), Image.BICUBIC))
    def stain(d, col, fill, line):                               # inside the edge it's tinted; at it, a darker line where it dried
        m = np.clip(-d / 2, 0, 1) * fill + np.exp(-(d / 1.3) ** 2) * line
        a = out[..., 3]; n = a + m * (1 - a)
        out[..., :3] = np.where(n[..., None] > 0, (out[..., :3] * a[..., None] + np.array(col) * (m * (1 - a))[..., None]) / np.maximum(n, 1e-6)[..., None], 0)
        out[..., 3] = n
    stain((h - 46 + wob(6) * 7) - y, (120, 112, 78), .16, .34)
    stain((h - 22 + wob(7) * 5) - y, (96, 104, 84), .14, .30)
    stain(np.hypot(x - 178, y - 40) - 34 + wob(8) * 4, (140, 122, 80), .12, .30)
    stain(np.hypot(x - 30, y - 96) - 20 + wob(9) * 3, (110, 120, 110), .10, .24)
    for k in range(26):                                          # speckles of mould, low down
        px, py = r.integers(4, w - 4), h - 4 - int(abs(r.normal(0, 16)))
        stain(np.hypot(x - px, y - py) - r.uniform(.3, 1.4), (52, 62, 48), .35, .1)
    out[..., 3] = np.clip(out[..., 3], 0, .6)
    Image.fromarray(np.dstack([out[..., :3], out[..., 3] * 255]).astype("uint8"), "RGBA").save(R + "assets/backrooms/textures/gui/wet_paper.png")
    i = np.array(Image.open(R + "assets/backrooms/textures/item/rdd_document.png").convert("RGBA")).astype(float)
    ink = (i[..., :3].sum(2) < 480) & (i[..., 3] > 0)
    n = i.copy()
    for yy in range(15, 0, -1):                                  # the ink has run down a pixel
        run = ink[yy - 1] & ~ink[yy] & (i[yy, :, 3] > 0)
        n[yy, run, :3] = n[yy, run, :3] * .62 + np.array([88, 104, 140]) * .38
    for yy in range(16):
        edge = 9.5 + math.sin(yy * 1.7)
        for xx in range(16):
            e = 9 + round(math.sin(xx * .9 + 1) * 1.4)
            if yy > e: n[yy, xx, :3] *= (.80, .82, .74)
            elif yy == e: n[yy, xx, :3] *= (.62, .60, .48)
    Image.fromarray(np.clip(n, 0, 255).astype("uint8"), "RGBA").save(R + "assets/backrooms/textures/item/rdd_document_wet.png")
    m = json.load(open(R + "assets/backrooms/models/item/rdd_document.json"))
    m["textures"]["layer0"] += "_wet"
    json.dump(m, open(R + "assets/backrooms/models/item/rdd_document_wet.json", "w"), indent=1)
    json.dump({"model": {"type": "minecraft:condition", "property": "backrooms:wet_paper", "on_true": {"type": "minecraft:model", "model": "backrooms:item/rdd_document_wet"},
               "on_false": {"type": "minecraft:model", "model": "backrooms:item/rdd_document"}}}, open(R + "assets/backrooms/items/rdd_document.json", "w"), indent=1)


def rustle():
    """A sheet being unfolded, close by and quiet: three short crackles, the last the longest."""
    sr, r = 44100, np.random.default_rng(3)
    s = np.zeros(int(sr * .75))
    for at, long, loud in ((.0, .13, .6), (.17, .14, .75), (.36, .26, .5)):
        n = int(long * sr)
        b = r.normal(0, 1, n) * np.sin(np.linspace(0, math.pi, n)) ** .7 * .22
        for k in range(int(70 * long / .13)): i = r.integers(0, n - 160); b[i:i + 160] += r.normal(0, 1, 160) * np.exp(-np.arange(160) / r.uniform(8, 45)) * r.uniform(.2, 1)
        f = np.fft.rfft(b); q = np.fft.rfftfreq(n, 1 / sr)
        b = np.fft.irfft(f * (1 / (1 + (900 / np.maximum(q, 1)) ** 4)) * (1 / (1 + (q / 7000) ** 4)), n)
        s[int(at * sr):int(at * sr) + n] += b * loud
    s = s / np.abs(s).max() * .5
    d = R + "assets/backrooms/sounds/item/"
    p = subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "s16le", "-ar", str(sr), "-ac", "1", "-i", "-", "-c:a", "libvorbis", "-q:a", "5", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", d + "paper_toast.ogg"], input=(s * 32767).astype("<i2").tobytes())
    assert p.returncode == 0
    f = R + "assets/backrooms/sounds.json"
    j = json.load(open(f))
    j["ui.paper_toast"] = {"sounds": [{"name": "backrooms:item/paper_toast", "volume": .5}]}
    json.dump(j, open(f, "w"), indent=1, ensure_ascii=False)


def rows():
    out = []
    for l in RAW.strip().splitlines():
        i, title, parent, marks, icon, crit, desc = l.split("|")
        out.append((i, title, parent, marks, icon, crit, desc))
    return out


BRANCHES = [("Level 0", "almond_water best_before camp_out closing_time humming upstairs battery_life read_the_room tape_deck tourist you_got_out"), ("The Office Floors, Liminal Home and Level Fun", "office_hours"),
            ("Under Level 0", "chlorine off_air"), ("The Parking Lot and Pipe Dreams", "park_anywhere"), ("The Fisher Mill", "grist"), ("The Potholes", "uneven_ground"),
            ("Motion and the Dreamworld", "motion_picture"), ("What hunts you", "being_watched it_heard_you scene_stealer"), ("Staying alive", "losing_it out_of_breath")]


def readme(rs):
    """The list in the README, below its spoiler line: only what can be seen in the game before it's earned."""
    by, kids = {r[0]: r for r in rs}, {}
    for r in rs: kids.setdefault(r[2], []).append(r[0])
    tops = {i for _, t in BRANCHES for i in t.split()}
    done = {"root"}

    def walk(i, out):
        done.add(i)
        if "h" not in by[i][3]: out.append(f"- **{by[i][1]}**{' *(challenge)*' if 'c' in by[i][3] else ''}: {by[i][6]}")
        for k in kids.get(i, []):
            if k not in tops: walk(k, out)
    text = ""
    for name, t in BRANCHES:
        out = []
        for i in t.split(): walk(i, out)
        text += f"**{name}**\n\n" + "\n".join(out) + "\n\n"
    left = [i for i in by if i not in done and "h" not in by[i][3]]
    assert not left, ("in no branch of the README's", left)
    s = open("README.md").read()
    a, b = "<!-- achievements: made by tools/make_achievements.py -->\n", "<!-- /achievements -->"
    if a in s: open("README.md", "w").write(s[:s.index(a) + len(a)] + "\n" + text + s[s.index(b):])


def tree(rs):
    """docs/achievements/tree.md: all of them, the hidden ones too (spoilers; not for players)."""
    kids = {}
    for r in rs: kids.setdefault(r[2], []).append(r)
    out = []

    def walk(r, pre, last):
        i, title, _, marks, _, crit, desc = r
        out.append(f"{pre}{'└─ ' if last else '├─ '}{title}{' 🟣' if 'c' in marks else ''}{' 👁' if 'h' in marks else ''}  `{i}`: {crit}")
        k = kids.get(i, [])
        for n, x in enumerate(k): walk(x, pre + ("   " if last else "│  "), n == len(k) - 1)
    walk(kids["-"][0], "", True)
    lines = "```\n" + "\n".join(out) + "\n```"
    open("docs/achievements/tree.md", "w").write(f"# The tree, as built\n\n**Spoilers.** Made by `tools/make_achievements.py`: {len(rs)} achievements, {sum('c' in r[3] for r in rs)} challenges 🟣, "
        f"{sum('h' in r[3] for r in rs)} hidden until earned 👁. After each one, its ID and what earns it.\n\n{lines}\n")


def main():
    rs, ids = rows(), set()
    every = {r[0] for r in rs}
    d = R + "data/backrooms/advancement/"
    os.makedirs(d, exist_ok=True)
    lang = json.load(open(R + "assets/backrooms/lang/en_us.json"))
    for k in [k for k in lang if k.startswith("advancements.backrooms.")]: del lang[k]
    lang["advancements.backrooms.tab"] = "The Backrooms"
    for i, title, parent, marks, icon, crit, desc in rs:
        assert i not in ids and (parent in every or parent == "-"), i
        ids.add(i)
        if ":" not in icon:
            assert os.path.exists(R + f"assets/backrooms/items/{icon}.json"), (i, icon)
            icon = "backrooms:" + icon
        if i == "archive_on_waters": more = {"components": {"backrooms:document": first_wet()}}
        else: more = {}
        t = f"advancements.backrooms.{i}."
        lang[t + "title"], lang[t + "description"] = title, desc
        show = {"icon": {"id": icon, **more}, "title": {"translate": t + "title"}, "description": {"translate": t + "description"},
                "frame": "challenge" if "c" in marks else "goal" if "g" in marks else "task", "show_toast": True, "announce_to_chat": True, "hidden": "h" in marks}
        if parent == "-": show["background"] = "backrooms:gui/advancements/backgrounds/level0"
        json.dump({**({} if parent == "-" else {"parent": "backrooms:" + parent}), "display": show, "criteria": {"got_out" if i == "you_got_out" else "done": criterion(crit)}},
                  open(d + i + ".json", "w"), indent=1, ensure_ascii=False)
    for f in glob.glob(d + "*.json"):
        if os.path.basename(f)[:-5] not in ids: os.remove(f)
    json.dump(lang, open(R + "assets/backrooms/lang/en_us.json", "w"), indent=1, ensure_ascii=False)
    # the tab's wallpaper: Level 0's own, with the lights off
    b = Image.open(R + "assets/backrooms/textures/block/level0_wallpaper.png").convert("RGB")
    b = b.crop((0, 0, b.width // 2, b.width // 2)).resize((64, 64), Image.LANCZOS)                 # (one pair of its strips: it repeats twice across a block)
    b = b.point(lambda v: int(v * .42))
    o = R + "assets/backrooms/textures/gui/advancements/backgrounds/"
    os.makedirs(o, exist_ok=True)
    b.save(o + "level0.png")
    toast()
    wet()
    rustle()
    readme(rs)
    tree(rs)
    print(len(rs), "achievements,", sum("c" in r[3] for r in rs), "challenges,", sum("h" in r[3] for r in rs), "hidden; background", b.size)


if __name__ == "__main__": main()
