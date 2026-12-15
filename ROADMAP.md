# Roadmap

Ideas for later. Nothing here is being built yet.

## Modes

Repeat word, Repeat phrase and Free talk are built. They form a ladder from the most help to none,
separate from the language level (see Levels and scenarios), and every mode works at every level.

- **More for Free talk.** Free talk is built as free conversation in the language: what you say goes
  straight to the tutor, with nothing to repeat. Still to come:
  - **Reaching for a missing word.** Say a sentence in the language with the one word you don't
    know in English, and get back just that word.
  - **Tutor's note.** After you say something, and before the tutor's reply, a correction or
    clarification of what you said is shown, perhaps as its own card in the conversation called
    "Tutor's note". The tutor then replies as normal.
  - **Text only.** Type your side of the conversation instead of saying it. The Tutor's note gives
    Gemma's corrections of the grammar and word use in what you typed.
  - **Asking about the language as you go.** Ask the tutor in English mid-conversation ("What does
    that mean?", "How do I say…?", "Why this word and not that one?"), then carry on.
  - **Investigate sentence starters (Pre-A1).** For the very start of the Basic band: about ten
    common sentence starters in the language ("Where is…", "Can I have…", "How much is…", "My name
    is…"). Tap one to put it into the conversation, then add the words after it: practice in the bare
    minimum of a conversation. Which starters, and how many, is still to be found. The CEFR's
    Companion Volume has a Pre-A1 level, below A1, that may help.
- **Investigate long turns (3–5 minutes).** Cutting the recording at its pauses, found by
  sherpa-onnx's voice activity detector (Silero VAD), into pieces of up to 20 seconds, and giving
  Omnilingual 300M one piece at a time, during the turn. In the speech recognition eval (FLEURS, 25
  languages), four minutes in such pieces had a 29% word error rate, against 69% for one minute
  given whole and 24% for the same sentences one at a time. To add if long turns in Free talk fail.

## Learning

- **Sounds practice.** A learning section where you practise saying different IPA sounds and are
  graded on them.
- **Investigate how reliably Gemma judges a lesson's quiz answers.** A small eval: prompts, with
  answers that do the task and answers that don't, in several languages (docs/plans/pre-a1-lessons.md,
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
- **Investigate training a band scorer.** One small model that judges the learner's band (CEFR
  level) over a whole stretch of speech (a monologue, an interview, a Free talk conversation), and
  scores pronunciation for each sound, word and sentence along the way, as the graders of Azure, ETS
  and Cambridge do, trained on recordings and texts graded by people. See
  [docs/research/pronunciation-grading.md](docs/research/pronunciation-grading.md).
  - **Built on GOPT, in three parts:**
    1. GOPT reads each sentence's sounds and gives that sentence's sound, word and sentence scores
       and a summary of it.
    2. A pooling layer combines every sentence of the recording or conversation with transcript
       features over the whole text: vocabulary range, word rarity, sentence variety, length.
    3. A band output sits on top.
  - **Trained as one model on every source at once,** each example training only the outputs it
    has labels for:
    - sound-level pronunciation data (speechocean762, L2-ARCTIC, made-up errors in FLEURS and
      Common Voice) trains the per-sentence part;
    - band-labelled speech (ICNALE) trains the whole model;
    - band-labelled texts with no audio (NICT JLE's transcripts, MERLIN, KOST, CzeSL) train the band
      through the transcript features only.
  - **Unscripted speech:** with no target text (ICNALE, NICT JLE, Free talk), the expected sounds
    come from the transcript.
  - **Built in stages:** the per-sentence part first, compared with the GOPT paper on speechocean762;
    then the band.
  - **Pronunciation inputs,** taken from the recognizers, as the graders above do: ZIPA's
    and Omnilingual's confidence (how sure each was of each sound or word, from their scores for every
    frame, which the app now reads: FrameScores.kt), goodness of pronunciation, how long each sound
    lasted, and what the sound comparison found. Goodness of pronunciation is one input among these,
    not tuned on its own: the scorer learns how much it counts.
  - **Model:** GOPT (27,000 parameters) with the pooling layer and band output; logistic regression
    on the same inputs as the baseline it has to beat. It trains on a computer's processor in minutes;
    running ZIPA over the training audio is the longer step.
  - **Where it runs:** on a desktop computer, with Claude Code there: the downloads are too large for
    a cloud session's disk (FLEURS alone is 55 GB for the 25 languages, 15 GB for its dev and test
    splits; L2-ARCTIC about 9 GB; ICNALE's monologues about 4–8 GB; Common Voice hundreds of GB, so
    a sample of it). Each dataset is downloaded, run through the recognizers, and only its features
    kept, in batches.
  - **Trained on a mix:** native speech (correct), native speech with made-up errors (an expected sound
    swapped, a word changed), English learner speech scored by experts, and learner data in other
    languages where a licence allows. Made-up errors cover every language, but detectors scored AUC
    0.93–1.0 on made-up errors and 0.70–0.75 on real ones (Korzekwa et al.); the learner data teaches
    what real errors look like, almost only in English. Whether what's learnt from English learners
    carries to the other languages is open.
  - **Tested on real learners' errors,** not only made-up ones.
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
    - Texts, for grammar and level: MERLIN (Czech, German, Italian learners' texts rated A1–C1, with
      error tags): CC BY-SA 4.0. KOST 2.1 (Slovenian): CC BY-SA 4.0 (2.0 not confirmed). CzeSL-SGT
      and CzeSL-GEC (Czech): CC BY-SA 3.0. NICT JLE (English interviews, transcripts only, nine-level
      scores and error tags): CC BY-SA 3.0.
  - **Non-commercial, so only for free Pedant:**
    - L2-ARCTIC v5.0 (English, 24 speakers of six first languages, sound-level error labels on 3,599
      recordings): CC BY-NC 4.0, downloaded through a form.
    - PoLKo (Polish learners' texts): CC BY-NC-SA 4.0.
  - **Licences that conflict:** Falko (German): CC BY 3.0 on its pages, but its licence agreement
    limits it to non-commercial, non-profit research. SweLL-gold (Swedish): its statistics are
    CC BY 4.0; its full texts need an application, under CLARIN terms that include no redistribution.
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
      other languages): CC BY-NC-SA 3.0 by default, but its ground rules say the data can't be included
      in models (written for commercial users) and can't be uploaded to AI services that keep it.
    - Kolipsi-1 and -2 (German, Italian): CLARIN academic licence, non-commercial, no redistribution.
    - Languages in Migration (Czech, German interviews, LINDAT; the "Language Biographies" corpus):
      Czech National Corpus terms for academic use.
    - UniversalCEFR (texts in Czech, German, English, Spanish, French, Hindi, Italian, Dutch,
      Portuguese, Russian): non-commercial research; each part keeps its own licence, some gated.
  - **Can't be used here:** ICLFI (Finnish): CLARIN restricted licence, with a research plan, and
    copies can't leave Kielipankki's servers. ASK (Norwegian): restricted, searched through an
    interface only.
  - **Licence not found:** CEDEL2 (Spanish; 2.5% of it spoken), COPLE2 (Portuguese), the Russian
    Learner Corpus (its 2024 paper is CC BY-NC 4.0, which may not cover the data), Trinity Lancaster
    (English exam transcripts, B1–C2, free for research through Sketch Engine), GeWiss (German,
    Polish; registration, with restricted parts). "ItalSerb" (Italian) wasn't found under that name.
  - **No learner data named in the search** for Danish, Greek, Indonesian, Romanian, Slovak, Serbian,
    Swahili, Turkish and Ukrainian, which would have native speech only. Hungarian and Dutch appear
    only in SLABank's language list, and Dutch and Hindi only as texts in UniversalCEFR.

