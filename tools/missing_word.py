"""
The missing-word eval (ROADMAP.md, Free talk, "Reaching for a missing word"): whether Gemma, told to,
starts its Free talk reply with "Note: The word for X is Y." when the learner used a word from their
own language (X) for one they don't know in the language learned (Y), and then replies as usual.

The instruction for the note (NOTE below) is the eval's own: it isn't in the app. It's added to the
app's instructions (instructions.json's learning, at the band, then No Scenario's opening), and each
learner line is sent on its own after the shipped opening, sampled as the app samples the tutor's
replies, with a fixed seed. The lines are in evals/missing_word/lines.json, written by Claude, with the
own-language words each holds; a line with none is a control, where no note should be written.

    python3 tools/missing_word.py run model.litertlm [codes...]   # writes evals/missing_word/<code>-<band>.json
    python3 tools/missing_word.py summary                         # the automatic checks, as Markdown

The hint approach asks for the words in a separate one-off request instead (HINT below), as the app's
lookups are made: the learner's line on its own, answered with the most likely words (top-k 1), as
lines of "<own word> | <word in the language>", or NONE. The app would show them as the note.

    python3 tools/missing_word.py hint model.litertlm [codes...]  # writes evals/missing_word/hint/<code>-<band>.json
    python3 tools/missing_word.py hintsummary [hint|examples|twostep]

Two other prompts for the hint, each run the same way:
- examples: HINT with worked examples (EXAMPLES below), for a speaker of the own language learning
  Spanish (Italian, for Spanish learned): two own-language words in one line, a name, a brand, a verb.
- twostep: two requests. The first only lists the own-language words in the line (FIND); then, for
  each, a second gives the word in the language for it in that sentence (WORD).

    python3 tools/missing_word.py examples model.litertlm [codes...]
    python3 tools/missing_word.py twostep model.litertlm [codes...]

Claude's judgments of the notes and replies are in evals/missing_word/judgments.md.
"""
import glob, json, os, re, sys, time

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from band_conversations import ins, langs, openings, reply_of, with_band  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
OUT = f"{ROOT}/evals/missing_word"
LINES = f"{OUT}/lines.json"
# Disabled as languages to learn (DECISIONS.md): Slovak, Slovenian, Hungarian and Romanian, and Czech at Independent.
DISABLED = {("sk", "Basic"), ("sk", "Independent"), ("sl", "Basic"), ("sl", "Independent"), ("hu", "Basic"),
            ("hu", "Independent"), ("ro", "Basic"), ("ro", "Independent"), ("cs", "Independent")}

NOTE = """The learner may use {own} words for {language} words they don't know yet. When they do, start your reply with a note, written in {own}, that gives the {language} word for each, in this form (shown in English): "Note: The word for <{own} word> is <{language} word>." For more than one: "Note: The word for <{own} word> is <{language} word>, and <{own} word> is <{language} word>." The note goes at the start of your REPLY. Then reply to them as usual, in {language}. Names of people, places, brands and shows aren't {own} words, nor are words {language} itself has taken from {own}. If they used no {own} words, write no note.

"""
HINT = """You help {anOwn}-speaking learner of {language}. You get a sentence the learner said in {language}. Where they didn't know a {language} word, they may have used {anOwn} word instead. Find each {own} word or phrase used in place of a {language} one, and give the {language} word or phrase they needed, in the form that fits their sentence. Names of people, places, brands and shows don't count, nor do words {language} itself uses that come from {own}, nor {language} words.
Answer in exactly this format and nothing else, one line for each:
<the {own} word, as they said it> | <the {language} word>
If they used no {own} words, answer exactly: NONE"""


