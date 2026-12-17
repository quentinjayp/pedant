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

## How grading was tested

The kinds of test run, compared with human graders and with known answers. Methods only.

**Data.**

- **Native read speech** (FLEURS, 8 or more languages): for checks with known right and wrong answers.

**1. Judging the level or band, against the examiners' scores.**

- **What Gemma judged from:** the human transcript, or the speech recognizer's transcript.
- **How Gemma was asked:**
  - the overall CEFR level;
  - a level for each aspect (range, accuracy, fluency, coherence);
  - yes or no to "B1 or above";
  - each aspect against the A2 description, on a 1–5 scale;
  - a checklist for each answer, scored in code with equal or fitted weights: yes/no items ("answers
    the question", "gives a reason", "links clauses" and others), and lists of linking words, errors
    and topic words.
- **Short answers only:** the first part's answers on their own.
- **Measures without Gemma:** speech rate (words per second of recording, per second of detected
  speech, and per stretch between pauses) and the share of words marked mispronounced. Each was
  tested on its own and combined with Gemma's judgement.
- **A second LLM judging blind,** for comparison.
- **Scored by:** exact level and within one level; rank correlation; AUC and leave-one-out accuracy
  at the A2/B1 line; and margins of error from resampling the tests.

**2. Mispronounced words, against the transcribers' marks.**

- **Scorers:**
  - Pedant's sound comparison;
  - classic goodness of pronunciation, with several ways of scoring a sound (against the best sound,
    its own score, the weakest sound in the word, the forced path against the free one), with and
    without room for hesitations between words;
  - alignment-free goodness of pronunciation;
  - extra sounds: sounds heard that no expected sound accounts for;
  - frames per sound.
- **Combinations:** scores added after putting them on the same scale; flagging a word if either
  scorer does; and weights fitted on half the tests, checked on the other half.
- **Where the expected words came from:** the human transcript (the ideal), Gemma's transcript of the
  audio, Omnilingual's, or Whisper's.
- **How close two sounds count as:** Pedant's table; marks dropped; panphon's articulatory
  distances, plain and weighted; and Pedant's table first, with panphon for other pairs.
- **Scored by:** AUC, and the share of real errors caught when 5%, 10% or 20% of correct words are
  flagged, with margins of error from resampling the tests.

**3. Transcribing, against the word-for-word human transcripts.**

- **Word error rate:** Omnilingual; Gemma hearing the audio; Whisper small and turbo; and
  transcripts combined from Gemma's and Omnilingual's, with ZIPA's sounds deciding between them.
- **Hidden errors:** how often a transcript writes the corrected form of a word the learner got
  wrong, the intended word for a mispronounced one, or leaves out repetitions.
- **Invented words:** words a transcript has where nothing was said, and which scorers find them.
- **Mishearings:** checking the recognizer's words against the dictionary and against word counts, for
  words that don't exist.
- **The learner's own line,** in their own language: native speech in 6 languages. Word error rate,
  names, and speed; and two ways of getting to the translation, compared on speed, the line's
  accuracy and the translation's (chrF against translations made by people): the recognizer, then
  Gemma translating, against Gemma hearing the recording and writing the line and the translation in
  one answer.
- **Robustness:** Gemma getting stuck repeating itself, and writing out its own instructions.

**4. Correcting grammar, against the human-corrected transcripts.**

- **What Gemma corrected,** with as few changes as possible: the fluent human transcript, its own
  transcript, and Omnilingual's.
- **Scored by:** single changes (errors caught, and correct words changed), and how far the text was
  from the human correction before and after.
- **A second LLM judging each change blind:** fixes the learner's error; fixes only a mishearing;
  acceptable but unnecessary; or wrong.

**5. Checks on native speech (FLEURS).**

- Each recording scored against its own sentence, and against the sentence with a word swapped in, a
  word added, another sentence, or the recording cut in half.
- One sound swapped (such as t/ʈ, n/ɳ, i/y, ɯ/i) in 8 languages.
- Scorers compared at the same rate of failing correctly said words.

**Throughout:** leave-one-out and held-out halves; margins of error from resampling tests; blind
judges; and samples balanced around the A2/B1 line.

## Transcription accuracy against Google's figures

Google's Gemma 4 technical report gives Gemma 4 E4B's FLEURS transcription error rates in 12
languages: English, Korean, Japanese, German, French, Hindi, Spanish, Italian, Brazilian Portuguese,
Russian, Arabic and Chinese. It uses CER for Korean, Japanese and Chinese and WER for the rest, and
their plain average, 0.075. The model card gives this as 0.08. The report doesn't say how the text
was normalized, which split was used, or what Gemma was told.

Pedant's transcripts (Omnilingual's, corrected by Gemma hearing the recording, as the app shows what
the learner said) were scored the same way on FLEURS's test split, with the Transcription accuracy
workflow (tools/transcription_accuracy.py):

