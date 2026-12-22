# Implementation plan: the pronunciation scorer and the band scorer

How Claude's implementation gets built: code, calculations, models, order of work. What's being built
and why is in [scorers.md](scorers.md). Nothing here is built yet. Gemini builds its own from
scratch, features included; nothing below is meant to be shared with it.

Claims are marked where it matters: **measured** (run on the data on 2026-12-22 unless dated
otherwise), **from source** (read in the paper or code named), or **untested** (a design choice whose
test is given).

## 1. What was checked first

| Finding | Value | How |
| --- | --- | --- |
| speechocean762's official split | 2,500 + 2,500 recordings; 125 + 125 speakers, none shared; 47,076 + 47,369 sounds; 5.6 hours; at most 46 sounds a recording | Measured |
| Sentences in both halves | 52 of the test half's 2,500 recordings | Measured |
| Badly said sounds are rare | 4.2% of training and 3.0% of test sounds score 0.5 or less out of 2; about 80% score exactly 2 | Measured |
| ZIPA's goodness of pronunciation alone | PCC 0.402 (LPP) and 0.370 (LPR) for each sound, fitted on the training half | Measured 2026-12-15; the analysis was run again on the saved features and gave the same |
| How many frames ZIPA gives a sound | 1 for 75% of symbols, 2 for 25%; 83% of all frames are blank | Measured, on 148 training recordings |
| Languages in both NST and MLS | None | ROADMAP.md: NST is Danish, Norwegian, Swedish; MLS is eight others |
| Sounds with no expert-scored data | 5% (Indonesian, Swahili) to 32% (Hindi) of the symbols in a language's lesson phrases aren't among speechocean762's; 17% for French, 21% for German | Measured, espeak-ng's reading of app/src/main/assets/lessons |
| espeak-ng symbols ZIPA has no token for | ɡ, ɚ, ᵻ, ɫ, ε, and ç once it's split into c and a cedilla; also stray ?, " and ^ in Danish, German and Russian | Measured, with this computer's espeak-ng; the app's build may differ |
| What GOPT gets from knowing which sound is expected | PCC 0.612 with it, 0.512 without | From source: [paper](https://arxiv.org/abs/2205.03432), table 2 |
| How GOPT's results were reported | The last epoch, averaged over 5 runs; not the epoch best on the test half | From source: the paper, and collect_summary.py in [its code](https://github.com/YuanGongND/gopt) (BSD-3-Clause) |

## 2. Where scorers.md can't be followed as written

Each of these is a fault in scorers.md, some carried over from ROADMAP.md, with what this
implementation does instead.

1. **Sound length can't be read from the alignment.** scorers.md asks how long each sound lasted. ZIPA
   marks a sound with one or two frames and leaves the rest blank, so a held vowel and a clipped one
   both get about one frame. **Instead:** the spacing between a sound's mark and its neighbours'
   (section 5, features 9–10).
2. **The overlap check has no language to run on.** It compares NST with MLS "in the languages both
   cover", and there are none. **Instead:** FLEURS's train split against its test split, in the same
   language (section 6).
3. **FLEURS's dev and test splits are both kept for testing and offered for training.** **Instead:**
   dev trains, test tests.
4. **L2-ARCTIC is both trained on and held out.** **Instead:** testing only. It's the only other set of
   real, hand-marked sound errors, and it has six first languages where speechocean762 has one.
5. **"The gap to ZIPA's best competing sound" is LPR again.** **Instead:** alignment-free goodness of
   pronunciation (stt.md, method 3), which measures something LPR doesn't.
6. **One regression per sound can't score a sound it never saw.** The French "u" or the German "ch"
   has no expert scores to fit. **Instead:** one regression shared by all sounds, with adjustments by
   kind of sound (section 7).
7. **"Pauses inside clauses" needs clauses.** Omnilingual writes no punctuation. **Instead:** mean
   length of run and pause rate, which need none; docs/research/bands.md has mean length of run and
   speech rate as the measures most consistently tied to level.
8. **25 languages.** Four can't be learned in the app at present (Slovak, Slovenian, Hungarian,
   Romanian). **Instead:** the 21 that can.
9. **Everything on a desktop.** speechocean762 and both recognizers take 1.3 GB, and have already been
   run in a cloud session. **Instead:** stages A to C can run in either; stage D onwards needs the
   desktop's disk.

