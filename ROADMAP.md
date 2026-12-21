# Roadmap

Ideas for later. Nothing here is being built yet.

## Modes

Repeat word, Repeat phrase and Free talk are built. They form a ladder from the most help to none,
separate from the language level (see Levels and scenarios), and every mode works at every level.

- **More for Free talk.** Free talk is built as free conversation in the language: what you say goes
  straight to the tutor, with nothing to repeat. Still to come:
  - **Reaching for a missing word.** Say a sentence in the language with the one word you don't
    know in English, and get back just that word.
  - **Tapping a word from your own language.** In your own line, tap a word you said in English
    to get it in the language, as the word bubble does for the language's words. Gemma is told to
    translate the word into the language if it isn't in it already. Only the words tapped are
    translated, so the learner, not Gemma, picks out the English ones; a name such as Netflix is
    translated only if it's tapped. The two-step prompt's second step in evals/missing_word (the
    word and its sentence, translated) is the nearest test: mostly right, with rare words (lawnmower
    in 6 languages) and Greek and Serbian the weak spots.
    - **Swap:** the word bubble has a Swap button that puts the word in the language into your line
      in place of the English one. The swapped word is left out of the pronunciation score, since it
      wasn't said in the language. Each swap is kept with the line, as a word reached for in your own
      language: one of the band scorer's inputs, nothing more. The learner isn't told it counts
      against them.
  - **Open, for both:** at B1–B2, reaching for a word in your own language may count as wrong,
    which affects one or both of these. With Swap, it's weighed only in the band rating.
  - **Tutor's note.** After you say something, and before the tutor's reply, a correction or
    clarification of what you said is shown, perhaps as its own card in the conversation called
    "Tutor's note". The tutor then replies as normal.
  - **Text only.** Type your side of the conversation instead of saying it. The Tutor's note gives
    Gemma's corrections of the grammar and word use in what you typed.
  - **Asking about the language as you go.** Ask the tutor in English mid-conversation ("What does
    that mean?", "How do I say…?", "Why this word and not that one?"), then carry on.
  - **Investigate sentence starters (A0).** For the very start of the Basic band: about ten
    common sentence starters in the language ("Where is…", "Can I have…", "How much is…", "My name
    is…"). Tap one to put it into the conversation, then add the words after it: practice in the bare
    minimum of a conversation. Which starters, and how many, is still to be found. The CEFR's
    Companion Volume has a level below A1 (Pre-A1, called A0 here) that may help.
- **Investigate long turns (3–5 minutes).** Cutting the recording at its pauses, found by
  sherpa-onnx's voice activity detector (Silero VAD), into pieces of up to 20 seconds, and giving
  Omnilingual 300M one piece at a time, during the turn. In the speech recognition eval (FLEURS, 25
  languages), four minutes in such pieces had a 29% word error rate, against 69% for one minute
  given whole and 24% for the same sentences one at a time. To add if long turns in Free talk fail.

## Learning

- **Sounds practice.** A learning section where you practise saying different IPA sounds and are
  graded on them.
- **Investigate how reliably Gemma judges a lesson's quiz answers.** A small eval: prompts, with
  answers that do the task and answers that don't, in several languages (docs/plans/a0-lessons.md,
  task 4).
- **Investigate where the weather goes in the lessons.** It's in one source (LMU's course, unit 5)
  and has no topic.
- **Investigate a quiz for each topic,** mixing its lessons' prompts once they're done.
- **Investigate practice reminders.** Days practised this week is decided (DECISIONS.md, Progress);
  whether to add reminders, and who sets them, is not. Research so far:
  - **Reminders against streaks:** in a randomized experiment with grade 4–6 students (2022),
    personalized reminders got more students to log in at least once; pointing out their streak did
    more for how often those who did log in came back.
    https://publications.iadb.org/publications/english/document/Streaking-to-Success-The-Effects-of-Highlighting-Streaks-on-Student-Effort-and-Achievement.pdf
  - **Who sets them:** in a 9-week trial with 150 adults in a language app, reminders timed by the
    app raised daily practice the most while they ran, and practice fell sharply when they stopped;
    reminders the learners scheduled themselves gave less practice at first but held up after. Peer
    review not confirmed.
    https://www.researchgate.net/publication/401241990_Push_Notifications_and_Habit_Formation_Behavioral_Impact_on_Daily_Language_Practice_Consistency
  - **Reminders and habits:** reminder groups made the habit the least automatic (Stawarz et al.,
    4 weeks). https://discovery.ucl.ac.uk/1477627/1/Chi%202016%20LBW%202.1%20camera%20ready.pdf
  - **Tuning reminders:** Duolingo's choice of reminder and timing for each learner raised daily
    active users by 0.5%. https://research.duolingo.com/papers/yancey.kdd20.pdf
  - **Streaks:** learners report them as motivating but doubt they reflect what they've learned; no
    good evidence they improve speaking. A streak that resets to zero invites the "what-the-hell
    effect" (one slip leading to giving up); forgiving designs are widely recommended but untested.
    https://oulurepo.oulu.fi/bitstream/handle/10024/54117/nbnfioulu-202502121605.pdf?isAllowed=y&sequence=1
  - **Gamification overall:** small positive effects on learning, motivation and behaviour across 19
    studies (Sailer & Homner 2020); the effect on learning held up in the most rigorous studies.
    https://link.springer.com/article/10.1007/s10648-019-09498-w