- **Normalization:** lower-cased, punctuation and symbols turned to spaces. Spaces are left out of the
  CER for Chinese and Japanese.
- **Sentences:** those without digits, which can be written as words or figures.
- **Arabic:** Egyptian Arabic, FLEURS's only Arabic. The report doesn't say which it used.
- **Instruction:** the app's instruction for speech in one language (transcribe, not transcribeMixed).

| Language | Measure | Google: Gemma 4 E4B | Pedant: Omnilingual | Pedant: corrected by Gemma |
|---|---|---|---|---|
| English | WER | 6.5% | 17.8% | 5.3% |
| Korean | CER | 5.3% | 11.7% | 5.3% |
| Japanese | CER | 7.8% | 20.4% | 6.9% |
| German | WER | 6.1% | 15.1% | 4.5% |
| French | WER | 8.0% | 21.1% | 6.3% |
| Hindi | WER | 8.6% | 30.8% | 11.6% |
| Spanish | WER | 3.5% | 9.7% | 3.2% |
| Italian | WER | 3.2% | 9.9% | 2.5% |
| Portuguese | WER | 4.6% | 14.2% | 3.6% |
| Russian | WER | 6.8% | 26.6% | 5.8% |
| Arabic | WER | 16.2% | 23.2% | 10.8% |
| Chinese | CER | 13.6% | 17.5% | 10.2% |
| **Average** | | **7.5%** | **18.2%** | **6.3%** |

- **Corrected by Gemma against Google's figures:** lower in 10 languages, the same in Korean, higher
  in Hindi. Below 5% in 4 languages, against 3.
- **CER for every language** (the lower of the two in every case): the average is 3.5% corrected by
  Gemma and 8.1% for Omnilingual, with 8 of the 12 below 5% corrected by Gemma.
- **The 12 languages** are all ones with plenty of training data. In Pedant's other 17 languages,
  corrected by Gemma, WER ranged from 4.7% (Indonesian) to 24.1% (Hungarian), and was 48.4% in
  Serbian, where the transcript's script hasn't been checked against FLEURS's Cyrillic.

Gemma on its own, given the transcription prompt from Google's model card, was scored the same way on
the whole test split, including sentences with digits (the prompt asks for numbers as digits):

| Language | Measure | Google: Gemma 4 E4B | Gemma 4 E4B, Google's prompt |
|---|---|---|---|
| English | WER | 6.5% | 7.1% |
| Korean | CER | 5.3% | 6.0% |
| Japanese | CER | 7.8% | 7.7% |
| German | WER | 6.1% | 6.1% |
| French | WER | 8.0% | 7.7% |
| Hindi | WER | 8.6% | 17.0% |
| Spanish | WER | 3.5% | 4.3% |
| Italian | WER | 3.2% | 3.3% |
| Portuguese | WER | 4.6% | 4.8% |
| Russian | WER | 6.8% | 6.3% |
| Arabic | WER | 16.2% | 13.4% |
| Chinese | CER | 13.6% | 22.8% |
| **Average** | | **7.5%** | **8.9%** |

- **Gemma on its own against Google's figures:** lower in 4 languages (Japanese, French, Russian,
  Arabic), the same in German, higher in 7. Below 5% in 3 languages, the same 3 as Google's.
- **The same scoring** gives Gemma on its own 8.9%, above Google's 7.5%, and Omnilingual corrected by
  Gemma 6.3%, below both.

Sources:
- https://arxiv.org/html/2607.02770 (Gemma 4 Technical Report, Table 7)
- https://huggingface.co/google/gemma-4-E4B

## The same models on different machines

