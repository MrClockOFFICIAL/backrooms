#!/usr/bin/env python3
"""Turns the author's line bank (docs/momo_phone/momo_phone_lines.md) into the data file Momo's phone reads:
src/main/resources/data/backrooms/momo_phone/lines.json

The second bank (docs/momo_phone/momo_phone_lines_2.md) is read after it: its sections get their own code as id ("a1", "j44", "k"), its lines carry the relationship
type they are for ("y"), and everything that is about a topic from the world above carries that topic ("p"), because she never starts on those herself. Lines in either
bank that name such a topic get the tag too (tools/momo_topics.py has the names). topics.json is written from the same data.

Every line is kept exactly as written (lowercase, missing punctuation, joined words and all). A line's trailing *(when true)* style mark becomes its "cond".
Run it again after editing the Markdown; never edit the JSON by hand.

Format: {"sections": [{"id", "n", "title", "part", "note", "switch", "lines": [{"k": "S|O|X|P|V|A", "t": text, "c": condition?, "who": username?}],
                       "chains": [[{"k", "t", "c"?} | {"wait": "..."}]]}]}
"""
import json
import os
import re
import sys

import momo_topics

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
SRC = sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, "docs", "momo_phone", "momo_phone_lines.md")
DST = os.environ.get("MOMO_LINES_OUT") or os.path.join(ROOT, "src", "main", "resources", "data", "backrooms", "momo_phone", "lines.json")

COND = re.compile(r"\s*\*\((when true|if readable|[^)]*)\)\*\s*$")
HEAD = re.compile(r"^##\s+(\d+[a-d]?)\.\s+(.*?)\s*$")
NAMED = {"176a": "voicemail", "176b": "after_a_silence", "176c": "calling_her_back", "176d": "after_typing"}


def slug(title):
    s = re.sub(r"\(.*?\)", "", title).lower()
    s = re.sub(r"[^a-z0-9]+", "_", s).strip("_")
    return "_".join(s.split("_")[:5]) or "section"


def switch_of(note):
    for key in ("swearing", "gore", "fourth_wall.username", "fourth_wall.realtime", "fourth_wall.game", "named_players", "custom_lines", "read_chats"):
        if "`phone." + key + "`" in note:
            return key
    return ""


def item(raw):
    m = re.match(r"^- (S|O|X|P|V): (.*)$", raw)
    if m:
        t = m.group(2)
        c = COND.search(t)
        cond = c.group(1) if c else ""
        if c:
            t = t[: c.start()]
        d = {"k": m.group(1), "t": t.strip()}
        if cond:
            d["c"] = cond
        return d
    m = re.match(r"^- · (.*)$", raw)
    if m:
        return {"k": "A", "t": m.group(1).strip()}
    return None


def chain(raw):
    out = []
    for part in raw[len("- chain: "):].split(" · "):
        part = part.strip()
        m = re.match(r"^(S|O|X|P|V): (.*)$", part)
        if m:
            t = m.group(2)
            c = COND.search(t)
            d = {"k": m.group(1), "t": (t[: c.start()] if c else t).strip()}
            if c:
                d["c"] = c.group(1)
            out.append(d)
        elif part.startswith("*(") and part.endswith(")*"):
            out.append({"wait": part[2:-2]})
        elif part:
            out.append({"k": "A", "t": part})
    return out


SRC2 = os.path.join(ROOT, "docs", "momo_phone", "momo_phone_lines_2.md")
TYPES = ("stranger", "friend", "pet", "rival", "prey", "obsession", "enemy")
SWEARS = re.compile(r"\b(fuck\w*|shit\w*|bullshit|bitch\w*|ass|asshole|damn|hell|piss\w*|dick|bastard|biatch|motherfuck\w*)\b")


def topic_list():
    """The topics, from bank 2's headings (name, opinion) and momo_topics.py (what players call them)."""
    out = []
    for line in open(SRC2, encoding="utf-8"):
        m = re.match(r"^## ([JLMNRZ]\d+)\. (.*)$", line.strip())
        if not m or m.group(1) in ("J43", "L26", "M36"):
            continue
        code, title = m.group(1), m.group(2)
        names = momo_topics.A[code]
        pop = not names.startswith("-")
        opinion = re.search(r"\((love|like|meh|dislike|hate)", title)
        al = []
        for a in re.findall(r"[^,\[]+(?:\[[^\]]*\])?", names.lstrip("-")):
            a = a.strip()
            if not a:
                continue
            k = re.match(r"^(.*?)(?:\[(.*)\])?$", a)
            d = {"a": k.group(1).strip()}
            if k.group(2):
                d["near"] = [x.strip() for x in k.group(2).split(",")]
            al.append(d)
        name = re.sub(r"\s*\((love|like|meh|dislike|hate|when )[^)]*\)", "", title).strip()
        out.append({"id": code.lower(), "name": name, "category": momo_topics.CAT_OVER.get(code, momo_topics.CATEGORY[code[0]]),
                    "opinion": opinion.group(1) if opinion else "meh", "pop": pop, "aliases": al})
    return out