## Languages

- **Tones and intonation.** Grade the pitch of each syllable against its expected tone (espeak-ng
  gives the tones for Mandarin and Vietnamese), and the rise and fall of a sentence, such as a
  question's. Then bring back Mandarin and Vietnamese, removed because the app couldn't tell when a
  tone was wrong.

- **Investigate bringing back Slovak, Slovenian, Hungarian and Romanian, and Czech at Independent.**
  Disabled as languages to learn, and all five as own languages, after the band evals (evals/bands/judgments.md): Gemma E4B held the
  bands and scenarios in them, but wrote them with errors in nearly every reply (made-up words,
  broken grammar, Croatian words in Slovenian). Whether another model, or a later Gemma, writes them
  well enough.

- **Investigate dialects, such as Québécois French.** Whether the models can handle one: Gemma may
  hold a dialect's vocabulary, and no Québécois Piper voice has been found, without which expected
  sounds would be France French.

## Words

- **Investigate Gemma choosing the meaning that fits the sentence.** How accurately Gemma picks the
  right one of the dictionary's meanings given the sentence, measured in the evals. Also whether
  showing both the whole word's meaning and its parts' helps (for words split at an apostrophe or
  hyphen).
- **Investigate keeping Gemma's meanings for words the dictionary lacks.** Gemma explains a word the
  dictionary lacks only when it's asked for (a word tapped, then the other words of its sentence the
  dictionary lacks), and doesn't always give one when it is, so such a word may have no meaning.
  Keeping the meanings Gemma does give for them, for the quiz and later lookups.
- **Investigate expressions with a meaning of their own in the word bubble.** How to handle groups
  of words whose meaning isn't their words' meanings put together (like "wise ass" in English).
- **Investigate meanings in the learner's own language.** Sources for meanings in languages other
  than English. The dictionaries are English Wiktionary, so meanings are in English for every own
  language, and English meanings lose some of what other languages' forms mark (the imperfect's "used
  to", aspect, gender).
- **Investigate the meaning order for Hungarian.** Other languages show the most common meaning first,
  using part-of-speech counts from Universal Dependencies treebanks; Hungarian keeps Wiktionary's
  order because the dictionary build skips treebanks with NC, ND or GPL licence terms, and Hungarian's
  only treebank has a non-commercial licence. Using that treebank, or other sources of counts.
- **Investigate the word bubble scrolling on small phones.** The meanings scroll on their own, but the
  whole bubble can still scroll when it's taller than the screen.
- **Investigate supplemental dictionaries.** More extensive dictionaries with English meanings, for
  languages whose English Wiktionary dictionary is small: Slovenian (about 45,000 entries) and Slovak
  (about 54,000), against hundreds of thousands for most languages. Sources of forms without
  meanings found so far: for Slovenian, Sloleks 3.0 (about 365,000 base words with all their forms,
  CC BY-SA 4.0); for Slovak, the Slovak National Corpus's morphological database (licence unclear)
  and MorfFlex SK (non-commercial licence). Also whether Turkish, Hindi and Swahili lack words,
  since checking recognized words against their dictionaries made recognition worse.
- **Investigate inflected forms for Finnish.** Ways to include them without the dictionary growing to
  about 485 MB. Every other language's dictionary includes its inflected forms.

## Grading

- **Investigate optional liaisons.** The expected sounds come from espeak-ng's reading of the whole
  phrase, which includes liaisons that are optional ("vous avez un", "pas encore"), so leaving one out
  counts against the learner as if it were required. Whether to tell required from optional ones,
  and how.