- **How Gemma picks each word:**
  - **Argmax** (the single most likely word; top-k 1, temperature 0): transcribing and correcting
    transcripts, in the app (Tutor.kt) and in the transcription and evals tests
    (tools/transcription_accuracy.py, tools/evals.py).
  - **Sampling** (top-k 40, top-p 0.95, temperature 0.7): the tutor's replies in the app, and the band
    conversations test, which used a fixed seed for each turn (tools/band_conversations.py).
- **Two builds of ONNX Runtime, measured:** on 27 French and English clips, the app's ONNX Runtime
  (through its JVM package on a computer) against sherpa-onnx's Python package. ZIPA heard 9 of 1,959
  sounds differently, each a close call between two sounds that rounding moved. Omnilingual wrote 62
  of 2,571 characters differently, most in one 63-second clip.
- **Not measured:** Gemma's output on a phone's ARM processor against a computer's x86 one. With
  argmax, only a near-tie that rounding tips can change a word, and the rest of the answer then
  follows from it.

## What the recognizers were trained on

A recognizer is unusually confident on audio it was trained on, so a scorer trained on that audio
would learn the wrong lesson from its confidence (ROADMAP.md, "Overlap with the recognizers").

- **ZIPA** ([paper](https://arxiv.org/abs/2505.23170)): IPAPack++, 17,132 hours in 88 languages, from
  IPAPack, Common Voice 16.0, LibriSpeech, MLS, FLEURS, Aishell-1, crowd-sourced Javanese, Sinhala
  and Bengali, IISc-MILE Tamil, and two Kazakh corpora, keeping "only the train split of the original
  datasets". Plus 11,851 hours labelled by the model itself (noisy student training) from
  VoxLingua-107 and MMS ulab v2. L2-ARCTIC, Buckeye and DoReCo were used to test it, not train it.
- **Omnilingual** ([paper](https://arxiv.org/abs/2511.09690)): public sets including ALFFA,
  LibriSpeech, CSS10, Common Voice v22, VoxPopuli, VoxLingua-107, RuLS, MLS, NPSC, FLEURS and
  NaijaVoices, with no splits named; plus "an internal dataset of publicly available speech
  recordings paired with transcriptions", licensed sets (IARPA Babel), partners' data and its own
  commissioned recordings of native speakers. It reports results on FLEURS's dev and test splits. No
  learner speech is described.

**The sets Pedant plans to use:**

| Set | ZIPA | Omnilingual |
|---|---|---|
| FLEURS | Train split | Yes (splits not named; results reported on dev and test) |
| MLS | Train split | Yes |
| Common Voice | 16.0, train split | v22 |
| VoxPopuli | No | Yes |
| ALFFA (Swahili) | No | Yes |
| CSS10 | No | Yes |
| NST, CoRal, IndicVoices, ISSAI, OpenTTS Ukrainian | No | No |
| speechocean762, ICNALE, Speak & Improve | No | No |
| L2-ARCTIC | Tested on, not trained on | No |

Omnilingual's internal dataset isn't itemised, so any public set could be in it.

**Left if everything a recognizer was trained on were removed:**

- **ZIPA's removed:**
  - native speech: FLEURS's and MLS's dev and test splits, Common Voice's dev and test splits and
    clips added after 16.0, and VoxPopuli, NST, CoRal, IndicVoices, ISSAI, ALFFA, CSS10 and OpenTTS;
  - learner speech: all of it.
- **Omnilingual's removed:**
  - native speech: FLEURS's dev and test splits (if held out, as its reported results suggest),
    Common Voice clips added after v22, and NST, CoRal, IndicVoices, ISSAI and OpenTTS;
  - learner speech: all of it.
- **Both removed:** the same as Omnilingual's.
  - Native speech of its own: Danish, Norwegian and Swedish (NST; CoRal for Danish), Hindi
    (IndicVoices), Turkish (ISSAI), and Ukrainian (OpenTTS, a few voices).
  - Every language: FLEURS's dev and test splits, and Common Voice clips added after v22.
  - Lost: MLS (8 languages), VoxPopuli (13), ALFFA and CSS10. For the other 19 languages, only
    FLEURS's dev and test splits and new Common Voice clips are left.
  - Learner speech: all of it, for training (speechocean762, L2-ARCTIC, ICNALE) and testing
    (Speak & Improve and the others), though ZIPA's published results on L2-ARCTIC came from testing
    on it.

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
