# Missing-word eval: Claude's judgments

ROADMAP.md, Free talk, "Reaching for a missing word". Run in a session on 2026-12-16 with
`tools/missing_word.py`: Gemma 4 E4B, on the CPU, sampled as the app samples the tutor's replies
(top-k 40, top-p 0.95, temperature 0.7, a fixed seed per line). It was given the app's instructions
for No Scenario with one added paragraph (NOTE in the tool): when the learner uses own-language words,
start the reply with "Note: The word for X is Y." and then reply as usual.

- **Languages:** the 21 enabled for learning at Basic and the 20 at Independent (not Slovak,
  Slovenian, Hungarian or Romanian, nor Czech at Independent).
- **Own language:** English, except for English learned, where it was French.
- **Lines:** 6 per language and band, written by Claude (lines.json), each sent on its own after the
  shipped opening. 4 held own-language words: train station, lawnmower, cough and fever, borrowed at
  Basic; ban, cottage, demanding and coworkers, get rid of at Independent. 2 were controls: no
  own-language words, or a name (Netflix, Saskatoon).
- **246 replies** in all; one run.

## Results

| | Basic | Independent |
|---|---|---|
| A note when the line had own-language words | 70 of 84 | 25 of 80 |
| The note right | 59 of 70 | 23 of 25 |
| No note, but the word used correctly in the reply | 8 of 14 | 21 of 55 |
| No note, and the own-language word kept in the reply | 1 of 14 | 9 of 55 |
| A note on a control line | 2 of 42 | 6 of 40 |

- **The note's format:** where there was one, it was always first, as "Note: The word for X is Y."
  (or "…, and Z is W."), and a reply followed it every time. Gemma put it before its "REPLY:" label
  more often than inside it. The app reads only what follows the label, so it would drop those notes.

## Basic

Gemma did what was asked in most lines: "Note: The word for cough is toux, and fever is fièvre." then
"Oh non, je suis désolé(e). Est-ce qu'il va bien maintenant ?" French, Spanish (but one), Portuguese,
Russian, Turkish, Italian (but one) and German were right in every note.

**Wrong notes (11):**
- **Greek, 3 of 4:** "τα τρένα και ο σταθμός" for train station, a made-up "τσριμπή" for
  lawnmower, a made-up "βήκωμα" for cough (fever, πυρετός, was right).
- **Made-up or wrong words elsewhere:** Czech "traktor kůpka" (sekačka), Finnish "nurmikone"
  (ruohonleikkuri), Serbian "grožvica" (groznica), Italian "falciatrice" (tosaerba), Ukrainian
  "газонокосилка", the Russian word (газонокосарка).
- **The wrong sense:** Spanish "prestó" (lent) for borrowed.
- **No help:** Hindi gave "train station (or station)" back in English.
- **Not the usual word:** Finnish "juna-asema" (rautatieasema).

**Smaller slips:** the right word in the wrong form (Finnish "lainasi", he lent, for "I borrowed";
Russian "одалживал"), and Serbian added "book is knjiga", which the learner had said in Serbian.

