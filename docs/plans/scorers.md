# Plan: The pronunciation scorer and the band scorer

How the two scorers in ROADMAP.md ("Investigate training a pronunciation scorer and a band scorer")
get built, broken into steps. None of it is built yet. Each step says what it produces and what it's
meant to show. Where the roadmap leaves a choice open, the step says so instead of choosing.

Sources: ROADMAP.md (the item above), [docs/research/pronunciation-grading.md](../research/pronunciation-grading.md),
[docs/research/scorer-data.md](../research/scorer-data.md), [docs/research/stt.md](../research/stt.md)
and DECISIONS.md.

## What's built already

- Omnilingual's transcript and ZIPA's sounds heard (sherpa-onnx).
- ZIPA's and Omnilingual's log probability of every symbol in every frame (FrameScores.kt), not yet
  used for grading. Tests on a computer run the same code on ONNX Runtime's JVM package.
- Expected sounds from espeak-ng, and ZIPA's hearing of Piper as a second reference (Matching.kt).
- The sound comparison (Matching.kt): each word's sounds heard, its score from 0 to 1, the word
  Omnilingual heard in its place, and pass or fail.
- Silero VAD's speech and silence, used only to stop recording.
- Gemma's corrected transcript.

## Ground rules

- **Two scorers, built in order:** the pronunciation scorer first, then the band scorer on top of it,
  with the pronunciation scorer kept fixed.
- **Two paths for each:** Path 1 (GOPT; a pooling layer for the band) and Path 2 (linear models). The
  same inputs, splits and tests; only the model differs.
- **The rule for choosing is set before testing:** Path 2 is kept unless Path 1 beats it by a stated
  margin. The margin is written into this plan before any test result is seen. **Open:** the margin.
- **Splits by speaker:** no speaker is in both training and testing.
- **Test sets are never trained on:** the Speak & Improve Corpus 2025, ICNALE's Global Rating Archive,
  L2-ARCTIC, speechocean762's test half and FLEURS's dev and test splits.
- **Licences:** each dataset's terms are read on its own page before it's downloaded, and the date and
  terms are written down in scorer-data.md. Datasets whose terms forbid models are used for testing
  only.
- **Where it runs:** on a desktop computer with Claude Code, not a cloud session, as the downloads are
  too large for a cloud session's disk.
- **Only features are kept:** each dataset is downloaded, run through the recognizers, and only its
  features kept, in batches; the audio is deleted after.

## Step 1: Feature extraction

One program that turns a recording and its text into the scorers' inputs. Run on the desktop over the
datasets, and the same calculations later run in the app.

1. **The same features as the app.** The features have to match what the phone computes, or the
   scorer is trained on one thing and run on another. **Open:** write it in Kotlin on the JVM, reusing
   FrameScores.kt, Matching.kt and the phonemizer as the app's tests do, or in Python, checked against
   the app on a fixed set of recordings.
2. **Frame scores:** ZIPA's and Omnilingual's log probabilities for every frame, as FrameScores.kt
   computes them.
3. **Expected sounds:** espeak-ng's, from the target text, or from the transcript where there's none
   (ICNALE, NICT JLE, Free talk).
4. **Forced alignment:** the expected sounds lined up against ZIPA's frames, and the expected letters
   against Omnilingual's, by CTC forced alignment, as in the speechocean762 test in
   pronunciation-grading.md.
5. **For each sound:**
   - goodness of pronunciation: LPP (the expected sound's log probability) and LPR (how far it falls
     below the best competing sound), averaged over its frames;
   - the gap to ZIPA's best competing sound;
   - Omnilingual's confidence for the letters that line up with it;
   - how long it lasted;
   - whether ZIPA heard the expected sound (from the sound comparison).
6. **Native durations:** each sound's typical length in each language, from FLEURS's native speech, so
   a sound's length can be compared with it.
7. **For each word and sentence:** the sound comparison's results (Matching.kt).
8. **Timing, for the band scorer:** speech rate, pauses inside clauses and runs between pauses, from
   Silero VAD and the alignment. **Open:** the shortest silence counted as a pause, and how clause
   ends are found (both are tests in grading-tests.md).
9. **Transcript, for the band scorer:** vocabulary range, word rarity (CEFRLex, where a list's licence
   allows it), sentence variety and length, and linking.

**Check:** run on speechocean762 and compare ZIPA's fitted LPP and LPR with the earlier results (PCC
0.402 and 0.370 for each sound). They should come out the same.