## 3. Layout

```
settings.gradle.kts            + include(":scorer")
app/src/main/java/com/pedant/app/
  SoundUnits.kt                symbols: espeak-ng's and ARPAbet's to ZIPA's; grouping into sounds
  CtcAlign.kt                  forced alignment; alignment-free likelihoods
  SoundFeatures.kt             section 5's features, from FrameScores
  SpeechTiming.kt              section 8's timing features
  PronunciationScorer.kt       runs the trained scorer (stage F)
scorer/                        a plain Kotlin/JVM program; no Android SDK needed
  build.gradle.kts             compiles the files above, with FrameScores, Fbank, OnnxModel,
                               Matching, Words and Phonemizer, straight from app/src/main
  src/main/kotlin/Extract.kt   reads recordings, writes features
  src/test/kotlin/             tests in section 9
scorer/train/                  Python: training and evaluation only
  requirements.txt  data.py  path1.py  path2.py  band.py  evaluate.py
scorer/results/                reports, committed; no audio, features or learner text
```

**Kotlin for the features, Python for the training.** The scorer is only right on the phone if the
phone computes exactly what it was trained on. With one implementation there's nothing to keep in
step. The six app files to be reused import nothing from Android (measured);
Matching.kt's alignment is private and has to be opened up to them. Phonemizer.kt needs
espeak-ng built for the computer: a small addition to app/src/main/cpp/CMakeLists.txt, which already
builds a test program for Linux from the same source.

Python: torch 2.2.2 and numpy 1.26, with scipy, pandas, pyarrow and panphon. Features and downloads
live outside the repository, at the path in `PEDANT_SCORER_DATA`.

## 4. From text to expected sounds (SoundUnits.kt)

1. **Get symbols.** From espeak-ng through Phonemizer.kt. For speechocean762 and L2-ARCTIC, from their
   own ARPAbet sounds, since those are what the experts scored; the table is the one used on
   2026-12-15 (AH unstressed to ə, ER to ə˞ or ɜ˞, AY to a ɪ, and so on).
2. **Make them ZIPA's.** ɡ to g, ɚ to ə ˞, ᵻ to ɪ, ɫ to l ˠ, ε to ɛ; c and a cedilla joined back into ç; marks
   ZIPA has no token for dropped (◌̯ ◌̝ ◌̊). The stray ?, " and ^ are looked into first, with the app's
   own espeak-ng. Anything else unknown fails the recording, and is counted in the report rather than
   skipped quietly.
3. **Group into sounds.** A letter with the marks after it (tʰ, ɛ̃, iː) is one sound. So are the
   affricates (tʃ, dʒ, ts, dz, tɕ, dʑ, tʂ, dʐ, pf) and, for English, the diphthongs, so a sound here is
   the thing an expert scored.
4. **Describe each sound** by its articulation: panphon's features (MIT licence) for its first and last
   letters. This is how the scorer is told which sound is expected.

**Why articulation and not a list of sounds.** Knowing the expected sound is worth 0.10 PCC to GOPT.
GOPT learns a separate entry for each of 39 English sounds, so /y/ would arrive as an entry it never
trained. Described by articulation, /y/ sits next to /i/ and /u/, which it did train on. **Untested;
the test is in section 7.** (stt.md found panphon worse than Pedant's table for judging how close two
sounds are. This is a different use: describing one sound to a model.)

## 5. Features for each sound (SoundFeatures.kt)

Every recording goes through the app's own `zipaInput` (a quarter second of silence either side)
before ZIPA. `L[t][s]` is a model's log probability of symbol `s` in frame `t`.

**Forced alignment.** Viterbi over the expected symbols with optional blanks between them, blanks
required between two identical symbols. If there are fewer frames than symbols, the recording is marked
unscorable.

