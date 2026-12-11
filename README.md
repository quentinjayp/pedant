# pedant

Pedant is a free, offline language learning app for Android. You hold a conversation with an AI tutor in one of 25 languages. The goal is replicating conversations with a 'native speaker' while giving you aids to learn pronunciation, vocabulary and grammar organically through conversation instead of rote learning. [CEFR](https://www.coe.int/en/web/common-european-framework-reference-languages/level-descriptions) is used as the basis for structuring conversation levels and learning aids and there is ongoing work to give this more structure.

No data is collected, and all models are local.

## Motivation

Pedant asks whether small, purpose-made models, each doing one part of the job, can do computer-assisted pronunciation training on a phone, offline, in many languages. The pronunciation graders that document their methods run on servers and mostly grade English.

It also asks what happens when a small scorer is trained on the outputs of several such models together: a recognizer that hears sounds, one that hears words, a pitch tracker and a voice, each with its own errors, combined by what the scorer learns rather than by fixed rules.

## Included

- **LLM:** Gemma 4 E4B
- **Speech-to-text:** Meta Omnilingual ASR CTC 300M
- **Pronunciation:** ZIPA (Zipa-Cr-large, noisy student)
- **Text-to-speech:** Piper
- **Text to phonemes:** espeak-ng
- **Word dictionaries:** English Wiktionary, via kaikki.org (Wiktextract)
- **Language scaffolding:** CEFR levels

## License

GPL-3.0-or-later; see [LICENSE](LICENSE). Third-party work is credited in
[CREDITS.md](CREDITS.md).
