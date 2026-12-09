# Speech recognition

## CTC

Connectionist Temporal Classification (Graves et al., 2006), the way both of Pedant's recognizers are
trained: Omnilingual ASR writes letters this way, and ZIPA writes sounds.

- **Frames.** The audio is cut into frames (20 ms each in ZIPA). In each frame, the network scores
  every symbol it knows, plus a blank. Pedant takes the highest-scoring one in each frame. The scores
  come from the network's learned weights, from that frame and the audio around it; there are no
  rules, dictionary or word list.
- **Blank** means "no new symbol starts here". It's used for silence and pauses, for the rest of a
  sound already written (a held "a" is usually "a" in one frame and blank in the following ones), and
  between two of the same symbol in a row. A sound that isn't any of the network's symbols isn't
  blank: it gets the closest symbol, sometimes with a low score.
- **Reading the frames.** Repeats merge and blanks are dropped: "t t t" reads as "t", "t _ t" as
  "t t", and "b b _ i i _ _ t" as "b i t".
- **Doubled sounds.** Two of the same sound in a row ("hot tea", Italian "tutto") come out as two only
  if the network scores the symbol, then blank, then the symbol again. It judges that from the audio,
  mostly the length of the sound for the speaker's pace, as learned in training. A doubled sound,
  especially across two words, often comes out as one.
- **Peaks.** Each sound tends to get one or two frames with a high score, and most frames are blank.

What makes it CTC:

1. Every frame picks one symbol, blank included, and the reading rule turns the frames into text.
2. Each frame's choice doesn't depend on the symbols already written. The network hears the audio
   around the frame, but not what it wrote before.
3. Training sums over every path of frames that reads as the right answer, so the training audio
   needn't mark which frame holds which sound.

Recognizers such as Whisper instead write one symbol at a time, each depending on what they've
already written, the way a language model writes text. That lets them predict what should come next,
which is how they correct grammar. A CTC model writes closer to what it heard, which suits grading.

ZIPA is trained with CR-CTC (consistency-regularized CTC): CTC, plus a term that makes it give the same
answer for two slightly altered copies of a recording.

## Goodness of pronunciation

Goodness of pronunciation (GOP) scores how strongly the audio supports each expected sound, from the
recognizer's scores in every frame rather than from the symbols it picks. Three ways of using ZIPA,
with the word "sheep" as the example (expected sounds ʃ i ː p; ZIPA writes the length mark as its
own symbol). Only the second and third are GOP.

**1. Pedant's sound comparison (not GOP).**

1. ZIPA's highest-scoring symbol in each frame is read as the sounds it heard, for example "ʃ i p".
2. These are lined up with the expected sounds "ʃ i ː p", as a spelling checker lines up two words.
3. A word's score is the share of its expected sounds that are missing or different; a mark that
   differs costs less than a whole sound.

Only ZIPA's top choice in each frame is used: a second choice almost as likely is lost.

**2. Forced alignment (classic GOP).**

1. The expected sounds are forced through ZIPA's frames in order, with blanks between them, along the
   path with the highest total score (Viterbi). Each expected sound gets its frames.
2. Each sound is scored in its frames by how far ZIPA's score for it falls below ZIPA's best symbol
   there: 0 when it was ZIPA's top choice, a large gap when ZIPA heard something else.
3. A word's score is the average over its sounds, or its weakest sound.

With ZIPA's narrow peaks (see [CTC](#ctc)), each sound's score rests on one or two frames, and speech
not in the expected sounds (hesitations, false starts) is pushed into the neighbouring words. Room
between words for any sound, at a cost per frame, lets that speech go unassigned.

**3. Alignment-free GOP.**

1. The forced path from method 2 is used only to find the word's frames, plus 3 frames either side.
2. In those frames, ZIPA's likelihood of "ʃ i ː p" is summed over every path that reads as it, not
   just the best one.
3. For each sound, the same is done with the sound swapped for each of the other symbols ("ʃ ɪ ː p",
   "ʃ e ː p"…) and with it dropped ("ʃ ː p").
4. The sound's score is how much more likely the expected version is than the most likely
   alternative: a large margin when it was clearly said, near 0 or below when another sound fits as
   well.
