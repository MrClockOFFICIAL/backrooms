# The doors' sounds: sources and numbers

**No recording is used anywhere in them, from any library or any game.** Every one is worked out by `tools/make_door_sounds.py` from what would make it: a panel's own plate modes, each bolt a blow of its own, gear teeth meeting, rollers over rail joints, chain over sprockets, oil through a valve, a gasket letting go. Then it's put in a room (`tools/acoustics/room.py`): a concrete passage, or a hall for the big ones. So there's no licence to list.

**None of it has been heard by ear.** `tools/acoustics/check_doors.py` measures it (clipping, pure tones, takes too alike, loops that come round, dead silence, far ones that keep their highs). To hear it: `/backrooms audio room` builds a hall with the smallest and biggest door of each style; `/backrooms audio test doors_bolted` (and so on, or `doors_all`) plays them one after another.

Shared by all: a gear motor's 17 teeth (21 on the chevron) against a wheel of 37 (45), so about 1 : 2.2 at the last pair; mains hum at 120 Hz; a rail joint every 55 cm of travel; bolts at the angles and times the animation has them; a warning beep every 0.7 s on doors four wide or four high.

## Facility (2 × 2)

![facility](doors/facility.png)

A light steel leaf with foam in it, on rubber. The seal makes the blow long and soft, so there's hardly any ring.

* **Leaf:** 1 × 2 m, 37.5 cm thick, skins of 4 mm, filling 70 kg/m²: about 266 kg. Lowest bending modes 168, 269, 437, 572 Hz; loss factor 0.075 (its skin 0.05).
* **Drive:** gear motor, 520 teeth a second at full speed; opens in 1.4 s.
* **Room:** a passage; carries 24 blocks.
* **Measured (its slam, mean of ten takes):** 1.00 s long, middle of its spectrum 169 Hz, loudest 50 ms -12.8 dB below full scale.

## Bolted (3 × 3)

![bolted](doors/bolted.png)

Two leaves of ribbed plate with bare edges. They never meet at quite the same moment (4 to 13 ms apart), and the bolts and guards on them rattle after.

* **Leaf:** 1.5 × 3 m, 62.5 cm thick, skins of 6 mm, filling 60 kg/m²: about 694 kg. Lowest bending modes 142, 226, 368, 481 Hz; loss factor 0.028 (its skin 0.012).
* **Drive:** gear motor, 398 teeth a second at full speed; opens in 2.0 s.
* **Room:** a hall and a passage; carries 34 blocks.
* **Measured (its slam, mean of ten takes):** 1.59 s long, middle of its spectrum 157 Hz, loudest 50 ms -11.1 dB below full scale.

## Chevron (3 × 3)

![chevron](doors/chevron.png)

Two leaves with a zigzag edge: one side of the teeth meets, and 28 to 46 ms later the other.

* **Leaf:** 1.5 × 3 m, 50.0 cm thick, skins of 5 mm, filling 60 kg/m²: about 623 kg. Lowest bending modes 109, 175, 284, 371 Hz; loss factor 0.04 (its skin 0.02).
* **Drive:** gear motor, 398 teeth a second at full speed; opens in 2.0 s.
* **Room:** a hall and a passage; carries 34 blocks.
* **Measured (its slam, mean of ten takes):** 1.57 s long, middle of its spectrum 159 Hz, loudest 50 ms -10.4 dB below full scale.

## Bulkhead (4 × 4)

![bulkhead](doors/bulkhead.png)

Hydraulic. Its outside pipes ring on after the slam (a bar's modes: 1, 2.76, 5.4, 8.9 times 210 to 330 Hz).

* **Leaf:** 2 × 4 m, 69.0 cm thick, skins of 8 mm, filling 90 kg/m²: about 1,725 kg. Lowest bending modes 86, 137, 223, 292 Hz; loss factor 0.022 (its skin 0.01).
* **Drive:** a nine-piston oil pump, 310 strokes a second at full flow; opens in 3.2 s.
* **Room:** a hall and a passage; carries 48 blocks.
* **Measured (its slam, mean of ten takes):** 2.36 s long, middle of its spectrum 121 Hz, loudest 50 ms -8.7 dB below full scale.

## Blast (3 × 3)

![blast](doors/blast.png)

Filled with concrete, so it's dead: a long blow, the ground giving twice, nearly no ring and nothing loose.

* **Leaf:** 1.5 × 3 m, 50.0 cm thick, skins of 12 mm, filling 620 kg/m²: about 3,638 kg. Lowest bending modes 70, 112, 182, 238 Hz; loss factor 0.11 (its skin 0.07).
* **Drive:** gear motor, 398 teeth a second at full speed; opens in 2.0 s.
* **Room:** a hall and a passage; carries 34 blocks.
* **Measured (its slam, mean of ten takes):** 1.57 s long, middle of its spectrum 127 Hz, loudest 50 ms -10.4 dB below full scale.

## Vault (4 × 4)

![vault](doors/vault.png)

One round slab that rolls: weight on a track, then into its seat, and its clamps.

* **Leaf:** 4 × 4 m, 62.5 cm thick, skins of 14 mm, filling 700 kg/m²: about 14,717 kg. Lowest bending modes 20, 50, 50, 80 Hz; loss factor 0.06 (its skin 0.03).
* **Drive:** gear motor, 329 teeth a second at full speed; opens in 3.2 s.
* **Room:** a hall and a passage; carries 48 blocks.
* **Measured (its slam, mean of ten takes):** 2.31 s long, middle of its spectrum 103 Hz, loudest 50 ms -8.4 dB below full scale.
