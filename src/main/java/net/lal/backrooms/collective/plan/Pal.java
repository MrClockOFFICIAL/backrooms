package net.lal.backrooms.collective.plan;

/** What a kind of space is lined with: its floor, its walls, its ceiling. */
public enum Pal {
    ROCK(Mat.CONCRETE, Mat.CONCRETE, Mat.CONCRETE),
    CORRIDOR(Mat.FLOOR, Mat.BOARD, Mat.CONCRETE), DARK(Mat.DARK, Mat.STAINED, Mat.DARK), STREET(Mat.SLABS, Mat.BOARD, Mat.BOARD), HALL(Mat.FLOOR, Mat.BOARD, Mat.CONCRETE),
    WARD(Mat.CHECKER, Mat.YELLOW, Mat.PLASTER), INSTITUTION(Mat.TILE, Mat.PLASTER, Mat.CEILING_TILE), TUNNEL(Mat.FLOOR, Mat.STAINED, Mat.DARK), CISTERN(Mat.DAMP, Mat.DAMP, Mat.CONCRETE),
    DAMP(Mat.FLOOR, Mat.STAINED, Mat.CONCRETE), SKY(Mat.SLABS, Mat.BOARD, Mat.CONCRETE), VOID(Mat.SLABS, Mat.BOARD, Mat.CONCRETE), WELL(Mat.SLABS, Mat.BOARD, Mat.CONCRETE), STAIR(Mat.FLOOR, Mat.BOARD, Mat.CONCRETE),
    COPY(Mat.CONCRETE, Mat.PRESSED, Mat.CONCRETE), HOME(Mat.CARPET_HOME, Mat.PAPER_HOME, Mat.CEILING_HOME), OFFICE(Mat.CARPET_OFFICE, Mat.PAPER_OFFICE, Mat.CEILING_TILE),
    FLATS(Mat.SLABS, Mat.DASH, Mat.CONCRETE), WORKS(Mat.FLOOR, Mat.STEEL, Mat.CONCRETE), ARCHIVE(Mat.TILE, Mat.PLASTER, Mat.CEILING_TILE), AUDITORIUM(Mat.RUNNER, Mat.SLATS, Mat.CONCRETE);

    final Mat floor, wall, ceil;

    Pal(Mat f, Mat w, Mat c) { floor = f; wall = w; ceil = c; }

    static final Pal[] ALL = values();
}
