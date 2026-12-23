#!/usr/bin/env python3
"""Turn a skin into a Still Life's outside the game, to look at.

    python3 tools/make_still_life.py SKIN.png OUT.png [seed] [how many]      (needs a JDK on the PATH or in JAVA_HOME)

There is one conversion, not two that have to be kept the same: this compiles the mod's own StillSkin and StillTraits (they use nothing of the game's) and
runs those. OUT.png is the skin itself, then one 256x384 texture for each seed, side by side, each with its face enlarged underneath.
"""
import os, subprocess, sys, tempfile

SRC = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../src/main/java/net/lal/backrooms/stilllife/")
MAIN = """
import java.awt.image.BufferedImage; import java.io.File; import javax.imageio.ImageIO; import net.lal.backrooms.stilllife.*;
public class Main { public static void main(String[] a) throws Exception {
  BufferedImage in = ImageIO.read(new File(a[0])); int w = in.getWidth(), h = in.getHeight(); long seed = Long.parseLong(a[2]); int n = Integer.parseInt(a[3]);
  StillSkin s = new StillSkin(in.getRGB(0, 0, w, h, null, 0, w), false);
  int K = StillSkin.K, W = StillSkin.W * K, H = StillSkin.H * K; BufferedImage o = new BufferedImage((n + 1) * (W + 8), H + W + 8, BufferedImage.TYPE_INT_ARGB); var g = o.createGraphics();
  g.drawImage(in, 0, 0, W, h * K, null); g.drawImage(in.getSubimage(8, 8, 8, 8), 0, H + 8, W, W, null);
  for (int i = 0; i < n; i++) { StillTraits t = StillTraits.of(seed + i, s.faceless, 1); BufferedImage b = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
    b.setRGB(0, 0, W, H, s.convert(t, 0.03), 0, W); int x = (i + 1) * (W + 8); g.drawImage(b, x, 0, null); g.drawImage(b.getSubimage(8 * K, 8 * K, 8 * K, 8 * K), x, H + 8, W, W, null); System.out.println((seed + i) + ": " + t.strong); }
  ImageIO.write(o, "png", new File(a[1])); } }
"""
if len(sys.argv) < 3:
    sys.exit(__doc__)
home = os.environ.get("JAVA_HOME")
exe = lambda n: os.path.join(home, "bin", n) if home else n
with tempfile.TemporaryDirectory() as d:
    open(os.path.join(d, "Main.java"), "w").write(MAIN)
    subprocess.check_call([exe("javac"), "-d", d, SRC + "StillSkin.java", SRC + "StillTraits.java", os.path.join(d, "Main.java")])
    subprocess.check_call([exe("java"), "-Djava.awt.headless=true", "-cp", d, "Main", sys.argv[1], sys.argv[2], *(sys.argv[3:5] + ["1", "4"][len(sys.argv) - 3:])])