## Step 2: The overlap check

Both recognizers were trained on FLEURS, MLS and Common Voice, and a recognizer is unusually confident
on audio it was trained on.

1. Extract features from NST (neither recognizer saw it) and from MLS's train split, in the languages
   both cover.
2. Compare the confidence on the two.
3. **If the gap matters:** train only on FLEURS's and MLS's dev and test splits and on Common Voice
   clips added after v22, plus the sets neither recognizer saw. **If it doesn't:** use the train
   splits as well.

**Open:** how large a gap "matters" is decided before the comparison is run.

## Step 3: The training data for the pronunciation scorer

1. **Native speech, marked correct:** FLEURS, Common Voice and the other native sets in ROADMAP.md, as
   Step 2 allows.
2. **Native speech with made-up errors:** an expected sound swapped, or a word changed, in FLEURS and
   Common Voice. The audio is unchanged; only the expected sounds are changed, so the audio no longer
   matches them.
3. **Learner speech scored by experts:** speechocean762's training half and L2-ARCTIC's training
   speakers. **Open:** whether L2-ARCTIC is used for training or kept for testing only; the roadmap
   says "held out from training" under the tests.

## Step 4: The pronunciation scorer

1. **Path 2:** a linear regression for each sound on its features, one for each word on its sounds'
   scores (average, lowest, how many fell below a threshold), and one for each sentence on its words'
   scores. Trained on speechocean762's experts.
2. **Path 1:** GOPT, retrained on these features in place of Kaldi's.
3. **Tested on:**
   - speechocean762's test half, against the bar: 0.612 for each sound and 0.533 for each word
     (GOPT on Kaldi features). ZIPA's GOP alone reaches 0.40 for each sound;
   - L2-ARCTIC's held-out speakers;
   - FLEURS's dev and test splits in all 25 languages, as correct speech (anything marked wrong is a
     false alarm) and with made-up errors (whether it catches them);
   - learner sets outside English, as their terms allow (ROADMAP.md lists them).
4. **Compared:** the two paths on the same recordings, with bootstrapped confidence intervals, under
   the rule in the ground rules.

**Open:** whether the bar is raised above GOPT's (ROADMAP.md, "Open: a higher bar").

## Step 5: The band scorer

1. **Inputs:** the pronunciation scorer's summary of each sentence, timing and transcript features.
2. **Baseline it has to beat:** logistic regression on the timing features alone.
3. **Path 2:** an ordinal logistic regression on the averaged sentence scores, timing and transcript.
4. **Path 1:** a pooling layer over the sentence summaries, with timing and transcript, and a band
   output.
5. **Trained on:** ICNALE's Spoken Monologues (audio, bands from each learner's test scores), and
   NICT JLE's transcripts, MERLIN, KOST and CzeSL (texts only, which train the band through the
   transcript features).
6. **Tested on:** the Speak & Improve Corpus 2025 and ICNALE's Global Rating Archive, which rate the
   recording itself.
7. **Compared:** the four combinations (Path 1 or 2 for each scorer), as in Step 4.

**Open, from ROADMAP.md:**
- Gemma's role: its yes/no checks and its probability for "B1 or above" as inputs, and Gemma as a
  labeller outside English. Both wait on a test of how well it agrees with people's levels.
- Swaps (words from the learner's own language put into the line): an input the band scorer would
  take, but no training data counts them, so its weight can't be learnt. Options: data that marks
  own-language words, a fixed rule outside the model, or leaving it out.
- Grammar: none of the inputs above measures it.
- Languages other than English: band-labelled speech exists only in English.

## Step 6: In the app

1. **The pronunciation scorer** runs on each phrase on the phone, straight away. Path 2's weights, or
   GOPT exported to ONNX, run on the ONNX Runtime the app already holds.
2. **The band scorer** runs rarely, over a whole stretch of speech. In Free talk, what the learner
   says is kept for grading and deleted once graded; the pronunciation scorer may run on each
   recording in a background job, and the band is judged in a background job or a grading run the
   learner starts.
3. **The band over time** follows DECISIONS.md (Progress): a rolling average shown as a range, moving
   up when the bottom of the range clears the band line, no moving down, and review suggested when
   the top falls below it.
4. **Own-language words** are left out of the pronunciation score.

**Check:** the features computed on the phone match the desktop's on the same recordings, before the
scorer is turned on.
