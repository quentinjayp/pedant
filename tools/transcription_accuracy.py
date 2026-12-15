"""
How accurately Omnilingual (the app's speech recognizer) and Gemma 4 E4B transcribe native speech: word
and character error rates on FLEURS (Google, CC BY), people reading Wikipedia sentences, in each of the
app's languages. Run by the Transcription accuracy workflow; see it for the downloads.

    python3 tools/transcription_accuracy.py run <models dir> <fleurs dir> <app language code> <count> <out.json> [<approach> [<part> <parts>]]
    python3 tools/transcription_accuracy.py summary <dir of out.json files>

<app language code> may also be one of OTHER, the languages of Google's FLEURS scores that the app
doesn't have. The first <count> sentences of FLEURS's test split without digits are used, or all of them for "all"
(digits can be written as words or figures, both right), except with "google", whose prompt asks for
digits: then sentences with digits are used too; with <part> and <parts>, every <parts>-th of
them from the <part>-th (0 first), so a language can be split across runs. <approach> is how Gemma is
used: "gemma" (the default) writes the transcript on its own; "google" does too, with the prompt in
Google's model card for Gemma 4 E4B; "corrected" corrects Omnilingual's, with
the app's own instructions (transcribe and transcribeCorrect in instructions.json), as the app shows
what the learner said (nothing when Omnilingual heard nothing). Before scoring, both sides are lower-cased, and punctuation and symbols
become spaces. Error rate = (substitutions + deletions + insertions) / words (or characters, spaces
included; for Chinese and Japanese, spaces left out) of FLEURS's own transcripts, over all the
sentences together.
"""

import glob
import json
import os
import sys
import time
import unicodedata
from array import array

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from app_languages import languages  # noqa: E402

# The FLEURS set for each app language (FLEURS has Spanish and Portuguese only as Latin American and
# Brazilian, and Norwegian only as Bokmål).
FLEURS = {
    "cs": "cs_cz", "da": "da_dk", "de": "de_de", "el": "el_gr", "en": "en_us", "es": "es_419",
    "fi": "fi_fi", "fr": "fr_fr", "hi": "hi_in", "hu": "hu_hu", "id": "id_id", "it": "it_it",
    "nl": "nl_nl", "no": "nb_no", "pl": "pl_pl", "pt": "pt_br", "ro": "ro_ro", "ru": "ru_ru",
    "sk": "sk_sk", "sl": "sl_si", "sr": "sr_rs", "sv": "sv_se", "sw": "sw_ke", "tr": "tr_tr",
    "uk": "uk_ua",
}

# Languages outside the app, for scoring on the 12 of Google's Gemma 4 technical report (FLEURS ASR:
# CER for Chinese, Japanese and Korean, WER for the rest, and their plain average): its 8 that are
# app languages and these 4. Arabic is Egyptian Arabic, FLEURS's only Arabic.
OTHER = {"ar": ("Arabic", "ar_eg"), "ja": ("Japanese", "ja_jp"), "ko": ("Korean", "ko_kr"), "zh": ("Chinese", "cmn_hans_cn")}
FLEURS.update({code: fleurs for code, (_, fleurs) in OTHER.items()})
GOOGLE = ["en", "ko", "ja", "de", "fr", "hi", "es", "it", "pt", "ru", "ar", "zh"]
CER_ONLY = {"ko", "ja", "zh"}
# Written without spaces between words: spaces are left out of their character error rate.
UNSPACED = {"ja", "zh"}

PROMPT = "Transcribe exactly what the speaker says in this {language} recording, word for word. Write only the transcript."

# The speech recognition prompt in the Gemma 4 E4B model card (Best Practices, Audio).
GOOGLE_PROMPT = """Transcribe the following speech segment in {language} into {language} text.

Follow these specific instructions for formatting the answer:
* Only output the transcription, with no newlines.
* When transcribing numbers, write the digits, i.e. write 1.7 and not one point seven, and write 3 instead of three."""

