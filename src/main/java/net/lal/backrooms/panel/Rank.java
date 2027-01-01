package net.lal.backrooms.panel;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;

/** Who may do what in the panel. Worked out on the server, for every request, from how much of an operator somebody is ({@link PanelConfig}). */
public enum Rank {
    NONE, VIEWER, MODERATOR, ADMIN;

    private static final PermissionCheck[] LEVELS = {Commands.LEVEL_ALL, Commands.LEVEL_MODERATORS, Commands.LEVEL_GAMEMASTERS, Commands.LEVEL_ADMINS, Commands.LEVEL_OWNERS};

    public static Rank of(ServerPlayer p) { return of(p.createCommandSourceStack()); }

    public static Rank of(CommandSourceStack s) {
        PanelConfig c = PanelConfig.get();
        return has(s, c.adminLevel) ? ADMIN : has(s, c.moderatorLevel) ? MODERATOR : has(s, c.viewerLevel) ? VIEWER : NONE;
    }

    /** (Never less than 1: the panel isn't for everybody, whatever the file says.) */
    private static boolean has(CommandSourceStack s, int level) { return Commands.hasPermission(LEVELS[Math.clamp(level, 1, 4)]).test(s); }

    public boolean atLeast(Rank r) { return ordinal() >= r.ordinal(); }

    /** Whether secret levels, and which exits are real, are for them [ANSWER 31 Dec: not for viewers]. */
    public boolean secrets() { return atLeast(MODERATOR) || this == VIEWER && PanelConfig.get().viewersSeeSecrets; }
}