5. A word's score is the average over its sounds.

Summing over every path is what makes it alignment-free: the score doesn't rest on one path, which
suits a CTC model's peaks.

All three need the expected sounds, so they need to know what the learner meant to say. In Repeat
word and Repeat phrase, that's the phrase. In Free talk, it would come from a transcript of what was
said, such as Gemma's.

sherpa-onnx returns only the symbols ZIPA picks, not its scores in every frame. Methods 2 and 3 need
ZIPA's model run with ONNX Runtime directly, with the audio features sherpa-onnx computes: 80 mel
filterbank values per 10 ms, without dither, from audio in the range −1 to 1.

### What testing found on FLEURS

The speakers are native speakers reading aloud.

- **Said and unsaid words:** each recording scored against its own sentence, and against the sentence
  with an unrelated word swapped in or added. French, 120 sentences of up to 30 words: alignment-free
  GOP separated said from unsaid words about as well as Pedant's comparison (AUC 0.970 against 0.962
  for swapped-in words, 0.975 against 0.971 for added ones).
- **Marks dropped** from the expected and heard sounds made no difference: with the app's rule, 96%
  of correct sentences passed either way, and sentences with a swapped word went from 7% passing to
  6% (French, Spanish, German, English).
- **Articulatory distances (panphon)** in place of Pedant's table of close sounds, plain and weighted,
  and the table first with panphon for other pairs: with each set to fail 1 in 20 correctly said
  words, Pedant's table did as well or better in all 8 languages tested (French, Spanish, German,
  English, Hindi, Swedish, Turkish, Russian), and panphon weighted did worst in each.
- **Single-sound swaps:** recordings scored against expected sounds (espeak-ng's) with one sound
  swapped, as if the speaker had said the wrong one, in the same 8 languages. With each scorer set to
  fail 1 in 20 correctly said words:

  | Scorer | Swaps of pairs the table has no entry for (t/ʈ, d/ɖ, n/ɳ, l/ɭ, ʉ/u, ɯ/i), 2,105 | Swaps of pairs it groups (i/y, e/ø, s/ʂ), 962 |
  |---|---|---|
  | Pedant's table | 16% caught | 12% caught |
  | Marks dropped | 13% | 10% |
  | panphon, plain or weighted | 6% | 4% |
  | Table, then panphon | 5% | 4% |

  panphon's smaller costs let single-sound errors pass. And no scorer catches most of them: one wrong
  sound changes a word's score about as much as the normal variation between correctly said words.
  Catching them would need scoring each sound, not each word.

## Models

### Cohere Transcribe

Speech recognition from Cohere, open weights under Apache 2.0.

- **Versions:** Cohere Transcribe (cohere-transcribe-03-2026, March 2026, 2B parameters), and
  Transcribe 2 (2B) with Transcribe 2 Nano (450M), reported in December 2026.
- **Languages:** 14: English, German, French, Italian, Spanish, Portuguese, Greek, Dutch, Polish,
  Arabic, Vietnamese, Mandarin Chinese, Japanese and Korean. 9 are Pedant's; Czech, Danish, Finnish,
  Hindi, Hungarian, Indonesian, Norwegian, Romanian, Russian, Slovak, Slovenian, Serbian, Swedish,
  Swahili, Turkish and Ukrainian aren't covered.
- **Design:** an encoder and a decoder (a Fast-Conformer encoder with more than 90% of the parameters,
  and a small Transformer decoder that writes the text), like Whisper rather than CTC (see [CTC](#ctc)).
- **Accuracy:** Cohere reports the lowest English word error rate among open models for Transcribe 2
  on the Open ASR Leaderboard (4.39%; a summary of the model card gives 4.97%).
- **Running it:** released for Hugging Face Transformers and vLLM. Community ONNX exports exist for
  the first 2B model; none was found for Nano, nor sherpa-onnx support.

Sources:
- https://cohere.com/blog/transcribe
- https://docs.cohere.com/changelog/transcribe-2
- https://huggingface.co/CohereLabs/cohere-transcribe-03-2026
- https://huggingface.co/blog/CohereLabs/cohere-transcribe-03-2026-release
- https://huggingface.co/OpenVoiceOS/cohere-transcribe-2b-onnx
