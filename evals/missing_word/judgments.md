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
