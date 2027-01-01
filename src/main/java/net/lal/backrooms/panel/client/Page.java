package net.lal.backrooms.panel.client;

import net.lal.backrooms.panel.Rank;

/** One of the panel's tabs. */
public abstract class Page {
    public final String id, title, icon;
    /** Who gets to see it. (The server checks what's asked for all the same.) */
    public final Rank rank;
    protected PanelScreen p;

    protected Page(String id, String title, String icon, Rank rank) { this.id = id; this.title = title; this.icon = icon; this.rank = rank; }

    /** It's just been turned to. */
    public void open() {}

    /** Something else has. */
    public void close() {}

    /** Twenty times a second, while it's the one being looked at. */
    public void tick() {}

    /** In the space beside the bar and under the top. */
    public abstract void draw(Ui u, int x, int y, int w, int h);

    /** A search result of a kind it knows about has been picked; true if it was one. */
    public boolean show(String kind, String id) { return false; }

    /** The mouse button has been let go. */
    public void letGo() {}

    public boolean key(int key) { return false; }
}
