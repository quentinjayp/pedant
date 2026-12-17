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
| Word for word the same | 22 of 37 | 12 of 35 | 34 of 72 |

- **Basic mostly merges them:** "would like" becomes "want", as the Basic band's instructions keep
  translations simple. Kept apart only in Czech (both registers), German (casual), Serbian (formal),
  Swahili and Turkish (both registers).
- **Independent keeps them apart in most languages:** Czech isn't learned at Independent; Danish
  ("gerne"), German, Greek, English, Finnish, Polish, Portuguese (casual), Russian, Serbian, Swahili,
  Turkish, and in the formal register Spanish ("¿Qué le gustaría?"), French ("vous aimeriez"), Hindi,
  Dutch ("graag") and Ukrainian.
- **Never kept apart:** Italian ("Cosa vuoi?", formal "Cosa vuole?" at Basic and "Cosa desidera?" at
  Independent, for both), Norwegian, Swedish, and Indonesian (only word order changes).
- **Other faults:**
  - Serbian casual gave "Šta ti treba?" (what do you need?) for "want".
  - Finnish Basic formal gave the casual "haluat" for "want".
  - Polish Independent formal gave the casual "byś" for "would like".
  - Hindi Basic formal gave "आप क्या चाहते हैं?" (what do you want?) for "would like".
  - German formal and Portuguese Independent formal gave the polite form for "want" too.
