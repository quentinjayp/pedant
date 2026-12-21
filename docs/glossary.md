# Glossary

The terms used in Pedant's docs and code about pronunciation, speech recognition and judging a
learner's level, in alphabetical order. Each entry says what the term means, then, where it applies,
how Pedant uses it. Words in *italics* have their own entry.

## A

- **A0.** Pedant's name for the CEFR's level below A1, which the CEFR calls Pre-A1: learners with a
  few words and phrases. Pedant's lessons are planned around it; see docs/plans/a0-lessons.md.
- **A1, A2, B1, B2, C1, C2.** The six *CEFR* levels, from beginner (A1) to mastery (C2). "Plus" levels
  (A2+, B1+, B2+) sit between some of them. Pedant groups them into *bands*.
- **Accentedness.** How strongly a listener hears the influence of the speaker's own language. It's
  rated separately from *intelligibility* and *comprehensibility*, because a strong accent can still
  be easy to understand.
- **Acoustic model.** The part of a speech recognizer that maps audio to sounds or letters, as
  opposed to a *language model*, which knows which words tend to follow each other. Several
  commercial graders take their pronunciation score from their acoustic model's *likelihoods*.
- **ACTFL OPI.** The American Council on the Teaching of Foreign Languages' Oral Proficiency
  Interview: a spoken interview that finds the highest level a speaker sustains. See *oral exams*.
- **Alignment.** Lining up two sequences so that each item in one is paired with an item in the
  other, or left unpaired. Pedant lines up the sounds ZIPA heard with the *expected sounds* this way,
  as a spelling checker lines up two words (see *edit distance*). *Forced alignment* is a different
  kind: it lines up expected sounds with the audio's *frames*.
- **Alignment-free GOP.** A kind of *GOP* that sums a *CTC* model's probabilities over every path of
  *frames* that reads as the expected sounds, instead of resting on one path. Each sound's score is how
  much more likely the expected sounds are than the same sounds with that one swapped or dropped. Also
  called segmentation-free GOP (GOP-SF). In Pedant it's decided, not built, for finding words in a
  Free talk transcript that weren't said; see docs/research/stt.md.
- **ARPAbet.** A way of writing English phonemes in plain capital letters, with stress as a digit on
  each vowel ("K AE1 T" for "cat"). *CMUdict* uses it.
- **Articulatory features.** Properties of how a sound is made: voiced or not, where in the mouth,
  nasal or not, rounded or not, and so on. Two sounds that share most features are close. *panphon*
  gives sounds as lists of these features.
- **ASR.** Automatic speech recognition; see *recognizer*.
- **AUC (AUROC).** Area under the ROC curve: how well a score separates two groups (for example,
  words said correctly and words mispronounced) across every possible *pass mark*. 0.5 is chance and 1
  is perfect separation. It equals the chance that a random item from one group scores higher than a
  random item from the other.
- **Audio LLM.** An *LLM* that takes audio as well as text. Gemma 4 can, which is how "Gemma's
  transcript" of a recording is made. Audio LLMs tend to write what the speaker meant rather than
  what they said; see *hidden errors*.
- **Autoregressive.** A model that writes one symbol at a time, each depending on what it has
  already written, the way an *LLM* writes text. Whisper and other *encoder-decoder* recognizers work
  this way. Compare *CTC*.

## B

- **Band.** Pedant's grouping of the CEFR levels into three, using the CEFR's own names: Basic (A1
  and A2), Independent (B1 and B2) and Proficient (C1 and C2). The learner picks Basic or Independent
  for a conversation; Proficient is on the roadmap. Judging which band a learner is at is the goal of
  stage 3 of docs/plans/grading-tests.md.
- **Blank.** The extra symbol a *CTC* model can pick in a *frame*, meaning "no new symbol starts here".
  It covers silence, the rest of a sound already written, and the gap between two of the same symbol.
  See docs/research/stt.md.
- **Blind judging.** Having a second judge (a person or another LLM) score something without seeing
  the first judge's verdict, so it isn't swayed by it.