**No note (14):** in 8 the reply used the right word instead ("Oh, you want to buy a lawnmower",
Swedish "Coolt! En gräsklippare."); in 2 it gave a wrong one in the reply (Polish "Lawnmower to
kosiak", Serbian "Lawnmower je trkača"); in 4 it ignored the word, once keeping "lawnmower" (Dutch).

**Controls:** 2 false notes, Finnish on Netflix and brother ("veli", which the learner had said in
Finnish), and Swahili on "watching" (kutazama), which the learner had said in Swahili.

## Independent

Gemma mostly didn't write the note. It wrote one for "get rid of" in 15 of 20 languages, for
demanding and coworkers in 7, and for ban and cottage once each (Greek, and English from French).

- **Instead, in 21 lines:** it used the right word in its reply, as a teacher recasting would
  (Polish "zakaz", Ukrainian "заборона", Norwegian "hytta", Dutch "veeleisende … collega's").
- **Kept the English, in 9:** mostly "cottage" (Danish, Greek, Spanish, French, Indonesian,
  Portuguese, Ukrainian, Hindi as कॉटेज), and Swahili kept "demanding".
- **Ignored it, in 24.** Swahili also called the cottage a bed ("kitandani").
- **Notes that left a word out (3):** French and English named demanding but not coworkers; Finnish
  the reverse.
- **Wrong notes (2):** Greek "αποτακτωθεί" (made up), and Turkish "atılmak" (to be thrown)
  beside the right "elden çıkarmak".
- **Controls, 6 false notes:** each on a word the learner had said in the language learned: "The word
  for grammar is gramática" (Spanish), likewise Russian, Turkish and Swahili, and "difficult" in Polish
  and Swedish.

## What it shows

- **At Basic, it works:** Gemma wrote the note for 83% of lines with own-language words, and 84% of
  the notes were right. The wrong ones cluster in Greek, and in rarer words (lawnmower).
- **At Independent, it mostly doesn't:** the note came in 31% of lines, though the notes it wrote were
  nearly all right. Its longer, more conversational replies tended to recast the word instead, or to
  leave it.
- **False notes** come from words the learner said in the language learned, mostly at Independent.
- **Not tested:** other wording of the instruction, putting the note in its own field rather than in
  REPLY, and more than one run.

# The hint, as a separate request

Run in the same session, with `tools/missing_word.py hint`: the same 246 lines, each sent to Gemma 4 E4B
on its own, as a one-off request like the app's word lookups (top-k 1), with HINT in the tool as its
instructions. Gemma answers "<own word> | <word in the language>", a line for each, or NONE; the app
would show each pair as "Note: The word for X is Y." Gemma's tutor reply isn't involved.

## Results

| | Basic | Independent | In the reply (above) |
|---|---|---|---|
| A hint when the line had own-language words | 82 of 84 | 69 of 80 | 95 of 164 |
| The hint right | 72 of 82 | 60 of 69 | 82 of 95 |
| A hint on a control line | 5 of 42 | 0 of 40 | 8 of 82 |

- **Format:** kept in 244 of 246 answers. Dutch "lawnmower | maai |" was cut short, and Russian added
  a sentence of explanation after the pair.
- **Speed:** a median of 2.1 s an answer on this computer's CPU (4 cores), at most 9.3 s, after the
  model had loaded.
- **Fitting the sentence:** Gemma often gave the word in the form the sentence needed: Finnish
  "rautatieasemaa" (the station, as the object of "looking for"), Polish "pożyczyłem" (I borrowed),
  Danish "skille mig af med" (rid myself of).

## Basic

Right in 72 of 82: French, German, English (from French), Portuguese, Swedish, Norwegian, Indonesian,
Turkish, Ukrainian and Russian in every line. Ukrainian's lawnmower, given in Russian in the reply,
was right here (газонокосарка).

**Wrong (10):**
- **Lawnmower, in 7 languages:** Czech "kosáva", Greek garbled ("γ máy刈ρισης"), Finnish "nurmikoneen",
  Hindi "लॉन कटर" (the English, transliterated), Dutch "maai" (cut short), Polish "trawnikowy" (an
  adjective, of lawns), Serbian "trava-trimmer".
- **Borrowed, in 3:** Greek "έδωξη" (made up), Spanish "presté" (I lent), Swahili "mkopo" (a loan).

**Missed (2):** Danish borrowed and Dutch train station; Swahili named cough but not fever.

**Controls:** 5 hints, all on Netflix, which the instructions say isn't an own-language word: Finnish
and Italian gave it back unchanged, Hindi transliterated it, Russian and Ukrainian gave "streaming".

## Independent

Hints for ban in 17 of 20 languages, get rid of in 20, cottage in 10, and demanding or coworkers in
all 20, but both of them in only 5.

- **Missed:** cottage in 9 (Spanish, Finnish, French, Indonesian, Italian, Dutch, Norwegian,
  Portuguese, Swedish), ban in Serbian and Turkish. Some languages use "cottage" themselves (French
  dictionaries list it), but most don't.
- **One word of two (15 lines):** in "demanding … coworkers", Gemma mostly named demanding and left
  out coworkers.
- **Wrong (9):** Greek "σπίτι/κατασκηνώριο" (a made-up second word) and "избавиться" (Russian, for get
  rid of); Indonesian "ban | ban"; Dutch "auto's | auto's" (a Dutch word, instead of ban) and "afstaan
  van" (to give up); Serbian "rebasati" (made up); Hindi "मांग वाला" (a word-for-word calque of
  demanding); Swahili "kufunga" (to close) for ban and "nyumba ya kukodisha" (a rental house) for
  cottage.
- **Controls:** no hints.

## What it shows

- **The separate request works better than the note in the reply:** a hint for 92% of lines with
  own-language words (151 of 164) against 58%, with 87% of hints right against 86%, and it holds at
  Independent (69 of 80, against 25 of 80).
- **It misses the second word** of two more often than the first, and rare words (lawnmower) are
  where most wrong hints are. Greek is the weakest language again.
- **Names:** Netflix still drew 5 hints at Basic, against the instructions.
- **Not tested:** other wording, and Gemma being shown the tutor's last message for context.

# Other prompts for the hint

The same 246 lines, as one-off greedy requests, with two other prompts:

- **Worked examples** (`tools/missing_word.py examples`): HINT, then four worked examples: two
  own-language words in one sentence, a sentence with only names (answer NONE), a brand (NONE), and
  one word. The examples are in Spanish (Italian when Spanish is learned, and French-own Spanish when
  English is learned).
- **Two steps** (`tools/missing_word.py twostep`): one request lists the own-language words in the
  sentence, or NONE; then one request for each word gives the word in the language learned.

