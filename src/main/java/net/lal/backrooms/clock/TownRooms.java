package net.lal.backrooms.clock;

import java.util.HashMap;
import java.util.Map;

/**
 * What each kind of room in the clock town is like: the paper on its walls, its floor, and what stands in it (read by
 * {@link TownCanvas.Room#furnish}). Everybody's workplace is one of the {@code j:} and {@code d:} things here.
 */
final class TownRooms {
    private TownRooms() {}

    /** {@code papers} and {@code floors} are choices; {@code things} the furnishing list. */
    record Kind(String[] papers, String[] floors, String things) {}

    private static final Map<String, Kind> KINDS = new HashMap<>();

    private static void k(String name, String papers, String floors, String things) { KINDS.put(name, new Kind(papers.split(" "), floors.split(" "), things)); }

    static Kind of(String n) {
        Kind k = KINDS.get(n);
        if (k == null) throw new IllegalArgumentException("no room " + n);
        return k;
    }

    static {
        String pics = "h:lh_picture_1|lh_picture_2|lh_picture_3|lh_picture_family h:lh_picture_1|lh_picture_2|lh_picture_3? o:x";
        // ---- homes
        k("living", "paper_clocks paper_cogs paper_stripe plaster_green plaster_rose", "floorboards carpet_red carpet_green carpet_blue parquet",
                "w:lh_fireplace s:lh_sofa_green|lh_sofa_brown s:lh_armchair_green|lh_armchair_brown w:home_bookshelf|lh_china_cabinet t:home_octagonal_table:dream_chair:2 w:lh_plant|dream_pot_fern w:l94_radio s:lh_armchair_green? " + pics);
        k("poor", "plaster_cream wainscot plaster_green", "floorboards", "w:l94_stove t:home_octagonal_table:hall_folding_chair:2 w:home_barrel? s:home_waiting_chair w:lh_sink_oak w:l94_cupboard? o:x");
        k("kitchen", "plaster_cream white_tile plaster_blue", "check check_red lino_green", "w:lh_sink_oak|lh_sink_white w:lh_stove w:lh_fridge? w:lh_counter_oak|lh_counter_white*2 t:lh_table|home_dining_table:dream_chair:4 w:lh_china_cabinet? o:x");
        k("dining", "paper_stripe paper_cogs paper_night", "parquet carpet_red", "t:lh_table_set:lh_chair_carved:4 w:lh_china_cabinet w:lh_plant " + pics);
        k("bedroom", "paper_clocks paper_stripe plaster_blue plaster_rose", "carpet_blue carpet_green floorboards", "b:lh_bed_blue|lh_bed_pink w:lh_wardrobe w:lh_dresser w:l94_nightstand s:lh_armchair_green? " + pics);
        k("single", "plaster_blue plaster_green paper_cogs plaster_cream", "floorboards carpet_blue", "b:l94_bed w:home_wardrobe w:l94_nightstand w:dream_desk? " + pics);
        k("children", "paper_clocks paper_cogs plaster_rose", "carpet_green carpet_blue floorboards", "b:l94_bed*2 w:lh_doll_house? w:dream_cubby w:dream_globe? m:lf_ball_red? " + pics);
        k("attic", "wainscot plaster_cream", "floorboards", "b:l94_bed w:l94_nightstand w:l94_barrel? w:home_wicker_basket h:lh_picture_1? o:x");
        k("bath", "white_tile", "white_tile check", "w:lh_bathtub w:lh_toilet w:lh_vanity h:lh_towels");
        k("washroom", "white_tile", "white_tile", "w:of_toilet w:of_sink h:of_mirror?");
        k("bedsit", "paper_stripe plaster_green paper_cogs", "floorboards carpet_red", "b:l94_bed w:lh_sink_white w:lh_stove w:home_wardrobe t:home_octagonal_table:dream_chair:2 s:lh_armchair_brown " + pics);
        k("study", "paper_night wainscot", "carpet_green parquet", "d:of_desk_exec:of_chair_leather w:home_bookshelf*4 w:dream_globe s:lh_armchair_brown w:lh_plant " + pics);
        k("music", "paper_night paper_stripe", "parquet", "w:l94_piano m:studio_grand_piano? s:lh_sofa_green s:lh_armchair_green*2 w:home_bookshelf*2 w:lh_plant*2 " + pics);
        k("ballroom", "paper_night", "marble", "s:lh_sofa_brown*3 w:lh_plant*4 w:l94_piano j:butler:l94_preserves_shelf h:lh_picture_family*3 o:x");
        k("servants", "plaster_cream", "check", "w:lh_sink_oak*2 j:cook:lh_stove w:lh_counter_oak*4 w:lh_china_cabinet*2 t:lh_table:dream_chair:4 w:lh_fridge o:x");
        k("garage", "breeze plaster_cream", "concrete_floor", "w:lh_workbench w:lh_shelf_tools w:lh_boxes w:home_tyre*2 h:fisher_mill_tool_rack");
        k("empty", "plaster_white plaster_cream", "scaffold_boards concrete_floor", "w:es_box*2 w:of_box? w:hall_folding_chair?");
        k("back", "plaster_cream breeze", "concrete_floor floorboards", "w:lh_boxes*2 w:es_box*2 w:of_cleaning w:l94_barrel? w:fisher_mill_shelf*2 o:x");
        // ---- shops: the part the customers see
        k("bakery", "plaster_cream", "check_red", "w:lf_k_rack w:l94_preserves_shelf*2 h:of_menu_board o:x");
        k("bakehouse", "white_tile", "white_tile", "j:baker:lf_k_oven*2 w:lf_k_sink j:baker:lf_k_table m:lf_k_table w:hall_sack_stack*3 w:lf_k_rack*2 h:lf_k_pans o:x");
        k("diner", "plaster_rose paper_stripe", "check_red check", "t:of_cafe_table:lf_chair_wood:4*4 s:home_waiting_chair*2 h:of_menu_board h:lh_picture_1? w:lf_jukebox o:x");
        k("diner_kitchen", "white_tile", "white_tile", "j:cook:of_range*2 w:lf_k_sink w:lf_k_table*2 w:lf_k_fridge h:lf_k_pans h:lf_k_hooks o:x");
        k("grocer", "plaster_cream", "floorboards", "w:l94_preserves_shelf*5 w:home_barrel*3 m:es_table_books w:hall_sack_stack*2 w:hall_crate*3 o:x");
        k("hatter", "paper_stripe", "carpet_red", "w:l94_bookshelf*2 w:home_mannequin*2 w:l94_mirror m:es_display_tower? s:lh_armchair_green w:lh_plant o:x");
        k("tailor", "paper_cogs", "parquet", "w:studio_clothes_rail*3 w:home_mannequin*2 w:lh_mirror s:lh_armchair_brown o:x");
        k("books", "wainscot", "carpet_green", "w:home_bookshelf*7 m:es_table_books s:lh_armchair_green o:x");
        k("toys", "paper_cogs", "carpet_blue", "w:dream_cubby*4 w:lh_doll_house w:lf_rocking_horse w:lf_drum m:es_table_books? w:lf_ball_red o:x");
        k("flowers", "plaster_green", "flags", "w:dream_pot_blue*2 w:dream_pot_orange*2 w:dream_pot_white*2 w:dream_pot_violet*2 w:lh_plant*2 w:dream_pot_fern*2 o:x");
        k("sweets", "plaster_rose", "check", "w:l94_preserves_shelf*6 m:lf_k_cakes? w:home_barrel*2 o:x");
        k("chemist", "plaster_white", "white_tile", "w:l94_preserves_shelf*5 s:home_waiting_chair*2 h:of_medicine*2 w:of_scales o:x");
        k("barber", "white_tile", "check", "j:barber:lh_vanity*3 m:hall_barber_chair*2 s:home_waiting_chair*3 h:lh_towels*2 o:x");
        k("second_hand", "plaster_cream", "floorboards", "w:lh_china_cabinet w:home_wardrobe w:home_barrel w:l94_radio w:home_bookshelf w:lh_boxes*2 w:home_wicker_basket*2 m:home_octagonal_table o:x");
        k("pub", "wainscot", "floorboards", "t:home_octagonal_table:dream_chair:3*4 w:home_barrel*3 w:l94_piano? h:studio_dartboard s:of_bench*2 w:lh_fireplace o:x");
        k("shop_back", "plaster_cream breeze", "floorboards", "w:lh_boxes*2 w:es_box*3 w:fisher_mill_shelf*2 d:dream_desk:dream_chair o:x");
        k("bank", "wainscot", "marble", "s:of_bench*2 w:lh_plant*2 t:home_octagonal_table:lh_chair_carved:2 o:x");
        k("vault", "army_concrete", "iron", "w:home_safe*6 w:of_lateral*2");
        // ---- offices and the town's business
        k("lobby", "wainscot", "marble", "s:of_bench*2 w:lh_plant*2 o:x h:es_noticeboard");
        k("hall", "wainscot", "marble", "s:of_bench*2 w:lh_plant*2");
        k("office", "plaster_cream plaster_green", "parquet lino_green", "d:of_desk_papers:of_chair:clerk*2 w:of_files_a|of_files_b*2 w:of_shelf_1|of_shelf_2 w:of_plant h:studio_calendar? o:x");
        k("records", "plaster_cream", "lino_green", "j:clerk:of_files_a w:of_files_b*4 w:of_files_c*3 w:of_lateral*2 w:of_shelf_archive*4 o:x");
        k("waiting", "plaster_green", "lino_green", "s:home_waiting_chair*5 t:home_coffee_table:home_waiting_chair:2 w:of_plant h:es_noticeboard o:x");
        k("mayor", "paper_night", "carpet_red", "d:of_desk_exec:of_chair_leather:mayor w:home_bookshelf*3 s:lh_sofa_brown w:dream_globe w:hall_flag? h:lh_picture_family*2 w:lh_plant*2 o:x");
        k("council", "wainscot", "carpet_red", "t:of_board_table:lh_chair_carved:6 s:lh_armchair_brown*2 w:lh_plant*2 h:lh_picture_family*2 o:x");
        k("courtroom", "wainscot", "parquet", "o:x h:lh_picture_family");
        k("jury", "wainscot", "parquet", "t:of_board_table:lh_chair_carved:8 w:of_counter_coffee w:of_plant o:x");
        k("holding", "army_concrete", "concrete_floor", "s:of_bench w:of_toilet");
        k("squad", "plaster_blue", "lino_green", "d:of_desk_papers:of_chair:police*3 w:of_files_a*2 w:of_locker*3 h:of_corkboard_1 h:hall_big_map? w:of_counter_coffee o:x");
        k("lockers", "white_tile", "concrete_floor", "w:of_locker*8 s:of_bench*2");
        k("evidence", "breeze", "concrete_floor", "w:of_shelf_archive*6 j:police:of_files_d w:es_box*4 o:x");
        k("restroom", "white_tile", "white_tile", "w:of_toilet*3 w:of_sink*2 h:of_mirror*2");
        k("staff", "plaster_cream", "lino_green", "w:of_counter_sink w:of_counter_coffee w:of_fridge t:of_table_round:dream_chair:4 s:lh_sofa_brown h:es_noticeboard o:x");
        // ---- school, library
        k("class", "plaster_cream plaster_blue plaster_green", "floorboards lino_green", "");
        k("nursery", "paper_cogs", "carpet_blue", "t:of_table_round:lf_chair_red|lf_chair_blue:4*2 w:dream_cubby*4 w:lh_doll_house w:lf_rocking_horse j:teacher:l94_bookshelf m:lf_circle_mat? o:x");
        k("canteen", "white_tile", "check", "t:of_table:dream_chair:6*4 o:x");
        k("head", "wainscot", "carpet_green", "d:of_desk_exec:of_chair_leather:teacher w:home_bookshelf*3 w:of_files_a s:home_waiting_chair*2 o:x");
        k("gym", "plaster_white", "parquet", "w:of_weights w:of_bench*2 o:x");
        k("reading", "wainscot", "carpet_green parquet", "w:l94_bookshelf*8 t:of_table:lh_chair_carved:4*2 s:lh_armchair_brown*3 w:dream_globe w:lh_plant o:x");
        k("print", "plaster_cream", "concrete_floor", "j:librarian:of_press w:of_paper_rolls*2 w:of_shelf_archive*3 o:x");
        // ---- hospital
        k("ward", "plaster_white white_tile", "white_tile lino_green", "b:l94_bed*6 w:l94_nightstand*3 j:medic:of_medicine? j:medic:of_counter_sink w:of_trolley o:x");
        k("surgery", "white_tile", "white_tile", "m:of_exam_bed j:medic:lf_k_table j:medic:of_counter_sink w:of_trolley*2 h:of_medicine*2 o:x");
        k("exam", "plaster_white", "white_tile", "w:of_exam_bed d:dream_desk:of_chair:medic w:of_scales h:of_eye_chart h:of_medicine s:home_waiting_chair o:x");
        k("cogs", "white_tile", "white_tile", "j:medic:fisher_mill_workbench j:medic:lh_workbench w:town_parts_crate h:fisher_mill_tool_rack h:town_wall_gear*4 w:fisher_mill_gearbox m:of_exam_bed o:x");
        k("dispensary", "white_tile", "white_tile", "j:medic:l94_preserves_shelf w:l94_preserves_shelf*4 h:of_medicine*3 w:of_fridge o:x");
        // ---- work
        k("post_sort", "plaster_cream", "lino_green", "j:post:of_mail_slots*4 w:of_mail_trolley*2 w:hall_parcel*4 m:of_mail_trolley? o:x");
        k("exchange", "plaster_green", "lino_green", "j:post:of_exchange*3 j:post:of_switchboard*2 w:of_files_a o:x");
        k("engine_crew", "plaster_cream", "lino_green", "b:l94_bed*4 w:of_locker*4 t:of_table_round:dream_chair:4 o:x");
        k("watch_room", "plaster_cream", "lino_green", "d:of_desk_papers:of_chair:fire h:hall_big_map w:of_locker*3 w:of_counter_coffee h:es_noticeboard o:x");
        k("clock_bench", "plaster_cream", "floorboards", "j:clockmaker:fisher_mill_workbench*3 w:town_parts_crate*2 h:town_wall_gear*3 h:town_clock*3 w:fisher_mill_shelf*2 o:x");
        k("foreman", "plaster_cream", "floorboards", "d:of_desk_papers:of_chair:foreman w:of_files_a*2 h:es_noticeboard w:of_plant o:x");
        k("hotel_room", "paper_stripe paper_clocks paper_night", "carpet_red carpet_blue", "b:lh_bed_blue|lh_bed_pink w:lh_dresser s:lh_armchair_green w:l94_nightstand h:lh_picture_1 o:x");
        k("dressing", "plaster_rose", "floorboards", "j:actor:lh_vanity*2 w:studio_clothes_rail*2 s:lh_armchair_brown h:studio_mirror_bulbs o:x");
        // ---- the Base
        k("bunks", "army_concrete", "concrete_floor", "b:l94_bed*10 w:of_locker*6 t:hall_folding_table:hall_folding_chair:2 o:x");
        k("mess", "army_concrete", "concrete_floor", "t:hall_folding_table:hall_folding_chair:2*5 j:cook:of_range w:lf_k_sink o:x");
        k("ops", "army_concrete", "concrete_floor", "d:of_desk_papers:of_chair:soldier*2 h:hall_big_map w:of_files_a*3 j:soldier:of_switchboard w:l94_radio o:x");
        k("armoury", "army_concrete", "concrete_floor", "w:l94_weapon_rack*5 w:hall_crate*4 j:soldier:fisher_mill_workbench o:x");
        k("general", "wainscot", "carpet_green", "d:of_desk_exec:of_chair_leather:soldier w:home_bookshelf*2 h:hall_big_map s:lh_armchair_brown*2 w:home_safe o:x");
        k("stores", "army_concrete", "concrete_floor", "w:hall_crate*6 w:fisher_mill_shelf*4 m:hall_sack_stack*3 j:soldier:of_counter o:x");
    }

    /** Shops, by the sign over them: 0 to 11 as {@link TownBlocks#SIGNS}. */
    static final String[] SHOPS = {"bakery", "diner", "grocer", "hatter", "tailor", "books", "toys", "flowers", "sweets", "chemist", "barber", "pub"};
}
