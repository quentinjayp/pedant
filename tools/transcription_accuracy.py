"""
How accurately Omnilingual (the app's speech recognizer) and Gemma 4 E4B transcribe native speech: word
and character error rates on FLEURS (Google, CC BY), people reading Wikipedia sentences, in each of the
app's languages. Run by the Transcription accuracy workflow; see it for the downloads.

    python3 tools/transcription_accuracy.py run <models dir> <fleurs dir> <app language code> <count> <out.json>
    python3 tools/transcription_accuracy.py summary <dir of out.json files>

The first <count> sentences of FLEURS's test split without digits are used (digits can be written as
words or figures, both right). Before scoring, both sides are lower-cased, and punctuation and symbols
become spaces. Error rate = (substitutions + deletions + insertions) / words (or characters, spaces
included) of FLEURS's own transcripts, over all the sentences together.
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

PROMPT = "Transcribe exactly what the speaker says in this {language} recording, word for word. Write only the transcript."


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


def sentences(fleurs_dir, count):
    wavs = {os.path.basename(p): p for p in glob.glob(f"{fleurs_dir}/**/*.wav", recursive=True)}
    out = []
    for line in open(os.path.join(fleurs_dir, "test.tsv"), encoding="utf-8"):
        cols = line.rstrip("\n").split("\t")
        if len(cols) < 3 or cols[1] not in wavs or any(c.isdigit() for c in cols[2]):
            continue
        out.append((cols[2], wavs[cols[1]]))
        if len(out) >= count:
            break
    return out


def run(models, fleurs_dir, code, count, out):
    import sherpa_onnx
    import litert_lm

    name = {l.code: l.name for l in languages()}[code]
    asr_dir = glob.glob(f"{models}/sherpa-onnx-omnilingual-*")[0]
    asr = sherpa_onnx.OfflineRecognizer.from_omnilingual_asr_ctc(
        model=f"{asr_dir}/model.int8.onnx", tokens=f"{asr_dir}/tokens.txt", num_threads=4)
    engine = litert_lm.Engine(f"{models}/gemma-4-E4B-it.litertlm", backend=litert_lm.Backend.CPU(),
                              audio_backend=litert_lm.Backend.CPU(), max_num_tokens=4096)
    greedy = litert_lm.SamplerConfig(top_k=1, top_p=1.0, temperature=0.0, seed=1)

    rows = []
    for text, wav in sentences(fleurs_dir, int(count)):
        samples, rate = read_wav(wav)
        s = asr.create_stream()
        s.accept_waveform(rate, samples)
        asr.decode_stream(s)
        started = time.time()
        with engine.create_conversation(sampler_config=greedy) as c:
            o = c.send_message({"role": "user", "content": [
                {"type": "audio", "path": wav}, {"type": "text", "text": PROMPT.format(language=name)}]},
                max_output_tokens=400)
        content = o.get("content")
        gemma = "".join(x.get("text", "") for x in content if isinstance(x, dict)) if isinstance(content, list) else str(content)
        rows.append({"ref": text, "omnilingual": s.result.text.strip(), "gemma": gemma.strip(),
                     "gemma_seconds": round(time.time() - started, 1)})
        print(len(rows), rows[-1]["gemma_seconds"], flush=True)
    json.dump({"code": code, "name": name, "fleurs": os.path.basename(fleurs_dir.rstrip("/")), "rows": rows},
              open(out, "w", encoding="utf-8"), ensure_ascii=False, indent=1)


def rates(rows, model):
    w = c = wn = cn = 0
    for r in rows:
        ref, hyp = normalize(r["ref"]), normalize(r[model])
        w += edits(ref.split(), hyp.split())
        wn += len(ref.split())
        c += edits(list(ref), list(hyp))
        cn += len(ref)
    return 100 * w / wn, 100 * c / cn


def summary(folder):
    results = sorted((json.load(open(p, encoding="utf-8")) for p in glob.glob(f"{folder}/**/*.json", recursive=True)),
                     key=lambda r: r["name"])
    print("| Language | FLEURS | Sentences | Omnilingual WER | Omnilingual CER | Gemma WER | Gemma CER |")
    print("|---|---|---|---|---|---|---|")
    under = {"omnilingual": 0, "gemma": 0}
    for r in results:
        cells = []
        for model in ("omnilingual", "gemma"):
            wer, cer = rates(r["rows"], model)
            under[model] += wer < 5
            cells += [f"{wer:.1f}%", f"{cer:.1f}%"]
        print(f"| {r['name']} | {r['fleurs']} | {len(r['rows'])} | " + " | ".join(cells) + " |")
    print()
    print(f"Below 5% WER: Omnilingual {under['omnilingual']} of {len(results)}, Gemma {under['gemma']} of {len(results)}.")


if __name__ == "__main__":
    if sys.argv[1] == "run":
        run(*sys.argv[2:7])
    elif sys.argv[1] == "summary":
        summary(sys.argv[2])
