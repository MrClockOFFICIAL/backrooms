"""Works out, from the source, every operation of the admin panel's API: who may ask for it, what it takes and what sort of thing each of those is.
Writes src/main/resources/data/backrooms/panel_api.json (which /backrooms admin goes by) and docs/admin_panel/api.md.
If docs/admin_panel/replies.json is there (PanelClientTest writes the shape of real answers), the document says what comes back as well.
usage: python3 tools/make_panel_api.py"""
import glob, json, os, re
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'); P = ROOT + '/src/main/java/net/lal/backrooms/panel/'
SRC = {os.path.basename(f)[:-5]: open(f).read() for f in sorted(glob.glob(P + '*.java') + glob.glob(P + 'map/*.java'))}

def end(t, i, a, b):
    d = 0
    while True:
        c = t[i]
        if c == '"':
            i += 1
            while t[i] != '"': i += 2 if t[i] == '\\' else 1
        elif c == a: d += 1
        elif c == b:
            d -= 1
            if d == 0: return i + 1
        i += 1

def string(s):
    """The words of a Java string made of pieces: what isn't a plain piece is said in dots."""
    w = ''
    for q, other in re.findall(r'"((?:[^"\\]|\\.)*)"|([^"\s+][^"+]*)', s): w += q.replace('\\"', '"') if not other else ''
    return w

SORT = {'Int': 'number', 'Long': 'number', 'Float': 'decimal', 'Double': 'decimal', 'Boolean': 'yes or no', 'String': 'text'}
ops = {}
for f, t in SRC.items():
    for m in re.finditer(r'PanelApi\.(op|later)\(', t):
        b = t[m.end() - 1:end(t, m.end() - 1, '(', ')')]
        h = re.match(r'\(\s*"([^"]+)",\s*Rank\.(\w+),\s*(?:(true|false),\s*)?(.*?),\s*(?:\((\w+), (\w+)\) ->|(\w+)::(\w+)\)$)', b, re.S)
        name, rank, tile, about = h[1], h[2], h[3] == 'true', string(h[4])
        if name == 'player.set': about = about.replace('({bar}: )', '({bar})')
        if h[7]:
            k = SRC[h[7]]; q = re.search(r'CompoundTag>? ' + h[8] + r'\([^)]*\) \{', k); b += k[q.end() - 1:end(k, q.end() - 1, '{', '}')]
        args = {a: 'text' for a in re.findall(r'\{(\w+)\}', about)}
        for kind, a in re.findall(r'\ba\.get(\w+?)Or\("([a-z0-9_]+)"', b) + ([] if h[6] in ('a', None) else re.findall(r'\b' + h[6] + r'\.get(\w+?)Or\("([a-z0-9_]+)"', b)): args[a] = SORT.get(kind, 'text')
        for a in re.findall(r'\b' + (h[6] or 'a') + r'\.contains\("([a-z0-9_]+)"', b): args.setdefault(a, 'text')
        ops[name] = dict(rank=rank.lower(), tile=tile, about=about, args=args)
json.dump({n: {a: s for a, s in o['args'].items()} for n, o in ops.items()}, open(ROOT + '/src/main/resources/data/backrooms/panel_api.json', 'w'), indent=1, ensure_ascii=False)

r = ROOT + '/docs/admin_panel/replies.json'; replies = json.load(open(r)) if os.path.exists(r) else {}
version = re.search(r'VERSION = (\d+)', open(P + 'api/PanelNet.java').read())[1]
o = f'''# The admin panel's API

*Made by `tools/make_panel_api.py` from the source; don't edit it by hand.* Version **{version}**, {len(ops)} operations.

Everything Backrooms Control does goes through `net.lal.backrooms.panel.api.PanelApi`, which knows nothing of screens or packets. Something else, such as a web page one day, can
stand where the in-game screen does.

## Asking
`PanelApi.ask(caller, version, name, args, answer)`, on the server's own thread. `caller` says who's asking and their rank; `args` is a compound tag; `answer` gets an error (empty if there's none)
and a compound tag. In the game that travels as `PanelNet.Ask` (a number, the version, a name, the arguments) and `PanelNet.Answer` (the same number, the error, the data). Things the server
says by itself come as `PanelNet.Push` (a name and data).

From a console, a command block or chat: `/backrooms admin <operation> key=value key="two words"`. For example `/backrooms admin player.heal id=Steve`. Wherever a player's `id` is asked for, their name does as well.

## Refusals
| Error | Why |
|---|---|
| `refused` | The caller's rank is too low, or they have none |
| `wrong version` | The two sides aren't of the same version |
| `unknown request` | There's no such operation |
| `too fast` | More than `requestsPerSecond` (or, for pieces of map, `tilesPerSecond`) in `config/backrooms_panel.json` |
| anything else | In words, for whoever asked |

Ranks: **viewer**, **moderator**, **admin**, each allowed everything the one before it is. The world's seed is in no answer. What a viewer may not know of (secret levels, which exits are real) is left out of theirs.

'''
groups = {}
for n in ops: groups.setdefault(n.split('.')[0].rstrip('s') if '.' in n else n.rstrip('s'), []).append(n)
for g in sorted(groups):
    o += f'## {g.capitalize()}\n\n'
    for n in sorted(groups[g]):
        q = ops[n]; o += f"### `{n}`\n{q['about']}\n\n*{q['rank'].capitalize()} or above{', counted as a piece of map' if q['tile'] else ''}.*"
        if q['args']: o += ' Takes ' + ', '.join(f'`{a}` ({s})' for a, s in q['args'].items()) + '.'
        o += '\n\n'
        if replies.get(n): o += f'Answers `{replies[n]}`\n\n'
open(ROOT + '/docs/admin_panel/api.md', 'w').write(o)
print(len(ops), 'operations;', sum(len(q['args']) for q in ops.values()), 'arguments;', len(replies), 'with answers')