- **BPE.** Byte-pair encoding: a way of splitting text into *tokens* that keeps common words whole and
  breaks rare ones into pieces. A recognizer's confidence in a long word can then reflect how it was
  split rather than how it was said.
- **Broad and narrow transcription.** A broad transcription writes only the sounds that tell words
  apart (/pɪn/); a narrow one writes the detail of how they were said ([pʰɪn]). Wiktionary mixes the
  two, which makes its IPA a poor match for ZIPA's symbols.

## C

- **Calibration.** Setting a pass mark or other setting from real recordings, so that correct speech
  passes and wrong speech fails as often as intended. Pedant calibrates grading changes on *FLEURS*
  recordings with tools/calibrate_scoring.py.
- **Can-do statements.** Descriptions of what a learner at a level can do ("can ask for and give
  directions"). The CEFR's *descriptors* are written this way, and Pedant derives each band's task
  lists from them.
- **CAPT.** Computer-assisted pronunciation training: software that listens to a learner and gives
  feedback on their pronunciation. Pedant is a kind of CAPT, built into conversations.
- **CEFR.** The Common European Framework of Reference for Languages, from the Council of Europe. It
  describes six levels (A1 to C2) with scales for what speakers can do and how they sound. Pedant
  uses the 2020 *Companion Volume*. See docs/research/bands.md.
- **CER.** Character error rate: the share of letters a recognizer got wrong, counting letters
  swapped, dropped and added, against a correct transcript. Used for recognizers that write letters,
  such as Omnilingual.
- **CharsiuG2P.** A neural *G2P* model that turns a written word into IPA, in many languages. It's
  trained mostly on *WikiPron*, so its pronunciations trace back to Wiktionary.
- **chrF.** A score for a translation against translations made by people, from how many character
  sequences they share. Pedant's translation evals use it.
- **Close sounds.** Pedant's table of sounds similar enough to cost only part of a mistake when one is
  heard for the other: similar vowels, the various r sounds, voiced and unvoiced pairs. It's in
  Matching.kt. *panphon*'s distances were tested in its place and not adopted.
- **CMUdict.** The Carnegie Mellon University Pronouncing Dictionary: a large English pronunciation
  *lexicon* in *ARPAbet*, with stress on each vowel. It isn't built from Wiktionary.
- **Companion Volume.** The Council of Europe's 2020 update to the CEFR, with new descriptors for
  speaking, interaction, mediation and *phonological control*. Pedant's band research reads it.
- **Comprehensibility.** How much effort a listener needs to understand a speaker. The CEFR's
  phonology scale is built on this kind of effort.
- **Confidence.** How sure a recognizer is of a word or symbol, from its own probabilities. *CTC*
  models are often overconfident, giving high confidence to words that are wrong.
- **Corpus (plural corpora).** A collection of recordings or texts gathered for study, training or
  testing, usually with labels such as transcripts, levels or marked errors. *FLEURS*, *L2-ARCTIC* and
  *speechocean762* are corpora. A learner corpus holds learners' speech or writing.
- **CR-CTC.** Consistency-regularized CTC: *CTC* training plus a term that makes the model give the
  same answer for two slightly altered copies of a recording. ZIPA is trained this way.
- **CTC.** Connectionist Temporal Classification: a way of training a recognizer in which every
  *frame* picks one symbol or a *blank*, and repeats are merged and blanks dropped to give the text.
  Each frame's choice doesn't depend on what was already written, so a CTC model writes close to what
  it heard. Both of Pedant's recognizers, ZIPA and Omnilingual, are CTC models. See
  docs/research/stt.md.

## D

- **Deletion, insertion, substitution.** The three kinds of difference between what was expected and
  what was heard: a sound or word left out, one added, or one swapped for another. *Error rates* and
  *edit distance* count them.
- **DELF, DALF, DELE, Goethe-Zertifikat, TYS, TORFL, UKBI.** Official exams in French (DELF and DALF),
  Spanish (DELE), German (Goethe-Zertifikat), Turkish (TYS), Russian (TORFL) and Indonesian (UKBI),
  graded on or mapped to the CEFR. See *oral exams*.
- **Descriptor.** One statement on a CEFR scale describing a level ("Is generally intelligible
  throughout, despite regular mispronunciation of individual sounds"). Pedant's bands are built from
  the speaking descriptors.
- **Diacritic (mark).** A small symbol added to an IPA letter to change it: length (ː), nasal (◌̃),
  stress (ˈ), aspiration (ʰ) and others. ZIPA writes its most common marks as symbols of their own,
  and Pedant splits espeak-ng's IPA the same way. A mark that differs costs less than a whole sound.
- **Disfluency.** Anything that breaks the flow of speech: *filled pauses*, repetitions, false starts,
  and self-corrections.
- **Dither.** A tiny amount of random noise some audio tools add before computing *mel filterbank*
  features. ZIPA's features in Pedant are computed without it, and GOP would need to match.
- **Doubled sounds.** The same sound twice in a row, within a word (Italian "tutto", where it's called
  a geminate) or across two ("hot tea"). A CTC model writes two only if it puts a blank between them,
  so doubled sounds often come out as one.
- **DTW.** Dynamic time warping: lining up two recordings of different speeds by stretching and
  squeezing time, so that matching parts can be compared. Used to compare a learner's recording with
  a native or synthetic one, for sounds or for *intonation*.

## E

- **Edit distance.** The smallest total cost of the *deletions*, *insertions* and *substitutions*
  that turn one sequence into another. Pedant's sound comparison uses a weighted edit distance, where
  a close sound or a differing mark costs less than a different sound (Matching.kt).
- **Encoder and decoder.** An encoder turns audio into a sequence of internal representations; a
  decoder writes text from them. A *CTC* recognizer is an encoder with one layer on top that scores
  symbols per frame. An encoder-decoder recognizer such as Whisper adds an *autoregressive* decoder.
- **Epitran.** Hand-written rules that turn spelling into IPA, for many languages. MIT licensed, and
  not built from Wiktionary.
- **Error rate.** The share of items a system got wrong against a correct answer, counting
  *deletions*, *insertions* and *substitutions*. See *CER*, *PER*, *PFER* and *WER*.
- **Error ratio.** In Pedant, the share of a word's expected sounds that were missing or different,
  with close sounds and differing marks counting as part of a mistake. A word passes when its error
  ratio is under the *pass mark*.
- **espeak-ng.** A rule-based speech synthesizer that also turns text into phonemes, for over 100
  languages. Pedant compiles it into the app: its reading of the whole phrase, liaisons included, gives
  the *expected sounds* shown to the learner, and Piper is given the same phonemes to say. It's GPLv3,
  which is one reason Pedant is open source.
- **Evals.** Tests that measure how well a model does a job, against known answers. Pedant's are in
  tools/ and evals/ and run in CI as non-blocking jobs.
- **Expected sounds.** The sounds a word or phrase should have, which the learner's attempt is
  compared against. In Pedant they're espeak-ng's phonemes for the phrase, with *ZIPA's hearing of
  Piper* accepted as well.

## F

- **F0.** Fundamental frequency: the rate at which the vocal folds vibrate, heard as *pitch*. Measured
  in *Hz*.
- **F1, precision and recall.** Precision is the share of flagged items that really are errors; recall
  is the share of real errors that get flagged. F1 combines the two into one number, high only when
  both are.
- **False fails and false passes.** A correctly said word graded wrong, and a mispronounced word graded
  right. Raising the *pass mark* trades one for the other. Pedant's tests compare scorers at the same
  rate of false fails ("set to fail 1 in 20 correctly said words") to see which catches more real
  errors.
- **Filled pause.** A hesitation sound such as "uh" or "um". Recognizers often leave them out, and
  GOP may push them into neighbouring words.
- **Fine-tuning.** Training an already-trained model further on data for a narrower job, such as
  learner speech or one language. A fine-tuned model usually stays under the original model's
  license, so a fine-tuned ZIPA would still be non-commercial.
- **FLEURS.** A corpus from Google of native speakers reading Wikipedia sentences aloud, in 102
  languages. Pedant uses it to calibrate and test grading, because its right and wrong answers are
  known.
- **Fluency.** How smoothly and readily someone speaks. It's measured with *speech rate*, *mean length
  of run*, pauses and *disfluencies*, and it's one of the CEFR's six qualitative aspects of speaking.
- **Forced alignment.** Fitting a known sequence of sounds or words to a recording, to find which
  *frames* belong to each. Classic *GOP* starts with it. See docs/research/stt.md.
- **Frame.** A short slice of audio that a model looks at as one step: 20 ms for ZIPA and Omnilingual,
  16 ms for SwiftF0, 10 ms for the *mel filterbank* features ZIPA reads. In each frame a *CTC* model
  scores every symbol it knows.
- **Free talk.** The conversation mode where the learner says whatever they like in the language, with
  no phrase to repeat. Nothing is graded yet. With no *target phrase*, grading pronunciation needs a
  *reference* built from a transcript of what was said, or none at all.
- **Function word.** A short word that mostly does grammatical work ("the", "a", "of"). They're said
  quickly and weakly, which makes them hard to grade fairly.

## G

- **G2P.** Grapheme-to-phoneme: turning spelling into sounds, by hand-written rules (*espeak-ng*,
  *Epitran*, *XPF*) or by a model trained on a *lexicon* (*CharsiuG2P*).
- **Gemma.** Google's open language model. Pedant runs Gemma 4 E4B on the phone with LiteRT-LM, on
  the CPU. It holds the conversation, translates, writes transcripts of recordings, and is being
  tested as the judge of a learner's band.
- **GOP.** Goodness of pronunciation: a score for how strongly the audio supports each expected sound,
  taken from the recognizer's probabilities in every *frame* rather than from the symbols it picked.
  Classic GOP uses *forced alignment*; *alignment-free GOP* doesn't. Pedant's grading doesn't use GOP
  today; docs/research/stt.md explains the methods and docs/plans/grading-tests.md lists the tests.
- **GOPT.** A small transformer that turns GOP features into scores for sounds, words and sentences,
  trained on *speechocean762*. It would need retraining on ZIPA's output and labelled data in each
  language to fit Pedant.
- **Greedy decoding.** Reading a *CTC* model's output by taking its highest-scoring symbol in each
  frame. Pedant reads ZIPA this way, so a second choice almost as likely is lost.

## H

- **Head.** A small model trained on top of a large one's output, for one job, such as scoring
  pronunciation from a recognizer's features.
- **Held-out data.** Part of a dataset kept out of fitting, used only to check the result, so that a
  setting isn't judged on the same data it was chosen from. *Leave-one-out* is the extreme case.
- **Hidden errors.** Learner errors a transcript doesn't show, because the recognizer or LLM wrote the
  corrected form, the intended word for a mispronounced one, or left out repetitions. Anything graded
  against that transcript can't catch them. This is why Whisper was rejected.
- **Holistic score.** One overall score for a whole answer or speaker, rather than separate scores for
  pronunciation, grammar and so on.
- **Hz (kHz).** Hertz: cycles per second. Used for *pitch* (a voice's F0 is roughly 80 to 400 Hz) and
  for *sample rate* (Pedant records at 16 kHz, 16,000 samples per second).

## I

- **Insertion.** See *deletion, insertion, substitution*.
- **Intelligibility.** Whether a listener can make out the words a speaker said. The CEFR's 2020
  phonology scale is built on it rather than on accent. Pedant grades against one voice instead, as
  a clear model to learn from.
- **Interlocutor.** The person someone is speaking with. The CEFR describes lower levels partly by how
  much the interlocutor has to help.
- **Intonation.** The rise and fall of pitch across a phrase, which marks questions, statements,
  emphasis and attitude. Part of *prosody*. Not graded yet; see "Prosody" in ROADMAP.md.
- **IPA.** The International Phonetic Alphabet: one symbol for each speech sound, in every language.
  Slashes mark a phonemic transcription (/kat/) and square brackets a phonetic one ([kʰat]). ZIPA,
  espeak-ng and Pedant's dictionaries all write IPA, with small differences in habit.

## K

- **Kappa.** A measure of how well two or more raters agree, beyond what chance would give. 0 is
  chance agreement and 1 is perfect. Cohen's kappa is for two raters; Fleiss' kappa for more.

## L

- **L1.** A speaker's first or native language. Pedant calls it the learner's "own language".
- **L1 influence.** The effect of the learner's own language on how they say the new one: sounds
  swapped for the nearest ones they know, and their own stress and intonation patterns. The CEFR
  expects a lot of it at the A levels.
- **L2.** A language someone is learning or speaks in addition to their first. "L2 speech" means
  learner speech, and an L2 corpus is a collection of it.
- **L2-ARCTIC.** A corpus of English read by non-native speakers, with sound-level errors marked.
  Non-commercial license.
- **Language model.** A model of which words or symbols tend to follow each other. An *LLM* is a large
  one. Recognizers often use one when decoding, which helps them write real words but smooths
  learners' errors into correct ones.
- **Leave-one-out.** Fitting on all the data but one item, testing on that item, and repeating for
  each, so every result is on data the fit didn't see.
- **Lexicon (pronunciation dictionary).** A list of words with their pronunciations. *CMUdict* is one;
  *MFA* uses them; Pedant's Wiktionary dictionaries include IPA where Wiktionary gives it.
- **Liaison.** In French, a normally silent final consonant said before a following vowel: "les amis"
  is /lez ami/. espeak-ng's whole-phrase reading includes liaisons, some of them optional, which the
  roadmap item "Investigate optional liaisons" is about.
- **Likelihood.** How probable a model finds the audio given a hypothesis, such as a word or a sound.
  Usually used as its logarithm (log-likelihood), since the numbers are tiny.
- **LLM.** Large language model: a model trained on large amounts of text to predict what comes next,
  used to write, translate and judge. Gemma is Pedant's.
- **LLM judge.** An LLM asked to grade something, such as a learner's level, instead of a person.
  Their verdicts need checking against people's, and they can be less consistent across languages.

## M

- **MDD.** Mispronunciation detection and diagnosis: finding which sounds were said wrong, and what
  was said instead.
- **Mean length of run.** The average number of syllables a speaker says between pauses. With *speech
  rate*, it's one of the fluency measures most tied to speaking level.
- **Mel filterbank (fbank).** A summary of a slice of audio as the energy in a set of frequency bands,
  spaced as human hearing spaces pitch. ZIPA reads 80 of these values every 10 ms.
- **MFA.** The Montreal Forced Aligner: a desktop tool that finds where each word and sound falls in a
  recording, from a transcript and a pronunciation dictionary. Its dictionaries are built mostly from
  *WikiPron*, so for Pedant's languages they're Wiktionary data.
- **MFCC.** Mel-frequency cepstral coefficients: a compact description of a slice of audio, derived
  from the *mel filterbank*. Long used as speech features.
- **MMS.** Meta's Massively Multilingual Speech project. Its forced aligner works on romanised
  letters, not sounds, so it doesn't fit ZIPA's symbols.

## N

- **Native speech.** Speech by people speaking their first language. *FLEURS* is native read speech.
  Tests on it show whether correct speech passes, but not how learners' real errors are scored.
- **Noisy student.** A way of training in which a trained model labels new, unlabelled audio
  (*pseudo-labels*) and a new model learns from those labels with noise added to its input. Pedant's
  ZIPA is the large CR-CTC model with noisy-student training.

## O

- **Omnilingual ASR.** Meta's speech recognizers for over 1,600 languages. Pedant runs the CTC 300M
  model, in *int8*, to hear the learner's words. It writes letters, from a set of 9,812 characters, in
  20 ms frames. Apache-2.0. Whether *GOP* works on its letter probabilities is one of the tests in
  docs/plans/grading-tests.md.
- **ONNX and ONNX Runtime.** ONNX is a file format for trained models that many tools can run; ONNX
  Runtime is the engine that runs them. Pedant's speech models run on ONNX Runtime through
  *sherpa-onnx*. GOP would need ONNX Runtime called directly, since sherpa-onnx returns only the
  symbols picked.
- **Oral exams.** The speaking parts of official language exams. Pedant's band research reads their
  task shapes and what they grade: DELF and DALF (French), DELE (Spanish), Goethe-Zertifikat (German),
  TYS (Turkish), TORFL (Russian), UKBI (Indonesian), Cambridge English, IELTS and ACTFL's OPI. See
  docs/research/bands.md.
- **Orthographic depth.** How regularly a language's spelling maps to its sounds. Shallow spellings,
  such as Finnish or Serbian, are close to one letter per sound; deep ones, such as English, aren't. A
  score from letters, as Omnilingual gives, says more about pronunciation in a shallow spelling.

## P

- **panphon.** A table of *articulatory features* for IPA symbols, used to measure how far apart two
  sounds are. Tested in place of Pedant's *close sounds* table and not adopted; see
  docs/research/stt.md.
- **Parameters.** The learned numbers inside a model, used as a measure of its size: "300M" is 300
  million. More parameters usually means more memory and slower running on the phone.
- **Pass mark.** The score a word or phrase must reach to count as right. In Pedant, a word passes if
  its *error ratio* is within the limit set in Matching.kt, and short words said on their own forgive
  one extra sound. Whether the pass mark should differ by band is in docs/plans/grading-tests.md.
- **PCC.** Pearson correlation coefficient: how closely two sets of scores rise and fall together on
  a straight line, from −1 to 1. Used to compare an automatic score with human ratings. Spearman's
  rank correlation is the same idea for the order of the scores rather than their values.
- **PER.** Phone (or phoneme) error rate: the share of sounds a recognizer got wrong, counting sounds
  swapped, dropped and added.
- **PFER.** Phonetic feature error rate: like *PER*, but counting differences in *articulatory
  features*, so hearing a close sound costs less than hearing a distant one. Phone recognizers such as
  ZIPA are compared with it.
- **Phone.** A speech sound as it's actually said, whether or not it changes meaning in the language.
  English "pin" and "spin" have different phones for p ([pʰ] and [p]) but the same *phoneme*. ZIPA is
  a phone recognizer: it writes the sounds it hears, knowing no words.
- **Phoneme.** A sound that tells words apart in a language: /p/ and /b/ are different phonemes in
  English because "pat" and "bat" are different words. Several phones can be one phoneme. espeak-ng
  writes phonemes; Pedant's docs call both phones and phonemes "sounds".
- **Phonemizer.** A tool that turns text into phonemes. In Pedant, Phonemizer.kt calls espeak-ng for
  each phrase, splits the result into symbols like ZIPA's, and drops stress marks.
- **Phonological control.** The CEFR's scale for pronunciation, in three parts: overall control,
  *sound articulation*, and prosodic features (see *prosody*). Its levels are described by how
  intelligible the speaker is. See docs/research/bands.md.
- **Phonology.** The sound system of a language: which sounds it uses, how they combine, and its
  stress, rhythm and intonation. Also one of the CEFR's six qualitative aspects of speaking.
- **Piper.** A small, fast neural *TTS* system. Pedant uses one Piper voice per language to say
  phrases, and grades the learner against that voice: *ZIPA's hearing of Piper* is one of the two
  references a word can match.
- **Pitch.** How high or low a voice sounds, from its *F0*. Pitch over a phrase is *intonation*.
- **Pitch tracker.** A model or algorithm that measures F0 frame by frame from a recording. SwiftF0
  is the one being tested for Pedant; pYIN and CREPE are others.
- **Posteriors.** The probabilities a recognizer gives each symbol in each frame. docs/research/stt.md
  calls them ZIPA's scores in every frame. GOP is computed from them; Pedant now uses only the top one
  per frame.
- **Probability of yes.** For a yes-or-no question, the probability Gemma gives to answering "yes",
  read from the engine rather than from the word Gemma writes. It gives a score rather than a bare
  answer. Pedant's band test plans to use it for "B1 or above".
- **Prosody.** The parts of pronunciation above single sounds: *stress*, *rhythm* and *intonation*. Also
  called suprasegmentals. The CEFR treats it as half of phonological control. Pedant doesn't grade it
  yet; see "Prosody" in ROADMAP.md.
- **Pseudo-labels.** Labels made by a model rather than by people, used to train another model on
  data nobody labelled by hand. ZIPA's labels for most of its languages were made this way.

## Q

- **Quantization (int8).** Storing a model's *parameters* in fewer bits, such as 8-bit integers
  instead of 32-bit floats, to make it smaller and faster at a small cost in accuracy. Pedant's
  Omnilingual model is int8.

## R

- **Read and spontaneous speech.** Read speech is a known text read aloud, as in FLEURS. Spontaneous
  speech is what someone says unprompted, as in Free talk, with hesitations, repairs and no script.
  Methods that work on read speech often do worse on spontaneous speech.
- **Recognizer.** A model that turns audio into symbols. A speech recognizer writes words or letters;
  a phone recognizer writes sounds. Pedant runs two at once: Omnilingual hears the words, and ZIPA
  hears the sounds. In Pedant's docs, "the speech recognizer" means Omnilingual.
- **Reference.** What an attempt is compared against. In Repeat word and Repeat phrase it's the target
  phrase's *expected sounds*. A reference voice is the recording graded against, which in Pedant is
  Piper.
- **Regression.** Fitting a formula that predicts a number, such as an examiner's score, from other
  measures, such as speech rate and an LLM's score. The fitted weights say how much each measure
  counts.
- **Repeat word and Repeat phrase.** The conversation modes where the learner repeats Gemma's
  translation of what they wanted to say: word by word first, or the whole phrase straight away. Both
  grade every word against the target phrase.
- **Resampling (bootstrap).** Drawing many random samples from a test set, with repeats, and
  rescoring each, to see how much a result could vary by chance. It gives the margins of error in
  Pedant's tests.
- **Rhythm.** The pattern of strong and weak syllables and their timing in speech. Part of *prosody*.
- **RMSE.** Root mean square error: the typical size of the gap between predicted and true scores, in
  the scores' own units. Lower is better.
- **RTF.** Real-time factor: how long a model takes to process audio, divided by the audio's length.
  Below 1 is faster than real time.

## S

- **SAMPA and X-SAMPA.** Ways of writing IPA with plain keyboard characters ("@" for ə). Several
  lexicons use them and would need converting to ZIPA's symbols.
- **Sample rate.** How many times per second audio is measured. Pedant records 16 kHz mono audio, which
  is what ZIPA, Omnilingual, SwiftF0 and Silero VAD all take.
- **Segmental.** About single sounds (segments), as opposed to *prosody*. Pedant's grading today is
  segmental.
- **Self-supervised learning.** Training a model on large amounts of unlabelled audio by having it
  predict hidden parts of the input, before *fine-tuning* it on labelled data. wav2vec 2.0, HuBERT,
  WavLM and XLS-R are models trained this way; Omnilingual's encoders are wav2vec 2.0.
- **sherpa-onnx.** An open-source library for running speech models on devices. Pedant uses it to run
  Omnilingual, ZIPA, Piper and Silero VAD on ONNX Runtime.
- **Silero VAD.** A small model that tells speech from silence. Pedant bundles it to tell when the
  learner has stopped talking.
- **Sound-alike check.** In Pedant, Piper says the word Omnilingual heard and ZIPA compares its sounds,
  so a word spelled differently but pronounced the same ("sava" for "Ça va") still counts as right.
- **Sound articulation.** The CEFR's scale for how clearly individual sounds are made, from "can
  reproduce sounds … if carefully guided" at A1 to "clarity and precision" at C2.
- **Sound comparison.** Pedant's grading of sounds: ZIPA's heard sounds are lined up with the expected
  sounds by weighted *edit distance*, and each word gets an *error ratio*. It's not *GOP*: it uses only
  the symbols ZIPA picked. See docs/research/stt.md.
- **Speech rate.** How fast someone speaks, in words or syllables per second, of the whole recording
  or of the stretches with speech. Pedant plans to measure it alongside Gemma's judgement of the band.
- **speechocean762.** A corpus of English read by learners whose first language is Mandarin, scored by
  experts for sounds, words and sentences, including stress and fluency. Apache-2.0.
- **Spearman's ρ (rho).** A rank correlation: how well two sets of scores agree on the order of the
  recordings, from −1 (opposite orders) through 0 (no relationship) to 1 (the same order). Only the
  order counts, so two raters who always differ by one band but rank everyone alike score 1. See
  *PCC*, its counterpart for the values themselves.
- **Stress (word stress).** The syllable said with more emphasis, through pitch, loudness and length:
  "REcord" the noun against "reCORD" the verb. espeak-ng marks it with ˈ, which Pedant's Phonemizer
  drops before comparison. Showing a wrongly stressed word as feedback is decided, not built.
- **Substitution.** See *deletion, insertion, substitution*.
- **Suprasegmental.** See *prosody*.
- **SwiftF0.** A very small *pitch tracker* (MIT licensed, available as ONNX) that takes 16 kHz audio.
  Whether it follows learners' pitch well enough on a phone recording is one of Pedant's tests.
- **Syllable.** A unit of speech built around a vowel, with any consonants around it. Stress and tone
  sit on syllables.
- **Synthetic errors.** Made-up mistakes, used where real labelled ones are scarce: a sound or word
  swapped in the expected sequence, or a TTS voice made to say the wrong sound. Pedant's FLEURS tests
  use them. Results on synthetic errors tend to look better than on real ones.

## T

- **Target phrase.** The phrase the learner is asked to say, in Repeat word and Repeat phrase. Free
  talk has none.
- **Token.** The unit a model reads or writes. For ZIPA a token is a sound or a mark; for Omnilingual,
  a character; for Gemma, a piece of a word. Gemma's working memory is counted in tokens.
- **Tone.** Pitch that changes a word's meaning, as in Mandarin and Vietnamese. ZIPA doesn't hear
  tones, which is why those languages were removed.
- **Transcript.** The written words of a recording. A word-for-word human transcript is the standard
  others are scored against; a recognizer's or Gemma's transcript may hide errors.
- **TTS.** Text-to-speech: making speech from text. Piper is Pedant's.

## V

- **VAD.** Voice activity detection: telling speech from silence. See *Silero VAD*.
- **Viterbi.** An algorithm that finds the single best path through a model's frames, such as the
  best way to fit expected sounds to the audio in *forced alignment*.

## W

- **wav2vec2 espeak model.** A phone recognizer (wav2vec2-xlsr-53-espeak-cv-ft) trained to write
  espeak-ng's phonemes, so its symbols match Pedant's expected sounds. About the same size as ZIPA.
- **WER.** Word error rate: the share of words a recognizer got wrong, counting words swapped, dropped
  and added, against a correct transcript.
- **Whisper.** OpenAI's *encoder-decoder* speech recognizer. Rejected for Pedant because it corrects
  the learner's grammar.
- **WikiPron.** A tool and dataset that collect word pronunciations from Wiktionary, in many languages.
  MFA's dictionaries and CharsiuG2P are built mostly from it.
- **Wiktionary.** The free, collaboratively written dictionary. Pedant's dictionaries are built from
  English Wiktionary, extracted by Wiktextract via kaikki.org, and show its IPA where it has one.
  Expected sounds from it were tried and rejected.

## X

- **XPF.** A set of hand-written spelling-to-sound rules for many languages, written from each
  language's phonology documentation. CC BY-NC-SA, and not built from Wiktionary.

## Z

- **Zero-shot.** Using a model on a task or language it wasn't trained on, with no extra training.
- **ZIPA.** A family of phone recognizers that write the IPA sounds they hear, in many languages, with
  no knowledge of words (Zhu, Samir, Chodroff and Mortensen, ACL 2025). Pedant runs the large CR-CTC
  model with noisy-student training, in 20 ms frames, to grade the learner's sounds. CC BY-NC-SA 4.0.
- **ZIPA's hearing of Piper.** The sounds ZIPA hears when Piper says the target phrase. Pedant accepts
  a word as right if it's close enough to these sounds or to espeak-ng's, whichever is closer, so
  grading follows what the voice actually says.