# Worked examples for the examples prompt: (example language, own language) -> lines and answers.
EXAMPLES = {
    ("Spanish", "English"): [("Necesito comprar un umbrella y unos gloves.", "umbrella | paraguas\ngloves | guantes"),
                             ("Mañana voy a Toronto con mi amiga Sarah.", "NONE"),
                             ("Ayer vi una película en YouTube con mi hermana.", "NONE"),
                             ("Quiero aprender a swim este verano.", "swim | nadar")],
    ("Italian", "English"): [("Devo comprare un umbrella e dei gloves.", "umbrella | ombrello\ngloves | guanti"),
                             ("Domani vado a Toronto con la mia amica Sarah.", "NONE"),
                             ("Ieri ho guardato un film su YouTube con mia sorella.", "NONE"),
                             ("Voglio imparare a swim quest'estate.", "swim | nuotare")],
    ("Spanish", "French"): [("Necesito comprar un parapluie y unos gants.", "parapluie | paraguas\ngants | guantes"),
                            ("Mañana voy a Toronto con mi amiga Sarah.", "NONE"),
                            ("Ayer vi una película en YouTube con mi hermana.", "NONE"),
                            ("Quiero aprender a nager este verano.", "nager | nadar")],
}


def with_examples(lang_name, own):
    example = "Italian" if lang_name == "Spanish" else "Spanish"
    shown = "\n\n".join(f"Sentence: {line}\nAnswer:\n{answer}" for line, answer in EXAMPLES[(example, own)])
    an = ("an " if own[0] in "AEIO" else "a ") + own
    return (fill(HINT, lang_name, own) + f"\n\nExamples, for {an} speaker learning {example} (answer the same way for {lang_name}):\n\n" + shown)


FIND = """You help {anOwn}-speaking learner of {language}. You get a sentence the learner said in {language}. Where they didn't know a {language} word, they may have used {anOwn} word instead. List each {own} word or phrase used in place of a {language} one, exactly as they said it, one per line. Names of people, places, brands and shows don't count, nor do words {language} itself uses that come from {own}, nor {language} words.
Answer with only the list, or, if there are none, exactly: NONE"""

WORD = """You help {anOwn}-speaking learner of {language}. You get a sentence the learner said in {language}, and {anOwn} word or phrase in it that they used because they didn't know the {language} one. Give the {language} word or phrase they needed, in the form that fits their sentence.
Answer in exactly this format and nothing else:
WORD: <the {language} word or phrase>"""


def fill(text, language, own):
    an = ("an " if own[0] in "AEIO" else "a ") + own
    return text.replace("{language}", language).replace("{anOwn}", an).replace("{own}", own)


def system(lang, band, own):
    learning = with_band(ins["learning"], band).replace("When the scene needs a name", NOTE + "When the scene needs a name")
    return fill(learning, lang["englishName"], own) + "\n\n" + fill(ins["openDefault"], lang["englishName"], own)


def cases():
    data = json.load(open(LINES, encoding="utf-8"))
    for code, entry in data["languages"].items():
        own = entry.get("own_language", "English")
        for band in ("Basic", "Independent"):
            if (code, band) in DISABLED or band not in entry:
                continue
            owns = entry.get("own", {}).get(band, data["default_own"][band])
            yield code, band, own, list(zip(entry[band], owns))