INSTRUCTIONS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "app", "src", "main", "assets", "instructions.json")


def correct_prompt(language, heard):
    """The app's instruction for Gemma correcting Omnilingual's transcript ([heard]) of [language]."""
    ins = json.load(open(INSTRUCTIONS, encoding="utf-8"))
    return ins["transcribe"].replace("{language}", language) + ins["transcribeCorrect"].replace("{heard}", heard)


def normalize(text):
    t = unicodedata.normalize("NFC", text.lower())
    t = "".join(" " if unicodedata.category(c)[0] in "PS" else c for c in t)
    return " ".join(t.split())


def edits(ref, hyp):
    """Levenshtein distance between two sequences."""
    prev = list(range(len(hyp) + 1))
    for i, r in enumerate(ref, 1):
        cur = [i]
        for j, h in enumerate(hyp, 1):
            cur.append(min(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + (r != h)))
        prev = cur
    return prev[-1]


def read_wav(path):
    """A WAV file's first channel as floats, and its sample rate: 16-bit PCM or 32-bit float."""
    data = open(path, "rb").read()
    pos, fmt, samples = 12, None, None
    while pos + 8 <= len(data):
        cid, size = data[pos:pos + 4], int.from_bytes(data[pos + 4:pos + 8], "little")
        body = data[pos + 8:pos + 8 + size]
        if cid == b"fmt ":
            fmt = (int.from_bytes(body[0:2], "little"), int.from_bytes(body[2:4], "little"),
                   int.from_bytes(body[4:8], "little"), int.from_bytes(body[14:16], "little"))
        elif cid == b"data":
            samples = body
        pos += 8 + size + (size & 1)
    tag, channels, rate, bits = fmt
    if tag == 3 and bits == 32:
        values = list(array("f", samples[: len(samples) // 4 * 4]))
    elif tag == 1 and bits == 16:
        values = [x / 32768.0 for x in array("h", samples[: len(samples) // 2 * 2])]
    else:
        raise ValueError(f"Unsupported WAV format {tag}/{bits} in {path}")
    return values[::channels], rate


def sentences(fleurs_dir, count, digits=False):
    wavs = {os.path.basename(p): p for p in glob.glob(f"{fleurs_dir}/**/*.wav", recursive=True)}
    out = []
    for line in open(os.path.join(fleurs_dir, "test.tsv"), encoding="utf-8"):
        cols = line.rstrip("\n").split("\t")
        if len(cols) < 3 or cols[1] not in wavs or (not digits and any(c.isdigit() for c in cols[2])):
            continue
        out.append((cols[2], wavs[cols[1]]))
        if len(out) >= count:
            break
    return out


def run(models, fleurs_dir, code, count, out, approach="gemma", part="0", parts="1"):
    import sherpa_onnx
    import litert_lm

    name = {**{l.code: l.name for l in languages()}, **{c: n for c, (n, _) in OTHER.items()}}[code]
    asr_dir = glob.glob(f"{models}/sherpa-onnx-omnilingual-*")[0]
    asr = sherpa_onnx.OfflineRecognizer.from_omnilingual_asr_ctc(
        model=f"{asr_dir}/model.int8.onnx", tokens=f"{asr_dir}/tokens.txt", num_threads=4)
    engine = litert_lm.Engine(f"{models}/gemma-4-E4B-it.litertlm", backend=litert_lm.Backend.CPU(),
                              audio_backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
    greedy = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0, seed=1)

    rows = []
    # Google's prompt asks for numbers in digits, as FLEURS writes them: its sentences with digits are kept.
    chosen = sentences(fleurs_dir, 10**9 if count == "all" else int(count), digits=approach == "google")[int(part)::int(parts)]
    for text, wav in chosen:
        samples, rate = read_wav(wav)
        s = asr.create_stream()
        s.accept_waveform(rate, samples)
        asr.decode_stream(s)
        heard = s.result.text.strip()
        prompt = {"gemma": PROMPT, "google": GOOGLE_PROMPT}.get(approach, "").format(language=name) or correct_prompt(name, heard)
        started = time.time()
        if approach != "corrected" or heard:
            with engine.create_conversation(sampler_config=greedy) as c:
                o = c.send_message({"role": "user", "content": [
                    {"type": "audio", "path": wav}, {"type": "text", "text": prompt}]},
                    max_output_tokens=400)
            content = o.get("content")
            gemma = "".join(x.get("text", "") for x in content if isinstance(x, dict)) if isinstance(content, list) else str(content)
        else:
            gemma = ""
        rows.append({"ref": text, "omnilingual": heard, approach: gemma.strip(),
                     "gemma_seconds": round(time.time() - started, 1)})
        print(len(rows), "of", len(chosen), rows[-1]["gemma_seconds"], flush=True)
        # Written after every sentence, so a run cut short still reports what it did.
        json.dump({"code": code, "name": name, "fleurs": os.path.basename(fleurs_dir.rstrip("/")), "rows": rows},
                  open(out, "w", encoding="utf-8"), ensure_ascii=False, indent=1)


def rates(rows, model, code=None):
    w = c = wn = cn = 0
    for r in rows:
        ref, hyp = normalize(r["ref"]), normalize(r[model])
        w += edits(ref.split(), hyp.split())
        wn += len(ref.split())
        if code in UNSPACED:
            ref, hyp = ref.replace(" ", ""), hyp.replace(" ", "")
        c += edits(list(ref), list(hyp))
        cn += len(ref)
    return 100 * w / wn, 100 * c / cn


def summary(folder):
    # A language split across runs has a file for each part.
    merged = {}
    for p in sorted(glob.glob(f"{folder}/**/*.json", recursive=True)):
        r = json.load(open(p, encoding="utf-8"))
        merged.setdefault(r["code"], {**r, "rows": []})["rows"] += r["rows"]
    results = sorted(merged.values(), key=lambda r: r["name"])
    models = ["omnilingual"] + [m for m in ("gemma", "google", "corrected") if any(m in row for r in results for row in r["rows"])]
    titles = {"omnilingual": "Omnilingual", "gemma": "Gemma", "google": "Gemma, Google's prompt", "corrected": "Gemma correcting"}
    print("| Language | FLEURS | Sentences | " + " | ".join(f"{titles[m]} WER | {titles[m]} CER" for m in models) + " |")
    print("|---|---|---" + "|---|---" * len(models) + "|")
    under = {m: 0 for m in models}
    total = {m: [0, 0] for m in models}
    google = {m: {} for m in models}
    for r in results:
        cells = []
        for model in models:
            wer, cer = rates(r["rows"], model, r["code"])
            google[model][r["code"]] = cer if r["code"] in CER_ONLY else wer
            under[model] += wer < 5
            total[model][0] += wer
            total[model][1] += cer
            cells += [f"{wer:.1f}%", f"{cer:.1f}%"]
        print(f"| {r['name']} | {r['fleurs']} | {len(r['rows'])} | " + " | ".join(cells) + " |")
    n = len(results)
    print(f"| Average of languages | | {sum(len(r['rows']) for r in results)} | " +
          " | ".join(f"{total[m][0] / n:.1f}% | {total[m][1] / n:.1f}%" for m in models) + " |")
    print()
    print("Below 5% WER: " + ", ".join(f"{titles[m]} {under[m]} of {n}" for m in models) + ".")
    if all(c in merged for c in GOOGLE):
        print()
        print("Google's 12 (CER for Chinese, Japanese and Korean, WER for the rest; plain average): " +
              ", ".join(f"{titles[m]} {sum(google[m][c] for c in GOOGLE) / len(GOOGLE):.1f}%" for m in models) + ".")


if __name__ == "__main__":
    if sys.argv[1] == "run":
        run(*sys.argv[2:])
    elif sys.argv[1] == "summary":
        summary(sys.argv[2])
