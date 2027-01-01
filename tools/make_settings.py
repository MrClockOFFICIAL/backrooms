"""What every setting is for, out of the comments over them in the code, for the admin panel (nothing at run time can read a comment).
Writes data/backrooms/settings_about.json: {"FunConfig": what the file is, "FunConfig.exit": what the setting is, "PoolConfig.Fog.damage": one in a group of its own}.
Says which settings have no comment of their own: write one over them in the code."""
import json, re
from pathlib import Path
R = Path(__file__).resolve().parent.parent
J = R / "src/main/java/net/lal/backrooms"

def clean(t):
    t = re.sub(r"^\s*\*(?!/)", "", t, flags=re.M)
    t = re.sub(r"\{@(?:code|link) ([^}]*)\}", lambda m: m.group(1).split("#")[-1], t)
    t = re.sub(r"\s*\[[^\]]*\b(?:DEFAULTs?|ANSWER|BRIEF|CODE|README|UNVERIFIED|Dec)\b[^\]]*\]s?", "", t)
    t = re.sub(r"\.? ?All of these are s? ?\(the author[^)]*\), written back with the defaults filled in on load", "", t)
    t = re.sub(r"</?\w+/?>", "", t)
    t = re.sub(r"\s+", " ", t).strip().lstrip(". ")
    return t[:1].upper() + t[1:]

TOKEN = re.compile(r'/\*\*(?P<doc>.*?)\*/|/\*.*?\*/|//(?P<line>[^\n]*)|"(?:\\.|[^"\\])*"|(?P<cls>\bclass\s+(?P<name>\w+)[^{;]*\{)|(?P<field>\bpublic\s+(?!static|final|class|enum|record)(?P<type>[\w.]+(?:<[^=;()]*?>)?(?:\[\])*)\s+(?P<first>\w+)\s*(?=[=;,]))|[{};]', re.S)

def read(s, out, none):
    stack, doc, at, depth, i = [], None, 0, 0, 0
    levels = []                                                              # how deep each class's braces are
    while True:
        m = TOKEN.search(s, i)
        if not m: return
        i = m.end()
        if m.group("doc") is not None: doc, at = m.group("doc"), m.end(); continue
        if m.group("cls"):
            depth += 1; stack.append(m.group("name")); levels.append(depth)
            if len(stack) == 1 and doc: out[stack[0]] = clean(doc)
            doc = None; continue
        if m.group("field") and stack and levels[-1] == depth:
            j, nest, names, text = m.end("first"), 0, [m.group("first")], ""
            while True:                                                      # to the end of the declaration, and any further names in it
                q = re.compile(r'"(?:\\.|[^"\\])*"|[({\[]|[)}\]]|;|,|/\*.*?\*/', re.S).search(s, j); c = q.group(0); j = q.end()
                if c in "({[": nest += 1
                elif c in ")}]": nest -= 1
                elif c == ";" and nest == 0: break
                elif c == "," and nest == 0:
                    n = re.match(r"\s*(\w+)\s*(?=[=;,])", s[j:])
                    if n: names.append(n.group(1))
            tail = re.match(r"[ \t]*//([^\n]*)", s[j:])
            words = clean(tail.group(1)) if tail else clean(doc) if doc and not re.search(r"\n\s*\n", s[at:m.start()]) else ""
            for n in names:
                k = ".".join(stack) + "." + n
                out[k] = words
                if not words: none.append(k)
            doc = None; i = j; continue
        c = m.group(0)
        if c == "{": depth += 1; doc = None
        elif c == "}":
            if levels and levels[-1] == depth: levels.pop(); stack.pop()
            depth -= 1; doc = None
        elif c == ";": doc = None

NUM = r"-?[\d_]*\.?[\d_]+"

def limits(s, out):
    """How low and high things go, from Math.clamp(x, lo, hi) in the code and "(lo to hi)" in the words."""
    lim, top = {}, re.search(r"class (\w+Config)\b", s).group(1)
    for k, w in out.items():
        for a, b in re.findall(r"\b(%s) to (%s)\b" % (NUM, NUM), w): lim.setdefault(k, []).extend([float(a), float(b)])
    flat = re.sub(r"\s+", " ", s)
    for n, a, b in re.findall(r"\bclamp\((?:c\.|this\.|loaded\.)?([\w.]+), ?(%s), ?(%s)\)" % (NUM, NUM), flat):
        k = top + "." + n
        if k in out: lim[k] = [float(a.replace("_", "")), float(b.replace("_", ""))] + lim.get(k, [])
    return {k: v for k, v in lim.items() if k.startswith(top)}

if __name__ == "__main__":
    out, none, lim, n = {}, [], {}, 0
    for f in sorted(J.rglob("*Config.java")):
        s = f.read_text()
        if re.search(r'"backrooms[-_a-z0-9]*\.json"', s): n += 1; mine = {}; read(s, mine, none); out |= mine; lim |= limits(s, mine)
    src = "\n".join(f.read_text() for f in J.rglob("*.java"))
    text = {}
    for f in sorted(J.rglob("*Config.java")):
        top = f.stem
        for m in re.finditer(r'public String (\w+) = "([^"]*)"', f.read_text()):
            k = top + "." + m.group(1); q = re.findall(r'"(\w+)"', out.get(k, ""))
            if q: text[k] = ([] if m.group(2) in q else [m.group(2)]) + q
    again = sorted({c + "." + v for c, v in re.findall(r"static final [^;(=]*= *(?:\([a-z]+\) *)?(\w+Config)\.get\(\)\.(\w+)", src)})
    p = R / "src/main/resources/data/backrooms/settings_about.json"
    p.write_text(json.dumps({"about": out, "limits": lim, "choices": text, "restart": again}, indent=1, ensure_ascii=False) + "\n")
    print(n, "files,", len(out) - n, "settings;", len(lim), "with limits;", len(text), "with choices", text, "; only read once:", again, ";", len(none), "with no words of their own:", " ".join(none))
