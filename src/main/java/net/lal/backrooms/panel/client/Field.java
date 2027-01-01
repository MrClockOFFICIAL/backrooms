package net.lal.backrooms.panel.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.Minecraft;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

/** Somewhere to type. */
public final class Field {
    public String text = "";
    /** Whoever draws it may keep what it was before somebody started typing here. */
    String was;
    final String hint;
    final Runnable changed;
    private int at;
    private boolean all;

    public Field(String hint, Runnable changed) { this.hint = hint; this.changed = changed; }

    public void set(String s) { text = s; at = s.length(); all = false; }

    void draw(Ui u, PanelScreen p, String name, String icon, int x, int y, int w, int h) {
        boolean me = p.typing == this;
        u.edged(x, y, w, h, 10, Ui.CARD, me ? Ui.AC : u.over(x, y, w, h) ? Ui.DIM : Ui.LINE);
        int tx = x + 12;
        if (icon != null) { u.icon(icon, x + 10, y + h / 2 - 7, 14, Ui.DIM); tx = x + 32; }
        int ty = y + h / 2 - 7, room = x + w - 10 - tx;
        if (text.isEmpty()) u.text(u.cut(hint, room, "text", 13), tx, ty, Ui.DIM);
        int from = 0;
        while (from < at && u.width(text.substring(from, at), "text", 13) > room - 4) from++;                  // (what's typed stays in sight)
        u.clip(tx - 2, y, room + 4, h);
        if (all && me && !text.isEmpty()) u.rect(tx - 1, y + 5, Math.min(room, u.width(text, "text", 13)) + 2, h - 10, 0x60D9C35A);
        u.text(text.substring(from), tx, ty, Ui.TX);
        if (me && System.currentTimeMillis() / 500 % 2 == 0) u.rect(tx + u.width(text.substring(from, at), "text", 13), y + 7, 1, h - 14, Ui.AC);
        u.unclip();
        u.zone(name, x, y, w, h, () -> { p.typing = this; at = text.length(); all = false; });
    }

    private void put(String s) {
        if (all) { text = ""; at = 0; all = false; }
        s = s.replaceAll("\\p{Cntrl}", "");
        if (text.length() + s.length() > 200) return;
        text = text.substring(0, at) + s + text.substring(at);
        at += s.length();
        changed.run();
    }

    boolean typed(CharacterEvent e) {
        if (!e.isAllowedChatCharacter()) return false;
        put(e.codepointAsString());
        return true;
    }

    /** True if it was for this. */
    boolean key(KeyEvent e) {
        at = Math.min(at, text.length());
        boolean ctrl = e.hasControlDownWithQuirk();                                                         // (control, or a Mac's command)
        var kb = Minecraft.getInstance().keyboardHandler;
        switch (e.key()) {
            case InputConstants.KEY_BACKSPACE -> {
                if (all) { text = ""; at = 0; all = false; changed.run(); }
                else if (at > 0) { text = text.substring(0, at - 1) + text.substring(at); at--; changed.run(); }
            }
            case InputConstants.KEY_DELETE -> { if (at < text.length()) { text = text.substring(0, at) + text.substring(at + 1); changed.run(); } }
            case InputConstants.KEY_LEFT -> { at = Math.max(0, at - 1); all = false; }
            case InputConstants.KEY_RIGHT -> { at = Math.min(text.length(), at + 1); all = false; }
            case InputConstants.KEY_HOME -> { at = 0; all = false; }
            case InputConstants.KEY_END -> { at = text.length(); all = false; }
            case InputConstants.KEY_A -> { if (ctrl) { all = true; at = text.length(); } }
            case InputConstants.KEY_C -> { if (ctrl) kb.setClipboard(text); }
            case InputConstants.KEY_V -> { if (ctrl) put(kb.getClipboard()); }
            default -> { return !ctrl && (e.key() < InputConstants.KEY_F1 || e.key() > InputConstants.KEY_F12); }     // (letters: they come as characters)
        }
        return true;
    }
}