| # | Feature | Calculation |
| --- | --- | --- |
| 1 | LPP | Mean of `L[t][expected]` over the sound's frames; mean over its symbols |
| 2 | LPR | LPP less the best non-blank symbol's, over the same frames |
| 3 | Spread | Entropy of the non-blank symbols in those frames |
| 4 | Substitution margin | Alignment-free: the CTC likelihood of the expected symbols in a window, less the best likelihood with this sound swapped for another |
| 5 | Deletion margin | The same, against this sound left out |
| 6 | How far off the competitor is | Articulatory distance from the expected sound to the best swap in 4 |
| 7 | Heard as expected | 1 if ZIPA's top choices, lined up as Matching.kt does, have this sound |
| 8 | Comparison cost | Matching.kt's cost for that pair: 0, 0.3, 0.35, 0.5 or 1 |
| 9 | Spacing | Log of the time from midway to the previous sound to midway to the next, capped at 400 ms so a pause isn't read as a long sound |
| 10 | Spacing against native speech | 9, less the utterance's median, then in units of the spread native speakers show for that kind of sound in that language (FLEURS dev) |
| 11–12 | Omnilingual's LPP and LPR for the word | Letters aligned the same way; the word's value is given to each of its sounds |
| 13 | Omnilingual heard the word | 1 or 0, from Matching.kt |
| 14 | Place in the word | First, middle, last or only (three 0/1 columns) |

- **The window for 4 and 5** is the sound's frames, its neighbours' and 3 more either side, with the
  neighbours kept in the expected string. Swaps are tried against the symbols the language uses, not
  all 127, which keeps the cost down on the phone.
- **Omnilingual works in letters,** and letters don't line up with sounds ("eau" is one), so 11–13 are
  per word.
- **Scaling:** each column is centred and scaled using the training half of speechocean762 only.
- **A second set, for comparison only:** LPP and LPR against each of the 37 symbols English uses, the
  nearest thing to the 84 Kaldi numbers GOPT was given. It can't ship: its columns mean English sounds.

**Output:** one row per sound (dataset, language, speaker, recording, word, sound, features, labels),
gzipped JSON lines.

## 6. Order of work

Each stage ends with a report in scorer/results/ and a stop, so it can be looked at before the next.

**Stage A: extraction, proved on speechocean762.**
1. The `:scorer` module, SoundUnits.kt, CtcAlign.kt, SoundFeatures.kt, Extract.kt.
2. Without `zipaInput`'s silence, features 1, 2, 11 and 12 must reproduce the earlier Python results:
   0.402 and 0.370 for sounds, 0.295 and 0.283 for words, each within 0.005.
3. Then with the silence, as the app has it, and report what changes.

**Stage B: Path 2 and Path 1 on speechocean762** (section 7). First GOPT on the 37-symbol set, to see
that the training code gives results in the range of the published ones; then both paths on the
features that can ship.

**Stage C: does it work the way the app will use it?** Three checks on data already here:
1. **espeak-ng's expected sounds** in place of the experts' ARPAbet, matched back to the scored sounds.
   The app only has espeak-ng's, so this is the number that counts for the app.
2. **Sounds it never trained on:** section 7.
3. **What each feature adds:** drop one group at a time.

**Stage D: other languages** (desktop).
1. **Overlap check:** 100 recordings from FLEURS's train split and 100 from its test split, in each of
   the 21 languages. ZIPA was trained on the first and not the second; same readers' setup, same
   language. Report the difference in features 1–5 with confidence intervals. Omnilingual's paper
   doesn't name the FLEURS splits it trained on, so for Omnilingual this shows a difference only if it
   left the test split out.
2. **Extract FLEURS dev and test** for the 21 languages, one language at a time, deleting audio after.
   Recordings whose text has digits are left out, as espeak-ng may read them differently from the
   speaker.
3. **Native spacing** (feature 10) from FLEURS dev.
4. **Train with native speech added,** then compare with stage B on speechocean762 and on FLEURS test.

**Stage E: the band scorer** (section 8), once its data has been obtained.

**Stage F: in the app** (section 10).

**Time.** Running both recognizers over speechocean762's 5.6 hours took about 45 minutes on 4 cloud
processors, some 7 hours of audio an hour. FLEURS dev and test for 21 languages is roughly 110 hours
of audio by the roadmap's sizes, so about 15 hours at that speed, before the alignment-free features,
whose cost isn't measured. Training is minutes.

## 7. The pronunciation scorer

**Labels.** Sounds 0–2 as the experts gave them; words' and sentences' 0–10 divided by 5, as GOPT does.
speechocean762 only has all three; elsewhere the missing ones are left out of the loss.

