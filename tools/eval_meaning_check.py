"""
Scores Gemma at the quiz's check that a word's meaning fits the word in its sentence: told exactly
what the app tells it (assets/instructions.json's quizMeaningCheck), on the cases in
evals/meaning_check.json (a meaning that fits, and one in another sense, for each word).

    python3 tools/eval_meaning_check.py --model m.litertlm

Prints how many fitting meanings it accepted and wrong-sense meanings it rejected, and each one it
got wrong.
"""

import argparse
import json
import os

from app_languages import instruction, languages
from evals import litert_asker

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")


def judged(raw):
    """Gemma's answer as yes or no, as the app reads it (LessonMaker.judged)."""
    return raw.strip().lstrip("*\"'").upper().startswith("YES")


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--model", required=True)
    args = p.parse_args()
    text = json.load(open(f"{ROOT}/app/src/main/assets/instructions.json", encoding="utf-8"))["quizMeaningCheck"]
    names = {lang.code: lang.name for lang in languages()}
    cases = json.load(open(f"{ROOT}/evals/meaning_check.json", encoding="utf-8"))["cases"]
    ask, close = litert_asker(args.model)
    right = {True: 0, False: 0}
    total = {True: 0, False: 0}
    wrong = []
    for c in cases:
        said = judged(ask(instruction(text, names[c["language"]]), f"Word: {c['word']}\nSentence: {c['sentence']}\nMeaning: {c['meaning']}"))
        total[c["fits"]] += 1
        if said == c["fits"]:
            right[c["fits"]] += 1
        else:
            wrong.append(c)
    close()
    print(f"Fitting meanings accepted: {right[True]} of {total[True]}")
    print(f"Wrong-sense meanings rejected: {right[False]} of {total[False]}")
    for c in wrong:
        print(f"  wrong: {c['language']} {c['word']!r} in {c['sentence']!r}: {c['meaning']!r} ({'fits' if c['fits'] else 'another sense'})")


if __name__ == "__main__":
    main()