## Levels and scenarios

A second dimension beside the help modes: how hard the language is, on the scale the international
proficiency tests use. The fixed list of scenarios is replaced by scenarios for each level.
The plan, broken into tasks, is [docs/plans/levels-and-scenarios.md](docs/plans/levels-and-scenarios.md).
The band setting (Basic or Independent) is built (see DECISIONS.md); each band's scenarios aren't yet.

- **Research the bands first.** The band descriptors, the oral exams' task shapes and the topics
  (the CEFR's themes, one list for every language) are done; see
  [docs/research/bands.md](docs/research/bands.md). Before building, study what each band
  actually asks of a speaker: the CEFR's descriptors (its 2020 Companion Volume has detailed ones
  for speaking and interaction) and the oral parts of the tests (DELF, DELE, Goethe, TYS and the
  others, from their free sample papers). That gives the band's task lists, and what to measure.
- **Investigate the Proficient band (C1–C2) with models other than the phone's.** A learner at
  C1–C2 can already talk with a general assistant such as Claude directly. In a first French test,
  Gemma E4B's language reached C1 (idiom, register, structured turns), but it agreed with every
  point the learner made instead of challenging them, and it had little of C2's humour, irony and
  allusion. See "Investigate models other than the phone's" under Models.
- **Each band's scenarios.** A fixed list for each band: the scenarios the oral exams use at its
  levels (A1–A2 for Basic, B1–B2 for Independent), from the research. The exams are only the source;
  nothing is tested. A scenario at a level both bands cover is in both lists. Each scene is set
  where the language is spoken (a warung, not a Parisian café, for Indonesian). The scenarios and
  their settings are written ahead by Claude, not generated by Gemma. The lists are in the plan, for
  review.
- **Choosing a scenario.** A dropdown in New conversation: No Scenario, Random, 2 Card, then each of
  the band's scenarios by name. Random picks one; 2 Card draws two, shown as cards, and the learner
  picks one, as the exams do. The app's random numbers draw them, never Gemma. The chosen scenario's
  card stays above the conversation.
- **No Scenario.** Kept in every band, as the option with no scene (today's Default).
- **Investigate judging the band in the background during Free talk.** The learner's band judged from
  their Free talk conversations by the band scorer (above) in a background job, from recordings Free talk keeps for it, deleted
  once they've been graded. Once it grades, words from the learner's own language could be marked
  wrong at chosen bands.
- **Investigate measuring how common the words are, at each band.** For the band evals and the
  translation evals: the share of a reply's or translation's words that are common in the language.
  It needs a frequency list for each of the 25 languages.
- **Openings.** Since the scenarios are fixed, each one's openings are written ahead by Claude and
  shipped, for each band, register and language.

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