def names_in(text, topics, pop_only=True):
    """Which topics a text names, whole words only (the game's own matcher also forgives a letter)."""
    w = re.sub(r"[^a-z0-9 ]+", " ", text.lower().replace("'", "")).split()
    s = " " + " ".join(w) + " "
    out = []
    for t in topics:
        if pop_only and not t["pop"]:
            continue
        for a in t["aliases"]:
            if " " + a["a"] + " " in s and ("near" not in a or any(" " + n + " " in s for n in a["near"])):
                out.append(t["id"])
                break
    return out


def bank2(topics):
    known = {t["id"]: t for t in topics}
    sections, cur, part, sub, switch = [], None, "", "", ""

    def new(code, title):
        head = re.match(r"^((?:\[\w+\]\s*)+)(.*)$", title)
        ty = re.findall(r"\[(\w+)\]", head.group(1)) if head else []
        s = {"id": code.lower(), "n": 0, "title": title, "part": part, "note": "", "switch": "", "type": ty[0] if ty and ty[0] in TYPES else "", "lines": [], "chains": []}
        if code.lower() in known:
            s["topic"] = code.lower()
        elif code == "J43" or code in ("K", "AD") or code.startswith("W"):
            s["topic"] = "asked"                                     # only ever a reply about something the player named
        elif code in ("L26", "M36"):
            s["topic"] = "game" if code == "L26" else "show"        # a category: open once they have asked about it, or named one of its topics
        sections.append(s)
        return s

    for raw in open(SRC2, encoding="utf-8").read().splitlines():
        line = raw.strip()
        if raw.startswith("# "):
            m = re.match(r"^# Part ([A-Z]+): (.*)$", raw)
            cur, sub, switch = None, "", ""
            if m:
                part = m.group(2)
                if m.group(1) in ("I", "K", "V", "AD"):
                    cur = new(m.group(1), m.group(2))
            continue
        m = re.match(r"^##+ \**([A-Z]+\d+[a-z]?)\. (.*?)\**$", raw)
        if m:
            cur, sub = new(m.group(1), m.group(2)), ""
            switch = "swearing" if m.group(1) in ("S15",) else ""
            if m.group(1) in ("J34a", "J34b"):
                cur["topic"] = "j34"
            continue
        m = re.match(r"^### \[(\w+)\]", raw)
        if m:
            sub = m.group(1)
            continue
        if cur is None or not line.startswith("- "):
            continue
        body, bold = line[2:].strip(), False
        if body.startswith("**") and body.endswith("**"):
            body, bold = body[2:-2].strip(), True
        if body.startswith("chain: "):
            ch = [{"k": "O", "t": x.strip()} for x in body[7:].split(" / ")]
            if cur["type"]:
                ch[0]["y"] = cur["type"]
            cur["chains"].append(ch)
            continue
        m = re.match(r"^(S|O|X|P|V|n): (.*)$", body)
        if not m:
            if body.startswith("· "):
                cur["lines"].append({"k": "A", "t": body[2:]})
            else:
                sys.exit("bank 2: what is this line? " + line)
            continue
        kind, text = m.group(1), m.group(2)
        d = {"k": "N" if kind == "n" else kind, "t": text}
        c = re.search(r"\s*(?:·\s*)?\*\(([^)]*)\)\*\s*$", text)
        if c:
            d["t"], cond = text[: c.start()].strip(), c.group(1).strip()
            ty = [x.strip() for x in cond.replace(" only", "").split(",")]
            if all(x in TYPES for x in ty):
                d["y"] = ",".join(ty)
            elif "music topic open" in cond:
                d["p"] = "j1"
            elif cond.startswith("fourth wall"):
                d["w"] = "fourth_wall.game"
                if "named" in cond:
                    d["c"] = "named players only"
            elif cond not in ("lie", "no", "sometimes true", "truth", "nothing's there", "there are no others"):
                d["c"] = cond
            elif cond == "truth":
                d["c"] = "when true"
        if sub in TYPES:
            d["y"] = sub
        elif cur["type"] and "y" not in d:
            d["y"] = cur["type"]
        words = d["t"].lower()
        if SWEARS.search(words) or cur["id"] == "s15":
            d["w"] = "swearing"
        elif cur["id"] == "h10" and "tooth" in words:
            d["w"] = "gore"
        elif bold and "w" not in d:
            d["w"] = "fourth_wall.game" if cur["id"] in ("l1", "r3", "r10") else "gore"        # the bold ones that don't swear
        if cur.get("topic"):
            d["p"] = cur["topic"]
        if cur["id"] == "j44" and re.search(r"\bpooh|\brob\b|after it all", words):
            d["w"] = ",".join(x for x in (d.get("w"), "topics.pooh_shiesty") if x)
        if cur["id"] in ("n37", "r18"):
            d["c"] = "named players only"
        cur["lines"].append(d)
    return sections


