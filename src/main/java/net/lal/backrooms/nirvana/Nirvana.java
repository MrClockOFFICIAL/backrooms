package net.lal.backrooms.nirvana;

/** Hemp, smoking and vaping: a clean-room rewrite (own code, own textures, own sounds) of what the author asked for. */
public final class Nirvana {
    public static void init() {
        NirvanaSounds.init();
        NirvanaEffects.init();
        NirvanaBlocks.init();
        NirvanaItems.init();
        NirvanaEntities.init();
        Tolerance.init();
    }

    private Nirvana() {}
}