**Choosing settings.** Everything is chosen by 5-fold cross-validation on speechocean762's training
half, split by speaker. The test half is run for the reports in stages B, C and D, and never used to
choose. (It isn't untouched: the results in section 1 were measured on it.)

### Path 2: linear

- **Sounds:** ridge regression on the features, their squares (goodness of pronunciation needs a curve:
  0.138 raw against 0.402 fitted), and the features multiplied by kind of sound (stop, fricative,
  affricate, nasal, liquid or glide, front vowel, other vowel). A separate adjustment for each trained
  sound is pulled towards zero, so a sound with little data, or none, falls back to its kind.
- **Words:** ridge on the mean and lowest of its sounds' scores, the share under 1, its number of
  sounds, and features 11–13.
- **Sentences:** the same on its words' scores, plus section 8's timing, for each of accuracy, fluency,
  prosody and total. Completeness is left out: GOPT itself reaches 0.155.
- Word and sentence models are trained on scores predicted across the folds, not on scores the sound
  model gave its own training data.

### Path 1: GOPT

- **As published** (from source): 3 transformer layers of 24 dimensions, 1 head; learned positions;
  five sentence tokens; a separate output for each score. Squared error, equal weights for sounds,
  words and sentences. Adam, rate 0.001, halved every 5 epochs from the 20th, batches of 25, 100 epochs.
  Five runs with fixed seeds; the last epoch; mean and spread reported.
- **Changed:**
  - the input is section 5's features;
  - the expected sound comes in by its articulation;
  - positions are computed (sinusoidal), not learned for 50 places, as sentences in the band data run
    longer than speechocean762's 46 sounds;
  - padding is masked in the attention, which the published code doesn't do.
- Each change is also run alone, so a drop can be traced.

### Sounds never trained on

The closest test of other languages that English data allows. Split the 39 sounds into groups of
similar size, each mixing kinds. For each group, train with its scores hidden, then score only those
sounds. Report PCC beside the same sounds' PCC when trained on. Run for both paths, with articulation
and with GOPT's list of sounds. If hidden sounds score no better than fitted LPP alone, the scorer
isn't ready to grade other languages' own sounds, and the report says so.

### Native speech and made-up errors (stage D)

- **Native speech:** every sound labelled 2.
- **Made-up errors:** the audio stays, and the expected text changes: a sound swapped (half for a near
  one, half for any), labelled 0. About 4% of sounds, matching the training half's share of badly said
  sounds, so the scorer doesn't come to expect more errors than there are.
- **The risk:** every FLEURS recording is good and many speechocean762 ones aren't, so a model could
  learn to tell the recordings apart instead of the pronunciation. So the same made-up errors go into
  speechocean762's well-said sounds too, and the report compares the scores of well-said English
  sounds in the two sets, which should be close.

### What's reported

- **speechocean762 test half:** PCC and squared error for sounds; PCC for words and sentences. Beside
  them GOPT's 0.612 and 0.533, and ZIPA's 0.402. Also, for finding badly said sounds (0.5 or less): the
  area under the precision-recall curve, as PCC with 80% of sounds at the top score says little about
  those.
- **L2-ARCTIC:** how well scores separate sounds marked wrong from sounds marked right, by first
  language.
- **FLEURS test, each language:** the share of native sounds scored under 1 (false alarms), and the
  share of made-up errors caught.
- 95% intervals by resampling speakers. FLEURS lists no speakers, so there by recording.
- Every prediction is saved (recording, sound, score), so any comparison can be made afterwards.

**The comparison between paths, and the margin, are the user's** (section 11). The reports give the
difference and its interval for every measure, and no verdict.

## 8. The band scorer

**What its data allows.**
- ICNALE's bands are A2, B1_1, B1_2 and B2+. A scorer trained on them can't answer A1, or tell B2 from
  C1. Pedant's own line is between Basic (A1–A2) and Independent (B1–B2), which they do cover, so the
  main output is the probability of B1 or above, with the four bands beside it.
- The band belongs to the learner, from a test they sat, not to the recording.
- The recordings are answers to set prompts, so the words used follow the prompt. Folds are split by
  learner, and the report includes training on one prompt and testing on another.

**Text.** Omnilingual's transcript as heard, for training and in the app. Not ICNALE's human
transcripts, which the app won't have, and not Gemma's correction, which mends the learner's mistakes
and takes a median 5.8 seconds a sentence on a computer.

**Timing (SpeechTiming.kt),** from the frames already computed:
- a pause is a gap between the last mark of one word and the first of the next, over a threshold. The
  threshold is set on 200 recordings to agree best with Silero VAD's silences, then fixed;
- features: sounds a second with and without pauses, mean length of run (sounds between pauses),
  pauses a minute, mean pause, share of time silent.

**Transcript:** words, different words (as a moving average over 50 words, so length doesn't drive it),
mean word rarity, share of rare words, words between long pauses, and linking words from a short list
for each language. Rarity from [wordfreq](https://github.com/rspeer/wordfreq) (code Apache-2.0, data
CC BY-SA 4.0; no longer updated), as it covers every language here but Swahili, where CEFRLex covers
six and its English list has no licence found.

**Models.**
- **Baseline:** ordinal logistic regression on timing alone.
- **Path 2:** the same on timing, transcript, and the mean, spread and lowest fifth of the sentence
  scores. Penalty chosen by cross-validation.
- **Path 1:** GOPT's five sentence tokens, frozen, for each stretch of speech; one attention layer
  weighs and adds them up; joined with timing and transcript; ordinal output. Under 1,000 weights
  beyond the inputs' projection, with dropout, as there are far fewer learners than recordings.
- **All four combinations** of the two scorers.
- Texts without audio (NICT JLE, MERLIN, KOST, CzeSL) train the transcript part of Path 1 only, and
  only if adding them helps in cross-validation: written texts aren't speech.

**Long recordings** are cut at pauses into stretches of up to 20 seconds, the length ROADMAP.md plans for
long turns.

**Reported:** Spearman's ρ, quadratic weighted kappa, and accuracy at the Basic/Independent line, on
ICNALE's folds, Speak & Improve 2025, and the Global Rating Archive. Also ρ by minutes of speech used
(1, 2, 4), which the rolling range in DECISIONS.md needs.

**Not included:** swaps (no data has them), grammar, and Gemma's checks. English only: nothing here
shows that the band scorer works in another language.

## 9. Tests

In CI, without models or data:
- CtcAlign.kt against every path listed by hand on tiny made-up frames, for alignment and for
  likelihoods, including repeated symbols and too few frames;
- SoundUnits.kt: every symbol espeak-ng gives for every lesson phrase in the 21 languages becomes ZIPA
  symbols, with none unknown;
- the Kotlin scorer against Python's output on saved features, to 0.0001.

On a computer with the models:
- stage A's reproduction;
- spot checks: ten recordings' alignments printed with their sounds and times, read by eye.

On the phone (Settings, debug mode, beside the existing scores test): the same recording's features
against the computer's.

## 10. In the app

1. **ZIPA runs once,** directly, giving both the sounds heard and the frame scores, in place of
   sherpa-onnx for tries that are graded. FrameScores.greedy() already gives the same symbols.
2. **The scorer runs after it:** Path 2 as a table of weights in assets; Path 1 as an ONNX file through
   ort.c. Both are far smaller than the recognizers.
3. **First, only recorded in debug mode,** beside Matching.kt's result, changing nothing the learner
   sees.
4. **What the learner sees** isn't decided (section 11).
5. **The band** as in DECISIONS.md, Progress. Own-language words are left out of the pronunciation
   score.

## 11. Needed from the user

**Decisions:**
- the margin by which Path 1 has to beat Path 2;
- whether scores change what counts as right, or are only shown, or neither;
- whether scorers.md is corrected as in section 2. It's what Gemini's copy was made from.

**Data only the user can get,** as each needs a form or an agreement:
- L2-ARCTIC, for stage D;
- ICNALE's Spoken Monologues and Global Rating Archive, and Speak & Improve 2025, for stage E, which
  can't start without the first.

## 12. What could go wrong

- **It may miss GOPT's 0.612.** One ZIPA value reaches 0.402 where one Kaldi value reaches 0.25, which
  is promising, but fourteen features aren't 84, and no one has reported ZIPA under GOPT.
- **It may only work in English.** Every expert score for a sound is on English spoken by Mandarin
  speakers. Section 7's hidden-sounds test and L2-ARCTIC show part of this; no data here shows it for
  a learner of French.
- **ZIPA's own mistakes are in every feature.** Where ZIPA mishears a language's sound in native speech,
  the scorer will too. FLEURS's false alarms, language by language, show where.
- **Real rooms.** speechocean762 was recorded on phones held 20 cm away in a quiet room (its
  [paper](https://arxiv.org/abs/2104.01378)). Learners won't all do that. Stage F's debug recordings are
  the first look at real use.