- **Investigate grading leniency by band.** Grading stays against one voice, but how forgiving it
  is could follow the band, as the CEFR's phonology scales do: they expect systematic mispronunciation
  at the A levels and B1, and fewer mispronunciations at each band above. It has to be done carefully
  and never too strict, since ZIPA itself mishears: calibrated on real speech, as grading changes are
  now. See [docs/research/bands.md](docs/research/bands.md#phonology).
- **Prosody.** Grade stress, rhythm and intonation against the voice, as well as individual sounds.
  The CEFR treats prosody as half of phonological control from A1. Related to "Tones and intonation"
  under Languages, which grades the pitch of syllables and the rise and fall of sentences.
- **Investigate goodness of pronunciation.** Instead of comparing the expected sounds with the sounds
  ZIPA writes down, line the expected sounds up against ZIPA's score for every sound at every 20 ms
  frame (forced alignment), and score each word by how strongly the audio supports its sounds. The
  app's ZIPA model can do this, but sherpa-onnx returns only the sounds it chose, so the app would
  run ZIPA's model with ONNX Runtime itself and compute the audio features sherpa-onnx computes now.
  It needs the expected sounds, so it applies to Repeat word and Repeat phrase, not to Free talk as
  it stands.
- **Investigate training a pronunciation scorer and a band scorer.** Two small models, the second
  built on the first. The pronunciation scorer scores each sound, word and sentence, as the graders of
  Azure, ETS and Cambridge do. The band scorer judges the learner's band (CEFR level) over a whole
  stretch of speech (a monologue, an interview, a Free talk conversation). Both are trained on
  recordings and texts graded by people. See
  [docs/research/pronunciation-grading.md](docs/research/pronunciation-grading.md).
  - **Two models, not one:**
    - the data barely overlaps: the sound-level pronunciation data has no bands, and the band data
      has no sound-level scores; only ICNALE has both audio and a band;
    - the band rests mostly on fluency, vocabulary and grammar, so training the two together could
      pull the pronunciation part away from what the experts scored;
    - they're easier to debug apart: a wrong band shows whether the pronunciation part or the band
      part caused it;
    - they're used differently: the pronunciation scorer on every phrase, on the phone, straight away;
      the band scorer rarely, over a whole stretch of speech, perhaps in the background.
    - Training them as one model is a later experiment, kept only if it beats the two.
  - **Built in stages:** the pronunciation scorer first, then the band scorer on top of it.
  - **Two paths, tested against each other:** Path 1 is the networks described below (GOPT, and a
    pooling layer for the band); Path 2 is linear models (under "Path 2" below). The inputs, training
    data and tests below are shared; only the model differs.
  - **The pronunciation scorer:** GOPT (27,000 parameters). It reads each sentence's sounds and gives
    that sentence's sound, word and sentence scores, and a summary of it.
    - **Inputs,** taken from the recognizers, as the graders above do: ZIPA's and Omnilingual's
      confidence (how sure each was of each sound or word, from their scores for every frame, which
      the app now reads: FrameScores.kt), goodness of pronunciation, how long each sound lasted, and
      what the sound comparison found. Goodness of pronunciation is one input among these, not tuned
      on its own: the scorer learns how much it counts.
    - **Trained on a mix:** native speech (correct), native speech with made-up errors (an expected
      sound swapped, a word changed, in FLEURS and Common Voice), and English learner speech scored by
      experts (speechocean762, L2-ARCTIC). Made-up errors cover every language, but detectors scored
      AUC 0.93–1.0 on made-up errors and 0.70–0.75 on real ones (Korzekwa et al.); the learner data
      teaches what real errors look like, almost only in English. Whether what's learnt from English
      learners carries to the other languages is open.
    - **Native speech besides FLEURS and Common Voice,** for more voices, accents and recording
      conditions marked correct. Chosen for human transcripts and many speakers: a transcript has to
      match the audio exactly, since a word in it that wasn't said looks like a pronunciation error.
      - Danish, Norwegian, Swedish: NST (CC0, read from manuscripts). Danish also CoRal v2
        (OpenRAIL-D, which allows commercial use but forbids speech synthesis and identifying
        speakers; downloaded after sharing contact details), keeping only rows validated by hand and
        leaving out non-native accents. Its card gives 426 hours from 657 speakers for the train split
        in one place and 49 hours from 160 in another.
      - Hindi: IndicVoices (CC BY 4.0, behind a Hugging Face click-through), its human-transcribed
        read speech, which is 9% of the dataset across its 22 languages.
      - Turkish: the ISSAI Turkish Speech Corpus (218 hours; CC BY 4.0 on ISSAI's site, MIT on its
        Hugging Face card).
      - German, English, Spanish, French, Italian, Dutch, Polish, Portuguese: MLS (CC BY 4.0,
        LibriVox audiobooks).
      - Czech, German, English, Spanish, Finnish, French, Hungarian, Italian, Dutch, Polish, Romanian,
        Slovak, Slovenian: VoxPopuli (CC0, European Parliament; from 10 hours for Slovenian to 543 for
        English), kept where the recognizers agree with its transcript, since official records tidy up
        what was said.
      - Swahili: ALFFA (MIT, broadcast news).
      - CSS10 (Apache-2.0, one LibriVox voice per language) and OpenTTS's five Ukrainian voices (24
        hours; four Apache-2.0, the fifth, kateryna, CC BY-NC): testing only, or lightly sampled, as
        they have one voice or a few.
      - **Not used:** sets with automatic transcripts (YODAS-Granary, YodaLingua-Greek, Golos's
        Balalaika subset); FAIR Forward Kiswahili, whose figures (1,064 hours, CC0) are those of
        Common Voice 25.0's Swahili; NSS-ID (Indonesian, 134 hours from 20 speakers), whose human
        recordings are CC BY 4.0 but whose 132 synthetic clips have unverified rights, with its
        institutional records still being completed.
    - **Overlap with the recognizers:** a recognizer is unusually confident on audio it was trained
      on, and the scorer would learn the wrong lesson from that confidence.
      - ZIPA ([paper](https://arxiv.org/abs/2505.23170)) trained on FLEURS's and MLS's train splits,
        Common Voice 16.0 and LibriSpeech, plus VoxLingua-107 and MMS ulab v2 through noisy student
        training.
      - Omnilingual ([paper](https://arxiv.org/abs/2511.09690)) trained on FLEURS, MLS, Common Voice
        v22, VoxPopuli, ALFFA, CSS10, LibriSpeech, VoxLingua-107, RuLS and NPSC, among others,
        including an internal dataset of publicly available recordings. It reports results on
        FLEURS's and MLS's dev and test splits.
      - Neither paper lists NST, CoRal, IndicVoices or ISSAI.
      - So FLEURS, MLS and Common Voice were seen by both recognizers, and the scorer is tested on
        FLEURS's dev and test splits.
      - Still to check: whether the overlap raises confidence enough to matter, by comparing it on a
        corpus neither saw (NST) with MLS's train split. If it does, only FLEURS's and MLS's dev and
        test splits are used for training too, and Common Voice clips added after v22.
    - **Unscripted speech:** with no target text (Free talk), the expected sounds come from the
      transcript.
    - **The bar:** at least GOPT's results on speechocean762, against the experts: 0.612 correlation
      for each sound and 0.533 for each word. ZIPA's goodness of pronunciation alone reaches 0.40 for
      each sound.
    - **Open: a higher bar.** For: GOPT is from 2022 and later systems score higher on
      speechocean762, mostly with self-supervised speech features; ZIPA and Omnilingual give richer
      inputs than GOPT's. Against: speechocean762 is English spoken by Mandarin speakers only, so
      tuning to it could cost the other 24 languages; its scores for each sound have three levels and
      experts disagree, so gains near the top may not be real; the systems that score higher are much
      larger than GOPT's 27,000 parameters; and a bar is a floor, not a ceiling. If it's raised, the
      tests outside English should count as much as speechocean762.
    - **Tested on real learners' errors,** not only made-up ones:
      - speechocean762's test half, for the bar;
      - L2-ARCTIC, held out from training;
      - FLEURS, in all 25 languages: as correct speech, where anything marked wrong is a false alarm,
        and with made-up errors, to see whether the scorer catches them;
      - outside English, where they can be had. Terms are under the licences below, and each set's
        terms are to be checked on its own page before it's used:
        - scored by people: L2SLRD (Spanish, 42 US learners rated by 201 native listeners),
          TeflonNorL2 (Norwegian, children aged 5–12 saying single words, rated 1–5), and the Korean
          learners' corpus (French, German, Spanish and Russian, each sentence scored);
        - errors marked by hand: IFCASL (French and German, about 100 speakers, marked for each
          sound), Dutch-CAPT (Dutch) and EURONOUNCE (Polish, spoken by German learners);
        - levels only, to check that scores rise with level: SLABank's SPLLOC (Spanish, 20 learners
          at each of three levels), LANGSNAP (French and Spanish, before, during and after a year
          abroad) and Dresden corpus (Czech and French, German children), and LeaP (German, 55
          learners).
  - **The band scorer:** a pooling layer combines the pronunciation scorer's summary of every sentence
    (kept fixed) with timing features (speech rate, pauses) and transcript features over the whole
    text (vocabulary range, word rarity, sentence variety, length). A band output sits on top.
    - **Trained on** band-labelled speech (ICNALE), and band-labelled texts with no audio (NICT JLE's
      transcripts, MERLIN, KOST, CzeSL), which train the band through the transcript features only.
    - **What ICNALE's bands measure:** each learner's test scores (TOEFL, TOEIC, IELTS, or a
      vocabulary test), not a rating of the recording, so trained on them the scorer learns to predict
      a learner's test score from a minute of speech. Speak & Improve and ICNALE's Global Rating
      Archive rate the recording itself, so they're the right tests of it. How every dataset was
      labelled: docs/research/scorer-data.md.
    - **Unscripted speech:** with no target text (ICNALE, NICT JLE, Free talk), the expected sounds
      come from the transcript.
    - **In Free talk:** what the learner says is recorded and kept for grading, and deleted once
      it's been graded. The pronunciation scorer (GOPT) may run on each recording in a background
      job; the band is then judged either in a background job or in a grading run the learner starts.
    - **Words from the learner's own language,** once grading works: they could be marked wrong at
      chosen bands, as part of grading that also judges the grammar. Finding them works in typed
      lines (evals/missing_word/judgments.md); judging the grammar of speech with Gemma doesn't yet.
      Open problems, from a code review:
      - **Decisions it would change:** these words are welcome in Free talk (DECISIONS.md,
        Conversations), as the CEFR counts reaching for one as a strategy, B1 included
        (docs/research/bands.md); "Reaching for a missing word" (Free talk, above) asks for them.
        And grading doesn't depend on Gemma (DECISIONS.md, The app: "Partly deterministic"), so
        Gemma's finding would be an input to the scorer, as under "Gemma, to be explored", not a
        verdict.
      - **Speech, not typed lines:** finding them was tested only on typed lines, with English as the
        own language. With Fast reply on, the speech recognizer garbled the English in all 8 mixed
        sentences tested (DECISIONS.md), so it needs a test on transcripts of mixed speech, and with
        other own languages.
      - **Good enough for a hint, not a penalty:** the two-step prompt flagged Netflix on 17 of 82
        lines with nothing to flag, and the first prompt missed the second of two words in 15 of 20.
        Marking wrong needs its false fails measured, word by word.
      - **Pronunciation:** the expected sounds come from the transcript, read in the language
        learned, so an own-language word would score as mispronounced at every band; it has to be
        left out of the pronunciation score wherever it isn't marked wrong.
      - **Grammar:** the band scorer's inputs above have none, and the number of grammar corrections
        isn't used to judge the band (DECISIONS.md, Progress).
      - **The transcript graded:** the learner's line can be edited before grading, and Gemma's
        spelling correction once wrote English "is" for French "est" (DECISIONS.md), so the check
        needs the transcript as heard, compared with Omnilingual's.
    - **The baseline it has to beat:** logistic regression on the timing features alone. A timing
      composite gave ρ 0.764 for fluency on ICNALE's Global Rating Archive.
    - **Tested on** the Speak & Improve Corpus 2025, never trained on: different speakers, tasks and
      recording conditions from ICNALE's, levels from A2 to C1+ where ICNALE stops at B2+, and
      unscripted speech recorded through an app, as in Free talk. Also on ICNALE's Global Rating
      Archive: 140 role-plays, each rated by about 80 trained raters on 10 criteria, with the
      learner's speech separated from the interviewer's, which ICNALE's terms forbid analysing.
    - **Gemma, to be explored:** it isn't a good judge out of the box, so two uses that don't trust it
      blindly:
      - as inputs: its yes/no checks from the band test, and the probability it gives to "B1 or
        above", become features beside timing and the transcript, and the scorer learns how much to
        trust them;
      - as a labeller outside English: it rates transcripts in languages with no band labels, used
        only where it first agrees well enough with people's levels (MERLIN, KOST, CzeSL, CAES,
        COPLE2). Gemma failed as a judge of translations (DECISIONS.md), so both depend on that test.
    - **Outside English, unsolved:** band-labelled speech exists only in English; how to cover the
      other languages is still to be worked out. Leads: GLCII's 318 spoken interviews (Greek, A1–C2;
      licence not found), and Gemma as a labeller.
  - **Path 2: linear models,** the same two stages:
    - **Pronunciation:** a linear regression for each sound on its features (ZIPA's goodness of
      pronunciation, the gap to ZIPA's best competing sound, Omnilingual's confidence for the letters,
      the sound's duration against native durations from FLEURS, whether ZIPA heard the expected
      sound); one for each word on its sounds' scores (the average, the lowest, how many fell below a
      threshold); and one for each sentence on its words' scores, the same way. Trained on
      speechocean762's experts: a few dozen weights in all.
    - **Band:** an ordinal logistic regression on the averaged sentence scores, timing (speech rate,
      pauses inside clauses, runs between pauses), the transcript (word rarity from CEFRLex,
      vocabulary range, sentence length, linking) and, if its role is settled, Gemma's checks. The
      baseline above with more features.
    - **For it:** each weight can be read; it trains in seconds; it needs less data; its weights are
      the same for every language, so it may carry across them better, and each language's scores can
      be shifted so native FLEURS speech scores at the top.
    - **For Path 1:** GOPT scores each sound in the context of its sentence, and learns sounds, words
      and sentences together; a regression does neither.
  - **Comparing the paths:**
    - The same inputs, splits and test sets; only the model differs.
    - Each model is compared on its own, so four combinations: Path 1 or 2 for the pronunciation
      scorer, with Path 1 or 2 for the band scorer.
    - Results are paired on the same recordings, with bootstrapped confidence intervals.
    - The rule is set before testing: Path 2 is kept unless Path 1 beats it by a stated margin, as
      Path 2 is cheaper in every way.
  - **Training:** both train on a computer's processor in minutes; running ZIPA over the training
    audio is the longer step.
  - **Where it runs:** on a desktop computer, with Claude Code there: the downloads are too large for
    a cloud session's disk (FLEURS alone is 55 GB for the 25 languages, 15 GB for its dev and test
    splits; L2-ARCTIC about 9 GB; ICNALE's monologues about 4–8 GB; Common Voice hundreds of GB, so
    a sample of it). Each dataset is downloaded, run through the recognizers, and only its features
    kept, in batches.
  - **Licences:** a scorer keeps no recognizable expression from the recordings or texts it's trained
    on, only weights over features, so under Creative Commons licences it isn't adapted material, and
    their NoDerivatives and ShareAlike conditions don't reach it; copying the data to train is allowed
    by them (non-commercially, for NonCommercial ones). What limits a dataset is terms agreed when
    downloading it, which bind whatever the scorer is: some forbid models or limit use to research,
    and those datasets are kept to testing a scorer. Licences below were found by web searches on
    2026-12-11; each is to be confirmed on its own page before use.
  - **Can train a scorer that ships:**
    - speechocean762 (English learners, 5,000 read sentences, scored by five experts for each
      sentence, word and sound): CC BY 4.0 on OpenSLR, Apache-2.0 on Hugging Face.
    - FLEURS (native speech, all 25 languages, about 12 hours each): CC BY 4.0.
    - Common Voice (native speech, all 25 languages, speakers' accents recorded): CC0. MSWC's
      one-second word clips (CC BY 4.0) are cut from it, so not a separate source.
    - Other native speech (NST, CoRal v2, IndicVoices, ISSAI, MLS, VoxPopuli, ALFFA, CSS10): licences
      under "Native speech besides FLEURS and Common Voice" above.
    - Texts, for grammar and level: MERLIN (Czech, German, Italian learners' texts rated A1–C1, with
      error tags): CC BY-SA 4.0. KOST 2.1 (Slovenian): CC BY-SA 4.0 (2.0 not confirmed). CzeSL-SGT
      and CzeSL-GEC (Czech): CC BY-SA 3.0. NICT JLE (English interviews, transcripts only, nine-level
      scores and error tags): CC BY-SA 3.0. COWS-L2H (Spanish learners' essays with corrections,
      levels by university course rather than CEFR band; heritage speakers' courses to be left out):
      Apache-2.0.
    - Texts rated for how hard they are, not by learners: Ace-CEFR (890 English conversational
      passages rated A1–C2+, most written or generated, 101 from learners' conversations): CC0 on its
      arXiv entry. CEFR-SP's Wiki-Auto part (English sentences rated A1–C2): CC BY-SA 3.0.
  - **Non-commercial, so only for free Pedant:**
    - L2-ARCTIC v5.0 (English, 24 speakers of six first languages, sound-level error labels on 3,599
      recordings): CC BY-NC 4.0, downloaded through a form.
    - PoLKo (Polish learners' texts): CC BY-NC-SA 4.0.
    - UniversalCEFR's learner parts, each keeping its source's licence (by its Hugging Face cards,
      read 2026-12-16): ICLE500 (English essays) and CAES (Spanish): CC BY-NC 4.0. CEFR-ASAG (English
      short answers) and COPLE2 (Portuguese): CC BY-NC-SA 4.0. PEAPL2 (Portuguese): CC BY-NC-SA 4.0 by
      its tag, CC BY-NC 4.0 by its card. MERLIN's parts are listed above.
    - CEFRLex's word lists by level, for word rarity: FLELex (French) and NT2Lex (Dutch): CC BY-NC-SA
      4.0 on their download pages, CC BY-NC 4.0 on CEFRLex's repository entry. DAFlex (German),
      EFLLex (English), ELELex (Spanish) and SVALex/SweLLex (Swedish): licences not found. A list used
      ships with the app, under its own licence.
    - CEFR-SP's SCoRE part (English sentences rated A1–C2): CC BY-NC-SA 4.0. Its Newsela part needs
      Newsela's permission first.
  - **Licences that conflict:** Falko (German): CC BY 3.0 on its pages, but its licence agreement
    limits it to non-commercial, non-profit research. SweLL-gold (Swedish): its statistics are
    CC BY 4.0; its full texts need an application, under CLARIN terms that include no redistribution.
    ReadMe++ (9,757 sentences rated A1–C2, in English, French, Hindi, Russian and Arabic; written for
    readers, not by learners): MIT in its repository, "personal, research, and non-commercial" in its
    README, CC BY-NC-SA 4.0 in UniversalCEFR; testing only until that's settled.
  - **Usable for a scorer by its current terms, for now:** ICNALE Spoken Monologues (English, 4,400
    one-minute recordings with CEFR-linked bands A2, B1_1, B1_2, B2+; also for judging the band). Its
    site gives no Creative Commons licence now (older papers gave CC BY-NC-ND 3.0), but Terms of Use
    that users agree to by using the data, which may change at any time: they forbid reproducing or
    redistributing any of the data and analysing the interviewers' speech in the Spoken Dialogues,
    and don't limit use to research or mention models. The interviewers' speech isn't analysed in
    producing the scorer. Downloads need a password from its registration form, whose own terms
    aren't yet read.
  - **Testing only, by terms agreed on download:**
    - TalkBank's SLABank (SPLLOC for Spanish; LANGSNAP and the Dresden corpus for French; several
      other languages): its ground rules (read 2026-12-16) put the data under CC BY-NC-SA 4.0 unless
      a corpus says otherwise, which they say keeps it out of commercial products, large language
      models included. The data can't be uploaded to web services that keep it, and each use must
      cite the corpus. Recordings need a TalkBank login.
    - UniversalCEFR's other parts (texts written for readers at each level, in Czech, German,
      English, Spanish, French, Hindi, Italian, Dutch, Portuguese, Russian): non-commercial research;
      each part keeps its own licence, some gated. Its learner parts are under "Non-commercial" above.
  - **Testing only, by choice:** the Speak & Improve Corpus 2025 (English learners, about 340 hours,
    scored A2 to C1+ by people), for testing the band scorer. Its licence, thought to be for
    non-commercial research, is still to be confirmed.
  - **Unavailable, as Pedant has no academic institution:** CLARIN's academic licences (ACA) are
    only for users who log in through one, and its restricted licences (RES) are granted to each
    applicant, usually with a research plan. A RES licence can still be applied for as a last resort.
    - Kolipsi-1 and -2 (German, Italian): CLARIN academic licence, non-commercial, no redistribution.
    - Languages in Migration (Czech, German interviews, LINDAT; the "Language Biographies" corpus):
      Czech National Corpus terms for academic use.
    - DigiTala (L2 Finnish and Finland Swedish speech, rated by people on one holistic and five
      analytic scales, tasks at A1–A2 and B1–B2): CLARIN restricted licence, with personal data.
    - ICLFI (Finnish): CLARIN restricted licence, with a research plan, and copies can't leave
      Kielipankki's servers.
  - **Can't be used here:** ASK (Norwegian): restricted, searched through an interface only.
  - **Licence not found:** CEDEL2 (Spanish; 2.5% of it spoken), the Russian
    Learner Corpus (its 2024 paper is CC BY-NC 4.0, which may not cover the data), Trinity Lancaster
    (English exam transcripts, B1–C2, free for research through Sketch Engine), GeWiss (German,
    Polish; registration, with restricted parts), the Korean learners' corpus (AI-Hub; French, German,
    Spanish, Russian, English, Japanese and Chinese, about 1,200 hours, each sentence's pronunciation
    and fluency scored 1–5 by people; papers say AI-Hub's access is limited to users in Korea).
    "ItalSerb" (Italian) wasn't found under that name. GLCII (Greek learners: 1,101 texts and 318
    spoken interviews, across levels; its gateway calls it freely available, and its interviews may
    be the only open learner speech outside English with levels). Test sets outside English, checked
    2026-12-16:
    - L2SLRD (Spanish): on OSF, with no licence set on the project; its paper is CC BY 4.0, which
      may not cover the data.
    - TeflonNorL2 (Norwegian; the NOCASA challenge's release on Språkbanken): "Restricted access",
      with no terms given; questions go to NTNU.
    - IFCASL (French, German): its site offers only four sample sentences. The paper said the corpus
      would be offered for non-commercial research from the end of 2016; how to get it wasn't
      found.
    - EURONOUNCE (Polish): its site no longer answers; its authors would have to be asked.
    - Dutch-CAPT (Dutch): not in the Dutch Language Institute's catalogue.
    - LeaP (German): a free download on SourceForge, with no licence on its page or file list. Its
      manual isn't yet read.
  - **No learner data named in the search** for Danish, Greek, Indonesian, Romanian, Slovak, Serbian,
    Swahili, Turkish and Ukrainian, which would have native speech only. Hungarian appears only in
    SLABank's language list, and Hindi only as texts in UniversalCEFR.

## Levels and scenarios

The bands (Basic and Independent), each band's scenarios, choosing a scenario and their openings are
built (see DECISIONS.md and [docs/plans/levels-and-scenarios.md](docs/plans/levels-and-scenarios.md)).

- **Investigate the Proficient band (C1–C2) with models other than the phone's.** A learner at
  C1–C2 can already talk with a general assistant such as Claude directly. In a first French test,
  Gemma E4B's language reached C1 (idiom, register, structured turns), but it agreed with every
  point the learner made instead of challenging them, and it had little of C2's humour, irony and
  allusion. See "Investigate models other than the phone's" under Models.
- **Investigate measuring how common the words are, at each band.** For the band evals and the
  translation evals: the share of a reply's or translation's words that are common in the language.
  It needs a frequency list for each of the 25 languages.

## Models

- **Investigate models other than the phone's.** For what Gemma on the phone doesn't manage, such
  as the Proficient band, investigate letting Pedant use a bigger model served from the learner's
  own computer: Ollama or llama.cpp's server (both speak the same OpenAI-style API), reached from
  the phone anywhere over Tailscale, behind HTTPS with `tailscale serve`, with no ports opened to
  the internet. Nothing goes to a company and
  nothing is paid per use. Speech, sounds, the voice and grading stay on the phone; only text goes
  to the server. When the computer can't be reached, Pedant falls back to Gemma, or to the bands
  Gemma can do. The evals would gain a third engine, "an OpenAI-style server at this address", so
  the learner's own model is measured the same way as Gemma. The same setting could take a cloud
  provider's address and key, for learners without a capable computer.
- **Investigate forking sherpa-onnx,** as a clean-up of running ZIPA and Omnilingual directly. A
  small change to sherpa-onnx would return each model's scores for every frame, which it already
  works out and discards, from the same run as the sounds and text it gives now, with its own audio
  features. The app's own versions could then go: the feature port (Fbank.kt) and the native code
  that calls ONNX Runtime (ort.c). It would also choose the ONNX Runtime version and leave out what
  the app doesn't use. The cost: building sherpa-onnx for Android (the NDK, CMake, and its
  downloaded dependencies: ONNX Runtime, espeak-ng, kaldi-native-fbank and others), kept as a
  built library as the release AAR is now, and re-applying the change at each sherpa-onnx release.
- **Investigate memory-mapping the speech models' weights,** for phones with less memory. The
  speech recognizer, ZIPA and Piper are loaded through sherpa-onnx, which gives ONNX Runtime the
  model's path; ONNX Runtime loads the weights into its own memory (the speech recognizer's alone
  is about 358 MB), which the phone can only swap out. Memory-mapped, they'd be pages of the file
  that the phone can drop and read again. sherpa-onnx has no setting for it: it would take the
  models in ONNX Runtime's own format and a change to sherpa-onnx's loading (a custom build), or
  calling ONNX Runtime directly. Measure the saving with the parts test first. Gemma is already
  read from its file this way, judging by the parts test, where loading the other models pushed
  parts of Gemma's model out of memory.