# bank 1's sections that are all about artists: only once the player has brought music up
MUSIC1 = ("music_rappers_and_artists_she",)
# words of bank 2's list that bank 1 and 2 use for the mod's own things
# her questions about what they like up there: only once they have opened that category
ASKS = [(re.compile(p), c) for p, c in (
    (r"\b(your favou?rite (song|music|rapper|album|artist|band|singer)|(do you like|who is your favou?rite) (rap|rock|rapper|music)|what music)\b", "music"),
    (r"\b(your favou?rite (movie|film|show)|do you like (horror )?(movies|films))\b", "show"),
    (r"\b(your favou?rite (video )?game|what games|other games)\b", "game"))]


def tag(sections, topics):
    pop = {t["id"] for t in topics if t["pop"]}
    n = 0
    for s in sections:
        for l in s["lines"] + [x for c in s["chains"] for x in c]:
            if "t" not in l or l.get("p") or l["k"] in ("A",):
                continue
            hit = names_in(l["t"], topics)
            if s["id"] in MUSIC1:
                hit = hit or ["music"]
            if not hit and "?" not in s["id"] and s["id"] not in ("n35", "o3"):
                hit = [c for r, c in ASKS if r.search(l["t"].lower())][:1]
            if hit:
                l["p"] = ",".join(hit)
                n += 1
                if os.environ.get("SHOW"):
                    print(s["id"], hit, l["t"][:110])
        # a chain is one thing: if any of it needs the topic, all of it does
        for c in s["chains"]:
            ps = sorted({p for x in c if x.get("p") for p in x["p"].split(",")})
            whole = names_in(" ".join(x.get("t", "") for x in c), topics)
            ps = ps or whole
            if ps:
                for x in c:
                    if "t" in x:
                        x["p"] = ",".join(ps)
    print("tagged outside the topic sections:", n, "pop topics:", len(pop))


def main():
    sections, part, cur, sub = [], "", None, ""
    for line in open(SRC, encoding="utf-8").read().splitlines():
        if line.startswith("# ") and not line.startswith("## "):
            part = line[2:].strip()
            continue
        m = HEAD.match(line)
        if m:
            cur = {"id": NAMED.get(m.group(1)) or slug(m.group(2)), "n": int(re.match(r"\d+", m.group(1)).group()), "title": m.group(2), "part": part, "note": "", "switch": "", "lines": [], "chains": []}
            sections.append(cur)
            sub = ""
            continue
        if cur is None:
            continue
        if line.startswith("### "):
            sub = line[4:].split(" ")[0].strip()
            continue
        if line.startswith("- chain: "):
            ch = chain(line)
            if sub:
                ch.insert(0, {"who": sub})
            cur["chains"].append(ch)
        elif line.startswith("- "):
            d = item(line)
            if d:
                if sub:
                    d["who"] = sub
                cur["lines"].append(d)
        elif line.strip() and not line.startswith("---") and not line.startswith("|"):
            cur["note"] = (cur["note"] + " " + line.strip()).strip()
    ids = {}
    for s in sections:
        s["switch"] = switch_of(s["note"])
        n = ids.get(s["id"], 0)
        ids[s["id"]] = n + 1
        if n:
            s["id"] += "_" + str(s["n"])
    topics = topic_list()
    sections += bank2(topics)
    tag(sections, topics)
    os.makedirs(os.path.dirname(DST), exist_ok=True)
    with open(os.path.join(os.path.dirname(DST), "topics.json"), "w", encoding="utf-8") as f:
        json.dump({"topics": topics}, f, ensure_ascii=False, indent=1)
    with open(DST, "w", encoding="utf-8") as f:
        json.dump({"sections": sections}, f, ensure_ascii=False, indent=1)
    n_lines = sum(len(s["lines"]) for s in sections)
    n_chains = sum(len(s["chains"]) for s in sections)
    print("sections", len(sections), "lines", n_lines, "chains", n_chains)


if __name__ == "__main__":
    main()
