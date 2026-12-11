# Credits

Third-party work Pedant uses, and the licenses it's used under.

- **Logo:** the capital P from [Potta One](https://fonts.google.com/specimen/Potta+One), by the
  Potta Project Authors. The app's name at the top of the page is in Potta One too, bundled with the
  app with only its Latin letters kept. SIL Open Font License 1.1; see
  [licenses/PottaOne-OFL.txt](licenses/PottaOne-OFL.txt).
- **Typeface:** [Plus Jakarta Sans](https://fonts.google.com/specimen/Plus+Jakarta+Sans), by the
  Plus Jakarta Sans Project Authors, bundled with the app. SIL Open Font License 1.1; see
  [licenses/PlusJakartaSans-OFL.txt](licenses/PlusJakartaSans-OFL.txt).
- **Telling speech from silence:** [Silero VAD](https://github.com/snakers4/silero-vad), by the
  Silero Team, bundled with the app as packaged by sherpa-onnx. MIT License; see
  [licenses/SileroVAD-MIT.txt](licenses/SileroVAD-MIT.txt).
- **Pronunciation model:** [ZIPA](https://github.com/lingjzhu/zipa) (Zhu, Samir, Chodroff and
  Mortensen, "ZIPA: A family of efficient models for multilingual phone recognition", ACL 2025),
  the large CR-CTC model with noisy-student training
  ([anyspeech/zipa-large-crctc-ns-800k](https://huggingface.co/anyspeech/zipa-large-crctc-ns-800k)),
  downloaded on first use and used unchanged. Licensed
  [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/).
- **Running the speech models directly:** [ONNX Runtime](https://github.com/microsoft/onnxruntime)'s
  C API headers, by Microsoft, in `app/src/main/cpp/onnxruntime` (ONNX Runtime itself comes with
  sherpa-onnx). MIT License; see [licenses/ONNXRuntime-MIT.txt](licenses/ONNXRuntime-MIT.txt).
- **Audio features for ZIPA:** the filterbank and resampler in `Fbank.kt` are Kotlin ports of
  [kaldi-native-fbank](https://github.com/csukuangfj/kaldi-native-fbank) (from Kaldi), Apache License
  2.0, see [licenses/kaldi-native-fbank-Apache-2.0.txt](licenses/kaldi-native-fbank-Apache-2.0.txt);
  its FFT is a port of [KISS FFT](https://github.com/mborgerding/kissfft) by Mark Borgerding,
  BSD 3-Clause License, see [licenses/KissFFT-BSD-3-Clause.txt](licenses/KissFFT-BSD-3-Clause.txt).
- **Voices:** [Piper](https://github.com/rhasspy/piper) voices, downloaded on first use, most as
  packaged by sherpa-onnx. The Ukrainian voice, tetiana, is from
  [ukrainian-tts-datasets](https://github.com/egorsmkv/ukrainian-tts-datasets) (Apache 2.0).
- **Dictionaries:** a separate download, not part of the app.
  - Built from [English Wiktionary](https://en.wiktionary.org), text by Wiktionary contributors,
    licensed [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/).
  - Extracted with Wiktextract via [kaikki.org](https://kaikki.org): Tatu Ylonen, "Wiktextract:
    Wiktionary as Machine-Readable Structured Data", LREC 2022.
  - Meanings are ordered using counts from [Universal Dependencies](https://universaldependencies.org)
    treebanks licensed CC BY-SA or CC BY. Each dictionary's `meta` table names the ones used.
