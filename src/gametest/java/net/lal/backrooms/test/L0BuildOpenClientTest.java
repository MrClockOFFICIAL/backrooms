package net.lal.backrooms.test;

import net.lal.backrooms.level0.L0Style;

/** {@link L0BuildClientTest}, for the open style. */
public class L0BuildOpenClientTest extends L0BuildClientTest {
    @Override
    L0Style[] styles() { return new L0Style[]{L0Style.OPEN}; }
}