- **Investigate Gemma repeating itself or its instructions.** A language model can get stuck writing
  the same words over and over. Gemma's replies, translations and lookups have no limit on their
  length, so one that got stuck would keep going until Gemma's working memory (2,048 tokens) filled,
  or until the learner stopped it. A model can also write out part of its own instructions as if
  they were the answer. Gemma did both while transcribing recordings in an eval: it repeated a phrase
  until stopped, and wrote words from its instructions into transcripts as if the speaker had said
  them. Evals first: how often each happens for each kind of output, in each language, and the
  longest normal output of each kind. Then a cap on length set from those, whether to also stop at a
  repeated phrase, and a check for the instructions' wording in an answer.

## Conversations

- **Voice selector.** Choose the language's voice in the conversation settings (the gear).
- **Investigate whether to offer Formal / Casual at the Basic band.** The CEFR expects a neutral
  register up to B1, a choice between formal and informal from B2, and consistent control of formal,
  informal and colloquial at C1. See [docs/research/bands.md](docs/research/bands.md#register).
- **Investigate bringing back the Tutor's note on expressions.** A note on a common expression in
  a translated phrase, about one in every 5 to 8 translations, removed for now. Gemma looked for the
  expression in the background, in a one-off conversation of its own, while the learner practised
  the phrase. Each try stopped it and it started again, setting up a new conversation each time: in
  one profile, closing the stopped ones took 2–4 seconds. In another, Pedant was using about 1.9 GB
  of memory, with 1.4 GB more swapped out, before it closed. No note has been seen in a conversation
  yet, so whether they help is to be found too.
- **Investigate whether Gemma should welcome words from the learner's own language mid-sentence.**
  The CEFR counts it as a skill: at B1, "Can 'foreignise' word/signs in their first language and ask
  for confirmation", and using all of one's languages runs through every level. Related to "Reaching
  for a missing word" under Free talk. See
  [docs/research/bands.md](docs/research/bands.md#strategies).

## Platforms

- **Investigate iOS feasibility.**

## Development

- **Investigate the branching and release workflow.** Options discussed: dev and main branches with
  releases cut from main, or trunk-based with release branches; semantic version tags; a fixed link
  to the latest development build; main as the default branch.
- **Investigate preparing for Google Play.** Release builds signed with a permanent key kept as a
  GitHub secret (the current builds are debug-signed, so moving to the permanent key needs one
  reinstall); whether development builds get their own app ID, so they install alongside the release;
  and whether Play's internal testing track replaces the development build link.
- **Investigate testing the app on an emulator in CI.** Driving the real app through its screens on
  an Android emulator, with the models faked, beside the screenshot tests.
