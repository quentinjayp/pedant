"""
Whether Gemma keeps "What do you want?" and "What would you like?" apart when it translates the
learner's line, as the app does (instructions.json's translate, at each band and register, always
the likeliest next word), into every language that can be learned at that band. The learner's own
language is English, or French when English is learned.

    python3 tools/want_like.py MODEL.litertlm

writes evals/want_like/results.json; judgments are in evals/want_like/judgments.md.
"""

import json
import os
import sys
import time

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from app_languages import instruction as fill, with_band  # noqa: E402
from evals import litert_asker  # noqa: E402
from evals_promptfoo import answer  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
OUT = f"{ROOT}/evals/want_like/results.json"

SENTENCES = {
    "English": {"want": "What do you want?", "like": "What would you like?"},
    "French": {"want": "Qu'est-ce que tu veux ?", "like": "Qu'est-ce que tu voudrais ?"},
}


def load(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def write(rows):
    """Writes the rows so far, so a run stopped partway keeps what it has."""
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w", encoding="utf-8") as f:
        json.dump(rows, f, ensure_ascii=False, indent=1)


def main(model):
    ins = load(f"{ROOT}/app/src/main/assets/instructions.json")
    langs = load(f"{ROOT}/app/src/main/assets/languages.json")["languages"]
    ask, close = litert_asker(model)
    rows = []
    try:
        for lang in langs:
            bands = lang.get("bands", ["Basic", "Independent"])
            registers = ["casual"] + ([] if lang.get("formal") is False else ["formal"])
            own = "French" if lang["code"] == "en" else "English"
            for band in bands:
                for register in registers:
                    system = fill(with_band(ins, ins["translate"], band), lang["englishName"], own).replace("{register}", register)
                    for kind, text in SENTENCES[own].items():
                        started = time.time()
                        raw = ask(system, text)
                        row = {"language": lang["code"], "band": band, "register": register, "kind": kind,
                               "said": text, "raw": raw, "say": answer("line", raw), "seconds": round(time.time() - started, 1)}
                        rows.append(row)
                        print(lang["code"], band, register, kind, repr(row["say"]), flush=True)
            write(rows)
    finally:
        close()
        write(rows)


if __name__ == "__main__":
    main(sys.argv[1])
