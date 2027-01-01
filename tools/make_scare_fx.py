"""The jumpscares' picture effects: smearing outwards on a lunge (rush), sideways on a turn (whip), colours coming apart at the hit (fringe), five strengths of each;
the dark coming in from the edges (close), the film burning through (burn): twelve; seeing through slime (murk): five.
Writes post_effect/scare_<what>_<n>.json, which all use shaders/post/scare.fsh."""
import json, os
OUT = os.path.join(os.path.dirname(__file__), "../src/main/resources/assets/backrooms/post_effect/")


def f(n, v): return {"name": n, "type": "float", "value": v}


for i, what in enumerate(("rush", "whip", "fringe", "murk", "close", "burn")):
    n = 12 if what in ("close", "burn") else 5
    for k in range(1, n + 1):
        v = [0.0] * 6
        v[i] = k / n
        json.dump({"targets": {"swap": {}}, "passes": [
            {"vertex_shader": "minecraft:core/screenquad", "fragment_shader": "backrooms:post/scare", "inputs": [{"sampler_name": "In", "target": "minecraft:main", "bilinear": True}],
             "output": "swap", "uniforms": {"ScareConfig": [f("Rush", v[0]), f("Whip", v[1]), f("Fringe", v[2]), f("Murk", v[3]), f("Close", v[4]), f("Burn", v[5])]}},
            {"vertex_shader": "minecraft:core/screenquad", "fragment_shader": "minecraft:post/blit", "inputs": [{"sampler_name": "In", "target": "swap"}],
             "output": "minecraft:main", "uniforms": {"BlitConfig": [{"name": "ColorModulate", "type": "vec4", "value": [1.0, 1.0, 1.0, 1.0]}]}}]},
            open(OUT + f"scare_{what}_{k}.json", "w"), indent=1)
