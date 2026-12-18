# "What do you want?" and "What would you like?"

Run with `tools/want_like.py`: both sentences translated as the learner's line, with the app's
translate instructions, by Gemma 4 E4B (always the likeliest next word), at each band the language
can be learned at, casual and (where the language has a formal "you") formal. 72 pairs. The learner's
own language is English, or French when English is learned ("Qu'est-ce que tu veux ?", "Qu'est-ce que
tu voudrais ?"). Judged by Claude, in a session.

## Results

| | Basic | Independent | All |
|---|---|---|---|
| Kept apart ("would like" polite or conditional, "want" plain) | 7 of 37 | 21 of 35 | 28 of 72 |
| Word for word the same | 24 of 37 | 10 of 35 | 34 of 72 |

- **Basic mostly merges them:** "would like" becomes "want", as the Basic band's instructions keep
  translations simple. Kept apart only in Czech (both registers), German (casual), Serbian (formal),
  Swahili (casual, its only register) and Turkish (both registers).
- **Independent keeps them apart in 21 of 35** (Czech isn't learned at Independent): in both
  registers in Greek, Finnish, Russian and Turkish; in casual in Danish ("gerne"), German, English,
  Polish, Portuguese and Swahili; and in formal only in Spanish ("¿Qué le gustaría?"), French ("vous
  aimeriez"), Hindi, Dutch ("graag"), Serbian and Ukrainian. Polish formal is counted too, though
  "would like" there is in the casual form; Serbian casual isn't, as "want" became "need".
- **Never kept apart:** Italian ("Cosa vuoi?", formal "Cosa vuole?" at Basic and "Cosa desidera?" at
  Independent, for both), Norwegian, Swedish, and Indonesian (only word order changes).
- **Other faults:**
  - Serbian casual gave "Šta ti treba?" (what do you need?) for "want".
  - Finnish Basic formal gave the casual "haluat" for "want".
  - Polish Independent formal gave the casual "byś" for "would like".
  - Hindi Basic formal gave "आप क्या चाहते हैं?" (what do you want?) for "would like".
  - Hindi casual used the formal आप/आपको: for both sentences at Basic, and for "would like" at
    Independent.
  - German formal and Portuguese Independent formal gave the polite form for "want" too.
