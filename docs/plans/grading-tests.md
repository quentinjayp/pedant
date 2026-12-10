# Plan: Grading tests

Tests still to run on ZIPA, Omnilingual, Gemma and speech detection, for grading words and judging the
band. Each names what it's meant to show. They run in three stages: fixes first, then each piece tuned at
its own job, then judging the band, the final goal, on the finished pieces.

## Stage 1: Fixes

- **When Omnilingual hears nothing.** Whether the word check stays fair when Omnilingual's transcript
  is empty or unusable, with ZIPA alone deciding.
- **GOP's clean-up settings.** Which cut-off, and whether leaving out hesitations ("uh", "um"), lets GOP
  remove the words a transcript made up without removing words that were said.

## Stage 2: The pieces

### Transcripts

- **GOP on Omnilingual.** Whether scoring how well the audio fits a word's spelling finds words that
  were never said, alongside ZIPA's GOP.
- **Changed words.** Whether the same score finds mispronunciations big enough to turn a word into
  another word.
- **Omnilingual in place of ZIPA.** Whether Omnilingual's GOP does what ZIPA's does, so that judging the
  band needs only Omnilingual and Gemma (ZIPA stays for grading words).

### Words

The word check is fitted for beginners; some of these ask whether it should be stricter at higher bands
(see "Investigate grading leniency by band" in ROADMAP.md).

- **Short words in a phrase.** Whether forgiving one extra sound on short words within a phrase, as is
  done for a word said on its own, stops false fails without letting real mispronunciations through.
- **Pass mark by band.** Whether a stricter pass mark for the sound comparison suits the Independent band.
- **Omnilingual's word match by band.** Whether a word Omnilingual heard should pass outright at Basic,
  but only ease the pass mark at Independent.
- **Short-word allowance by band.** Whether forgiving an extra sound on short words suits Basic but not
  Independent.
- **GOP per sound.** Whether scoring each sound, rather than each word, finds more pronunciation errors.
- **GOP and speaking speed.** Whether adjusting GOP for how fast the learner speaks makes it fairer.
- **GOP without short words.** Whether leaving out short function words ("the", "a") makes GOP a better
  measure.
- **Mispronunciations from two transcripts.** Whether Gemma, comparing its transcript with Omnilingual's,
  finds where words were mispronounced, on its own and with ZIPA confirming them.

### Fluency and intonation

- **Sentence ends from Gemma's transcript.** Whether its punctuation finds sentence ends well enough to
  count pauses inside sentences.
- **Pause length.** Which shortest silence counted as a pause makes pauses inside sentences best tell
  levels apart.
- **Pitch tracking.** Whether SwiftF0 follows a learner's pitch on a phone recording closely enough to
  measure intonation and stress (see "Prosody" in ROADMAP.md).
- **Word stress.** Whether pitch, loudness and length, measured from the recording, find a word stressed
  on the wrong syllable.
- **Intonation against the voice.** Whether comparing the learner's pitch across a phrase with Piper's
  finds intonation errors.
- **Question and statement endings.** Whether the pitch at the end of a phrase finds a question said
  with a statement's ending, and the reverse.

## Stage 3: Judging the band

- **Band from Omnilingual's transcript.** Whether Gemma judges the band as well from Omnilingual's
  transcript as from its own.
- **Side by side.** Whether Gemma judges the band better given its own transcript and Omnilingual's side
  by side.
- **GOP clean-up before judging.** Whether removing the words GOP finds were never said from Gemma's
  transcript makes its judgement of the band better.
- **Pass mark for level.** Whether a pass mark for the sound comparison other than the app's separates
  learners at different levels better.
- **Close sounds for level.** Whether the table of close sounds, built for grading words, needs changing
  to tell levels apart.
- **Worst words.** Whether a learner's worst-said words say more about their level than the average of
  all their words.
- **Intonation for level.** Whether intonation and stress tell levels apart.
- **Tie-break near the line.** Whether audio measures improve Gemma's judgement when used only for
  learners close to a band line.
- **Weight by task.** Whether audio measures count for more in some kinds of answer than in others.