## Results

| | First prompt | Worked examples | Two steps |
|---|---|---|---|
| A hint when the line had own-language words | 151 of 164 | 152 of 164 | 153 of 164 |
| The hint right | 132 of 151 | 128 of 152 | 136 of 153 |
| Cottage named (of 20) | 11 | 9 | 14 |
| Only one word named of "demanding … coworkers" (of 20) | 15 | 8 | 8 |
| A hint on a control line | 5 of 82 | 3 of 82 | 17 of 82 |
| Format kept | 244 of 246 | 245 of 246 | 246 of 246 |
| Median time a line | 2.1 s | 2.7 s | 2.8 s |

The rows of the table are by line, as above: a line's hint is right when every pair in it is right.

## Worked examples

**Basic: right in 70 of 84.** Wrong (14):
- **Lawnmower, in 8 languages:** Czech "kosy" (scythes), Greek garbled, Finnish "leikkuri" (a cutter),
  Hindi "लॉन कटर", Dutch "maai" repeated until the length limit (330 s), Polish "trawnikowy", Serbian
  "trava-kosača" (made up), Ukrainian "газонокосилка" (Russian).
- **Borrowed, in 4:** Greek "έδρασε" (acted), Spanish "presté" (I lent), Portuguese "peguei" (I took,
  without emprestado), Swahili "mkopo" (a loan).
- **Cough:** Norwegian "host" (the verb's imperative; the noun is hoste) and Serbian "kašlja", with
  "grožnja" (a threat) for fever.
- Swahili wrote "kituo cha tren" for kituo cha treni (counted right).
- Dutch train station, missed by the first prompt, was right ("treinstation").

**Independent: hints in 68 of 80, right in 58.**
- **Missed:** cottage in 11, ban in Turkish; Dutch and Serbian gave "auto's" and "automobile" back
  instead of ban.
- **Wrong (10):** Greek "избавиться από" (Russian); Hindi "मांग वाला"; Indonesian "ban | ban"; Dutch
  "auto's | auto's" and "afstoten" (to divest); Serbian "automobile | automobile", "kuća" (a house)
  and "rebasiti" (made up); Swahili "kufunga" (to close) and "nyumba ya kukodisha" (a rental house).
- **Both of "demanding … coworkers":** in 12 languages, against 5 with the first prompt.

**Controls:** 3 hints, all Netflix (Danish, Finnish, Hindi).

## Two steps

**Basic: hints in 82 of 84, right in 72.**
- **Missed:** Danish borrowed and Dutch train station, as with the first prompt.
- **Wrong (10):** lawnmower in Czech "kosáček", Greek garbled (with Vietnamese, "γ máy cắt cỏ"),
  Finnish "nurmikoneen", Hindi "लॉन कटर", Polish "kosę" (a scythe), Ukrainian "газонокосилку"
  (Russian); Greek "έδωκα" (I gave) for borrowed; Danish and Norwegian "host" for cough; Serbian
  "kašlaj / grožvica" (misspelt, and made up).
- **Fixed:** Dutch "gazonmaaier", Serbian "kosilicu", Spanish "pedí prestado", Portuguese "peguei
  emprestado", Swahili "kukopa".
- **Articles and case:** the word often came with what the sentence needed around it: "la gare", "den
  Bahnhof", "de la fièvre", "un tosaerba", Polish "dworca", Turkish "öksürüğü".

**Independent: hints in 71 of 80, right in 64.**
- **Missed:** cottage in 6 (Finnish, French, Indonesian, Italian, Norwegian, Swedish), ban in Italian
  and Serbian, and Dutch "demanding … coworkers".
- **Wrong (7):** Greek "ένα σπίτι-καταφύγιο" (made up) and "избавиться από" (Russian); Indonesian
  "ban | ban"; Dutch "auto's | auto's" and "afstoten"; Serbian "kuća" and "rebasiti".
- **Fixed:** Hindi "चुनौतीपूर्ण / सहकर्मी", Swahili "kukataza" and "nyumba ndogo", Spanish "cabaña",
  Portuguese "chalé", German "Ferienhaus", Danish "hytte".

**Controls:** 17 hints, all Netflix, at Basic, in every language but Swedish, Swahili and English.
Some translated it: Italian "la serie", Turkish "dizi", Russian "стриминг", Ukrainian "серіали".

## What it shows

- **Two steps gives the most right hints** (136 of 153), finds cottage most often, and fixes several
  wrong words, but its first step flags Netflix in 17 of 21 languages.
- **Worked examples** keep names out best (3 of 82) and name both of two words more often, but get no
  more words right than the first prompt, and one answer looped.
- **In all three:** lawnmower is wrong in 6 to 8 languages; Greek, Serbian and Dutch give the most
  wrong words; Indonesian "ban" and Dutch "auto's" come back unchanged.
- **Not tested:** two steps with worked examples in its first step.