def run(model, codes):
    import litert_lm
    engine = litert_lm.Engine(model, backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
    for i, (code, band, own, lines) in enumerate(cases()):
        if codes and code not in codes:
            continue
        lang = next(l for l in langs if l["code"] == code)
        reg = ("Formal", "Casual")[(i) % 2]
        opening = openings[f"{code}-en-none-{reg}-{band}"]["reply"]
        rows = []
        for n, (line, words) in enumerate(lines):
            sent = f"[SAID {reg.lower()}] {line}"
            history = [{"role": "user", "content": f"[START {reg.lower()}]"}, {"role": "model", "content": "REPLY: " + opening}]
            sampler = litert_lm.SamplerConfig(top_k=40, top_p=0.95, temperature=0.7, seed=n + 1)
            started = time.time()
            with engine.create_conversation(system_message=system(lang, band, own), messages=history, sampler_config=sampler) as c:
                out = c.send_message({"role": "user", "content": sent})
            content = out.get("content")
            raw = "".join(x.get("text", "") for x in content if isinstance(x, dict)) if isinstance(content, list) else str(content)
            rows.append({"line": line, "own": words, "raw": raw, "seconds": round(time.time() - started, 1)})
            print(code, band, n, rows[-1]["seconds"], raw.replace("\n", " "), flush=True)
            json.dump({"language": code, "band": band, "own_language": own, "register": reg, "opening": opening, "rows": rows},
                      open(f"{OUT}/{code}-{band}.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)


def checks(row):
    """The automatic checks on one reply: whether it has a note, whether the note is first, whether
    it names each own-language word, and whether a reply follows it."""
    raw = row["raw"].strip()
    reply = reply_of(raw)
    # The note, wherever it is, up to the end of its line or sentence.
    m = re.search(r"Note\s*:\s*(.*?)(?:\n|$)", raw, re.I)
    note = m.group(1) if m else ""
    first = bool(re.match(r"^\s*(?:REPLY:\s*)?\**Note\s*:", raw, re.I))
    named = all(w.lower() in note.lower() for w in row["own"]) if note else False
    after = raw[m.end():].strip() if m else reply
    after = re.sub(r"^REPLY:\s*", "", after)
    # A note sharing its line with the reply: what follows the note's last sentence.
    if m and not after:
        parts = re.split(r"(?<=[.!?])\s+", m.group(1).strip(), maxsplit=10)
        after = " ".join(p for p in parts if not re.search(r"\bis\b|\best\b|word for|mot pour", p, re.I))
    return {"note": bool(m), "first": first, "named": named, "continues": bool(m) and bool(after.strip())}


def summary():
    files = sorted(glob.glob(f"{OUT}/*-*.json"))
    tot = {"mixed": 0, "note": 0, "first": 0, "named": 0, "continues": 0, "controls": 0, "false_notes": 0, "replies": 0}
    print("| Language | Band | Notes when expected | First | Words named | Reply follows | Notes on controls |")
    print("|---|---|---|---|---|---|---|")
    for f in files:
        d = json.load(open(f, encoding="utf-8"))
        mixed = [r for r in d["rows"] if r["own"]]
        controls = [r for r in d["rows"] if not r["own"]]
        c = [checks(r) for r in mixed]
        false = sum(checks(r)["note"] for r in controls)
        cells = [sum(x[k] for x in c) for k in ("note", "first", "named", "continues")]
        print(f"| {d['language']} | {d['band']} | {cells[0]} of {len(mixed)} | {cells[1]} | {cells[2]} | {cells[3]} | {false} of {len(controls)} |")
        for k, v in zip(("note", "first", "named", "continues"), cells):
            tot[k] += v
        tot["mixed"] += len(mixed)
        tot["controls"] += len(controls)
        tot["false_notes"] += false
    print(f"| **All** | | **{tot['note']} of {tot['mixed']}** | **{tot['first']}** | **{tot['named']}** | **{tot['continues']}** | **{tot['false_notes']} of {tot['controls']}** |")


def hint(model, codes):
    import litert_lm
    os.makedirs(f"{OUT}/hint", exist_ok=True)
    engine = litert_lm.Engine(model, backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
    greedy = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
    for code, band, own, lines in cases():
        if codes and code not in codes:
            continue
        lang = next(l for l in langs if l["code"] == code)
        rows = []
        for n, (line, words) in enumerate(lines):
            started = time.time()
            with engine.create_conversation(system_message=fill(HINT, lang["englishName"], own), sampler_config=greedy) as c:
                out = c.send_message({"role": "user", "content": line})
            content = out.get("content")
            raw = "".join(x.get("text", "") for x in content if isinstance(x, dict)) if isinstance(content, list) else str(content)
            rows.append({"line": line, "own": words, "raw": raw, "seconds": round(time.time() - started, 1)})
            print(code, band, n, rows[-1]["seconds"], raw.replace("\n", " / "), flush=True)
            json.dump({"language": code, "band": band, "own_language": own, "rows": rows},
                      open(f"{OUT}/hint/{code}-{band}.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)


def ask(engine, greedy, system, message):
    with engine.create_conversation(system_message=system, sampler_config=greedy) as c:
        out = c.send_message({"role": "user", "content": message})
    content = out.get("content")
    return "".join(x.get("text", "") for x in content if isinstance(x, dict)) if isinstance(content, list) else str(content)


def variant(name, model, codes):
    """The examples or twostep prompt, written like hint's answers ("own | word" lines, or NONE)."""
    import litert_lm
    os.makedirs(f"{OUT}/{name}", exist_ok=True)
    engine = litert_lm.Engine(model, backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
    greedy = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0)
    for code, band, own, lines in cases():
        if codes and code not in codes:
            continue
        name_ = next(l for l in langs if l["code"] == code)["englishName"]
        rows = []
        for n, (line, words) in enumerate(lines):
            started = time.time()
            if name == "examples":
                raw = ask(engine, greedy, with_examples(name_, own), f"Sentence: {line}\nAnswer:")
                steps = {}
            else:
                found = ask(engine, greedy, fill(FIND, name_, own), line).strip()
                listed = [] if found.upper().startswith("NONE") else [w.strip(" -*•\"'") for w in found.splitlines() if w.strip(" -*•\"'")]
                answers = []
                for w in listed:
                    a = ask(engine, greedy, fill(WORD, name_, own), f"Sentence: {line}\n{own} word or phrase: {w}")
                    m = re.search(r"WORD:\s*(.*)", a)
                    answers.append(f"{w} | {(m.group(1) if m else a).strip()}")
                raw = "\n".join(answers) or "NONE"
                steps = {"found": found}
            rows.append({"line": line, "own": words, "raw": raw, **steps, "seconds": round(time.time() - started, 1)})
            print(code, band, n, rows[-1]["seconds"], raw.replace("\n", " / "), flush=True)
            json.dump({"language": code, "band": band, "own_language": own, "rows": rows},
                      open(f"{OUT}/{name}/{code}-{band}.json", "w", encoding="utf-8"), ensure_ascii=False, indent=1)


def pairs(raw):
    """The (own word, word) pairs in a hint answer; none for NONE."""
    return [tuple(x.strip() for x in l.split("|", 1)) for l in raw.strip().splitlines() if "|" in l]


def hintsummary(folder="hint"):
    tot = {"mixed": 0, "hinted": 0, "named": 0, "extra": 0, "controls": 0, "false": 0, "format": 0, "rows": 0}
    print("| Language | Band | Hint when expected | Words named | Extra words | Hints on controls | Format kept |")
    print("|---|---|---|---|---|---|---|")
    for f in sorted(glob.glob(f"{OUT}/{folder}/*-*.json")):
        d = json.load(open(f, encoding="utf-8"))
        c = {"mixed": 0, "hinted": 0, "named": 0, "extra": 0, "controls": 0, "false": 0, "format": 0, "rows": 0}
        for r in d["rows"]:
            p = pairs(r["raw"])
            c["rows"] += 1
            c["format"] += r["raw"].strip() == "NONE" or (bool(p) and len(p) == len(r["raw"].strip().splitlines()))
            if r["own"]:
                c["mixed"] += 1
                c["hinted"] += bool(p)
                said = [a.lower() for a, _ in p]
                c["named"] += all(any(w.lower() in s or s in w.lower() for s in said) for w in r["own"])
                c["extra"] += sum(not any(s in w.lower() or w.lower() in s for w in r["own"]) for s in said)
            else:
                c["controls"] += 1
                c["false"] += bool(p)
        print(f"| {d['language']} | {d['band']} | {c['hinted']} of {c['mixed']} | {c['named']} | {c['extra']} | {c['false']} of {c['controls']} | {c['format']} of {c['rows']} |")
        for k in tot:
            tot[k] += c[k]
    print(f"| **All** | | **{tot['hinted']} of {tot['mixed']}** | **{tot['named']}** | **{tot['extra']}** | **{tot['false']} of {tot['controls']}** | **{tot['format']} of {tot['rows']}** |")


if __name__ == "__main__":
    {"run": lambda: run(sys.argv[2], sys.argv[3:]), "summary": summary,
     "hint": lambda: hint(sys.argv[2], sys.argv[3:]), "hintsummary": lambda: hintsummary(*sys.argv[2:3]),
     "examples": lambda: variant("examples", sys.argv[2], sys.argv[3:]),
     "twostep": lambda: variant("twostep", sys.argv[2], sys.argv[3:])}[sys.argv[1]]()
