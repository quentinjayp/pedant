# Pronunciation grading in Pedant: a survey

This is a survey of how pronunciation is graded by computer, set against Pedant's current pipeline. Sections 1 to 4 report only what the sources say, with a link on each claim. Pedant's own results come from docs/research/stt.md (FLEURS). My own views are kept apart, in the last section.

## 1. Industry practice

| Product | Runs where | What it scores | Method, as documented | Agreement with humans | Languages |
| --- | --- | --- | --- | --- | --- |
| Microsoft Azure Pronunciation Assessment | Cloud | Phone, syllable, word and sentence accuracy; fluency; completeness; prosody; error types (omission, insertion, mispronunciation, unexpected break, missing break, monotone) | Hierarchical transformer over phone, word and senone features taken from the speech recognizer's acoustic model, with neural GOP features and ordinal regression. Pretrained on TTS-made augmented data, also for low-resource locales. Labels from 3 to 5 experts. Trained on 100,000+ hours of native speech. | "PCC above 0.5" in the [transparency note](https://learn.microsoft.com/en-us/azure/foundry/responsible-ai/speech-service/pronunciation-assessment/transparency-note-pronunciation-assessment); 0.656 phone PCC on speechocean762 vs human 0.679 in the [blog](https://techcommunity.microsoft.com:443/t5/azure-ai-services-blog/speech-service-update-hierarchical-transformer-for-pronunciation/ba-p/3740866) | Many locales; prosody, syllables and IPA phone names en-US only ([how-to](https://learn.microsoft.com/en-ca/azure/ai-services/speech-service/how-to-pronunciation-assessment), [limitations](https://learn.microsoft.com/en-us/azure/foundry/responsible-ai/speech-service/pronunciation-assessment/characteristics-and-limitations-pronunciation-assessment)) |
| Speechace | Cloud API | Scripted and open-ended speech; maps to Speechace, IELTS, PTE, TOEIC and CEFR scales | A neural network trained on human ratings of comprehensibility, accentedness and intelligibility, with weights per language ([patent US11527174](https://patents.google.com/patent/US11527174)) | Not published in the sources read | en-us, en-gb, fr-fr, fr-ca, es-es, es-mx, de-de; stress and intonation English only ([API docs](https://api-docs.speechace.com/llms-full.txt)) |
| ELSA | Cloud (websocket), thin app | Phones, word prominence, intonation, grammar, CEFR vocabulary | CTC recognizer fine-tuned on 100+ hours of app data; mispronunciation detection by a multi-distribution DNN; intonation from pitch and energy contour variation; prominence from features around vowel nuclei ([Anguera et al., SLaTE 2023](https://www.isca-archive.org/slate_2023/anguera23_slate.pdf)) | 0.897 with IELTS overall; 35% exact, 81% within half a band (overall score, not pronunciation alone) | English |
| Duolingo app | Phone maker's recognizer (Apple, Google) | Whether the sentence was recognized | Phone recognizers plus simple text comparison; more lenient grading of beginners planned; own speech tech being built for Gaelic, Swahili and Navajo ([Duolingo blog](https://blog.duolingo.com/how-were-improving-learning-with-anonymized-speech-data)) | Not published | App languages |
| Duolingo English Test | Server | Six subconstructs; pronunciation from the acoustic model's confidence in its transcript; fluency as words per second | Separate models per task type ([technical manual](https://www.peb.ufrj.br/images/documentos/DET-technical_manual-V01.pdf)) | Human–machine r 0.84 vs human–human 0.85 | English |
| Pearson Versant | Server | Manner of speaking: latency, rate, pauses, stress, segment forms in context | Recognizer tuned to learner accents; feature subscores; GSE scale mapped to CEFR (B1 43–50, B2 59–66, C1 76–84) ([validation report](https://pearson.com/content/dam/one-dot-com/one-dot-com/pearson-languages/en-gb/pdfs/versant-resources/validation-report-versant-by-pearson-english-speaking-and-listening-test.pdf)) | Manner of speaking r .85 (n 260); overall r .96 | English |
| ETS SpeechRater | Server | Fluency, pronunciation, vocabulary, grammar features | Pronunciation from acoustic-model likelihood (amscore), from a native-adapted aligner run on the non-native recognizer's words, and vowel durations against native norms; linear regression ([N09-1050](https://preview.aclanthology.org/fix_video/N09-1050.pdf), [v5](https://www.ets.org/research/policy_research_reports/publications/report/2018/jyzm.html)) | Single pronunciation features \|r\| 0.36–0.48 with holistic scores | English |
| Cambridge auto-marker | Server | Holistic 0–6, mapped to CEFR | Deep density network regression over fluency, pronunciation (phone distance features, recognizer word confidence) and language-model features; pronunciation not scored on its own ([Nicholls et al. 2023](https://www.isca-archive.org/interspeech_2023/nicholls23_interspeech.pdf)) | Not given in the sources read | English |
| Google Search practice | Server | Each "soundbite" against the expected pronunciation, with tips | No technical detail published ([Google blog](https://blog.google/products/search/how-do-you-pronounce-quokka-practice-search/)) | Not published | American English, Spanish to follow |
| Flowchase | Server | Segments and suprasegmentals | wav2vec2 with joint alignment and recognition ([arXiv 2307.02051](https://arxiv.org/pdf/2307.02051)) | No metrics | English |

What the products have in common:

- **Split into parts:** none of the documented systems uses one model for everything. ETS combines features by linear regression, Cambridge by a regression network over feature groups, Versant by subscores, the Duolingo English Test by a model per task, ELSA by separate modules for sounds, intonation, prominence and grammar, and Azure by a scorer over features from its recognizer (sources in the table).
- **Recognizer as the base:** the pronunciation signal is drawn from the speech recognizer's own probabilities: GOP in Azure, amscore in ETS, transcript confidence in the Duolingo English Test, word confidence at Cambridge.
- **Native or learner reference:** Azure and ETS measure against native speech; Versant tunes its recognizer to learner accents. The sources don't compare the two choices.
- **Prosody is English-first:** Azure grades prosody in en-US only, Speechace grades stress and intonation in English only, and Google's tool is American English.
- **Target is intelligibility:** Speechace trains on comprehensibility, accentedness and intelligibility ratings, which matches the CEFR phonology scale quoted in docs/research/bands.md.
- **All server-side:** every system with a documented method runs in the cloud. Offline SDKs exist (search results show SpeechSuper and ispikit for Android), but I didn't verify how they work.

## 2. Small models for each part of the problem

### Phone recognition

| Model | Size | Licence | Results | Phone fit |
| --- | --- | --- | --- | --- |
| ZIPA large, CR-CTC noisy student (in Pedant) | 300M | CC BY-NC-SA 4.0 | In-domain PFER 2.70 ([POWSM paper](https://arxiv.org/html/2510.24992v2)); best on the L2 proficiency probe, 40.8 ([PRiSM](https://arxiv.org/html/2601.14046)) | Runs now via sherpa-onnx |
| ZIPA small | 64M | CC BY-NC-SA 4.0 | Not compared in the sources read ([ZIPA paper](https://arxiv.org/html/2505.23170v1)) | Smaller download and memory |
| POWSM | 350M, attention encoder-decoder | Not checked | In-domain PFER 2.62. L2-ARCTIC 11.32 vs ZIPA large 9.74 vs W2V2Phoneme 9.86; speechocean762 17.84 vs 15.58 vs 13.60; EpaDB 11.86 vs ZIPA noisy student 14.63 vs W2V2Phoneme 9.90 ([POWSM paper](https://arxiv.org/html/2510.24992v2)) | Decodes step by step, so slower than CTC |
| PhoneticXEUS | 580M | Code released; licence not stated | Accented English PFER 10.6, tied with ZIPA; multilingual 17.7 vs ZIPA noisy student 19.0 ([paper](https://arxiv.org/html/2603.29042v1)) | Twice ZIPA's size |
| wav2vec2-xlsr-53-espeak-cv-ft | about 300M | Apache-2.0 | Trained on Common Voice with espeak phone labels ([model card](https://huggingface.co/facebook/wav2vec2-xlsr-53-espeak-cv-ft)). The POWSM paper's "W2V2Phoneme" is likely this family, which I didn't confirm | Same size class as ZIPA |
| BranchShine | 33M | Not released | PFER 3.92 vs ZIPA noisy student 2.15 ([paper](https://arxiv.org/pdf/2606.22824)) | Not available |
| WavLM Base+ children's model | 94M, about 360 MB | Not checked | CER 0.31, English children ([paper](https://arxiv.org/pdf/2608.10206)) | Built for edge devices |

- **Faithfulness:** PRiSM found encoder-CTC models most faithful to the signal, while autoregressive models and audio LLMs normalise learners' speech toward the canonical form. It also found ZIPA and POWSM insert phones when audio is masked, leaning on expected phone sequences ([PRiSM](https://arxiv.org/html/2601.14046)).
- **Bias:** ZIPA shows higher phone error rates for non-native speaker groups ([paper](https://arxiv.org/pdf/2606.11639)).
- **Labels:** ZIPA's training labels come from G2P, which the authors say smooths over variation. The two tools named are Epitran and CharsiuG2P ([ZIPA paper](https://arxiv.org/html/2505.23170v1)). CharsiuG2P is trained mostly on WikiPron, so part of ZIPA's labels trace back to Wiktionary (see Where the expected sounds come from).

### Letter recognition: Omnilingual ASR

Pedant already runs Omnilingual CTC 300M, int8, through sherpa-onnx (ModelStore.kt, DECISIONS.md).

- **The family:** wav2vec 2.0 encoders at 300M, 1B, 3B and 7B; CTC models that add one linear layer to an encoder; LLM-ASR models that add a 1.2B decoder; and a 7B zero-shot model. Training used 120,710 hours in 1,690 languages, after self-supervised pre-training on 3.84M hours in 1,239 languages plus 460K hours without a language label ([paper](https://arxiv.org/pdf/2511.09690)).
- **Output:** characters from a 9,812-symbol tokenizer, at 20 ms frames ([paper](https://arxiv.org/pdf/2511.09690), [model card](https://huggingface.co/bezzam/omniasr-ctc-300m-v2)). Meta's own code accepts audio up to 40 seconds. The README lists language conditioning only for the LLM models ([repo](https://github.com/facebookresearch/omnilingual-asr)).
- **Versions:** each model comes as v1 and v2; the README doesn't say what changed. Pedant's download is the 2025-11-12 v1 export (ModelStore.kt).
- **Licence:** code and models are Apache-2.0 ([repo](https://github.com/facebookresearch/omnilingual-asr)).

| CTC model | Parameters | FP32 download | FLEURS-81 CER | Speed on an A100 (RTF) |
| --- | --- | --- | --- | --- |
| 300M | 325,494,996 | 1.3 GiB | 11.8 | 0.001 |
| 1B | 975,065,300 | 3.7 GiB | 8.6 | 0.002 |
| 3B | 3,080,423,636 | 12.0 GiB | 7.8 | 0.003 |
| 7B | 6,504,786,132 | 25.0 GiB | 7.3 | 0.006 |

Sizes and speed are from the README, CER from the paper's Table 5. sherpa-onnx offers the 300M and 1B models in float32 and int8; it gives the 300M int8 file as 348 MB and no size for 1B ([sherpa-onnx](https://k2-fsa.github.io/sherpa/onnx/omnilingual-asr/models.html)).

- **Learner and accented speech:** I found no published result for the CTC models on learner speech. A study of 16 recognizers found Omnilingual 7B worse than the one before it (Canary) on Korean-accented spontaneous English from L2-ARCTIC, and noted that Meta evaluated it on none of five accent benchmarks ([paper](https://arxiv.org/html/2610.17761)). GigaSpeechBench found the LLM 3B model the weakest of its systems on six accented-English sets, for example 37.11 WER on Chinese-accented English against Whisper large-v3's 17.28 ([paper](https://arxiv.org/html/2606.28884v3)). A Pashto benchmark of the 300M CTC model covers read speech only ([paper](https://arxiv.org/pdf/2604.04598v1)).
- **Noise:** in Meta's analysis the 7B CTC model's CER stays below 15 for mid- and high-resource languages in the noisiest recordings, while the 7B LLM model stays at 10 or below ([paper](https://arxiv.org/pdf/2511.09690)).
- **Alignment:** a conversion of 300M v2 for ctc-forced-aligner reports word starts off by 36.8 ms on average on LibriSpeech (the MMS aligner 32.5 ms) and a median of 24 ms on DoReCo (MMS 21 ms). These are the converter's own measurements, on its model card ([Cis Labs](https://huggingface.co/Cis-Labs/omniasr-ctc-300m-forced-aligner)).

### GOP on letter probabilities: an open question

No source tests GOP on Omnilingual. Whether it works is what Pedant's "GOP on Omnilingual", "Changed words" and "Omnilingual in place of ZIPA" tests are for (grading-tests.md). What the sources say about letter-level CTC models in general:

- **For:** letter segments from wav2vec 2.0 letter CTC models told non-native speech from native about as well as phone segments did. In Norwegian, AUROC was 0.88 with letters, 0.89 with gold phone alignments and 0.82 with MFA; in Icelandic, 0.83 with letters and 0.84 with MFA. No dictionary or G2P was needed ([Richter et al. 2023](https://www.isca-archive.org/interspeech_2023/richter23b_interspeech.pdf)).
- **For:** the authors of segmentation-free GOP say their CTC arguments "apply regardless of the nature of the output symbols", though they tested only phonemes ([paper](https://arxiv.org/pdf/2507.16838)).
- **Against:** Richter et al. tested a proxy (native or not), not labelled errors. They say it is untested whether letter alignments are accurate enough to show which letter was wrong, that silent letters put errors on the wrong letter, and that the approach may suit shallow spellings best ([paper](https://www.isca-archive.org/interspeech_2023/richter23b_interspeech.pdf)).
- **Against:** a letter CTC model (XLS-R 300M) for Finland Swedish reached F1 35.0% at the letter level and 48.3% at the word level on learner speech, and its authors judged letter-level feedback unreliable without a link from letters to sounds ([Phan et al. 2025](https://arxiv.org/html/2506.01156v1)).
- **Against:** CTC's peaky probabilities distort Viterbi alignment and make GOP that depends on an alignment unreliable; the segmentation-free method avoids the alignment ([paper](https://arxiv.org/pdf/2507.16838)).
- **Words never said:** a small letter CTC model was overconfident in its probabilities, most of all on unfamiliar speech ([Naowarat et al. 2023](https://www.isca-archive.org/interspeech_2023/naowarat23b_interspeech.pdf)). For BPE CTC models, entropy-based word confidence removed about 40% of words invented over noise-only audio, at the cost of about 5% of correct words, and beat maximum probability by up to 2 times ([Laptev and Ginsburg](https://arxiv.org/pdf/2212.08703)).
- **Pedant's test:** on speechocean762, Omnilingual's word-level GOP correlated with the experts' word accuracy at PCC 0.28–0.30 after fitting (GOP from ZIPA and Omnilingual on speechocean762, below).
- **Another route:** Whisper's word hypotheses converted to phones through a dictionary gave GOP-like features that matched a hybrid system on speechocean762 (PCC 0.747 against 0.753) ([paper](https://arxiv.org/pdf/2603.25150)). That route brings a dictionary back in.

### Letters against sounds across the 25 languages

- **Gained:** no dictionary or G2P in the loop, so neither Wiktionary nor espeak-ng sets the target, and any word with a spelling can be scored ([Richter et al. 2023](https://www.isca-archive.org/interspeech_2023/richter23b_interspeech.pdf)). A fine-tuned Omnilingual would stay Apache-2.0, where a fine-tuned ZIPA carries NC and SA.
- **Lost:** a letter score can only reflect what the spelling writes. Silent letters and letters with several sounds blur which part of a word was wrong (Richter et al., Phan et al. above). Stress and intonation not shown in spelling are out of its reach (my inference).

How regularly letters map to sounds, from one study that ranks 11 of Pedant's languages (reading direction, letters to sounds) ([Marjou 2021](https://aclanthology.org/2021.sigtyp-1.1.pdf)):

| Language | Reading transparency |
| --- | --- |
| sr (as Serbo-Croatian) | 99.3% |
| ru | 97.2% |
| tr | 95.9% |
| fi | 92.3% |
| es | 85.3% |
| pt | 82.4% |
| fr | 79.6% |
| de | 78.0% |
| it | 71.6% |
| nl | 55.7% |
| en | 31.1% |

The study's pronunciations come from Wiktionary, with Russian through the wikt2pron library, so its figures share Wiktionary's transcription habits. It doesn't cover cs, da, el, hi, hu, id, no, pl, ro, sk, sl, sv, sw or uk. Wikipedia lists hi and uk as shallow, el and hu as intermediate, and da and sv as deep, without one study behind the list ([Wikipedia](https://en.wikipedia.org/wiki/Orthographic_depth)).

### Alignment

- **MMS forced aligner:** 23,000 hours, 1,100+ languages, but its 29 tokens are romanised letters made by uroman, not phones ([torchaudio tutorial](https://docs.pytorch.org/audio/stable/tutorials/forced_alignment_for_multilingual_data_tutorial.html)). Licence not checked.
- **Montreal Forced Aligner (MFA):** dictionaries under CC BY 4.0 for 13 of Pedant's languages (cs, de, en, es, fr, pl, pt, ru, sr as Serbo-Croatian, sv, sw, tr, uk) ([releases](https://github.com/MontrealCorpusTools/mfa-models/releases), [docs](https://mfa-models.readthedocs.io/en/latest/dictionary/Urdu/index.html)). It's a desktop tool, suited to preparing data rather than running on the phone.
- **MFA's dictionaries are Wiktionary data:** since MFA 3.0, the dictionaries for its 20 core languages are "largely sourced from WikiPron", which scrapes Wiktionary, and the other 17 are sourced from WikiPron too. Gaps are filled by a G2P model trained on cleaned WikiPron lists. MFA 1.0 used GlobalPhone, which had gaps and transcription errors. A further 34 languages come from VoxCommunis, made with the XPF and Epitran rules ([MFA 2026 paper](https://arxiv.org/pdf/2606.18466)). The English dictionary started from WikiPron's US English list, cleaned by hand ([McAuliffe](https://mmcauliffe.medium.com/creating-english-ipa-dictionary-using-montreal-forced-aligner-2-0-242415dfee32)). For Pedant's languages, MFA's dictionaries hold the same kind of data as Pedant's own Wiktionary dictionaries, not a separate source.
- **CTC alignment on ZIPA's own output:** what Pedant's GOP plan already needs (docs/research/stt.md).

### Scoring each sound (GOP and mispronunciation detection)

| Method | Size | Data | Results |
| --- | --- | --- | --- |
| Alignment-free GOP (GOP-SF-SD) | No extra model | Any CTC model | CMU Kids real errors AUC 0.914; speechocean762 phone PCC 0.648 with GOPT on top; cost grows with frames × (phones + vocabulary); code released ([paper](https://arxiv.org/html/2507.16838v3)). Pedant on FLEURS French: AUC 0.970 vs 0.962 for swapped words, 0.975 vs 0.971 for added words (stt.md) |
| Substitution-aware GOP | No extra model | Any CTC model | Free substitutions beat restricted ones; speechocean762 MCC 0.395 vs 0.365 forced alignment, PCC 0.502 vs 0.297 ([paper](https://arxiv.org/pdf/2506.02080)) |
| GOPT | 27K parameters | speechocean762, Kaldi GOP features (84 values per phone) | Phone 0.612, word accuracy 0.533, stress 0.291, sentence accuracy 0.714, fluency 0.753, prosody 0.760, total 0.742 ([paper](https://arxiv.org/pdf/2205.03432), [code](https://github.com/YuanGongND/gopt)) |
| Token surprisal | HuBERT + k-means + 3-gram | Native speech only | Phone/word/sentence 0.597/0.694/0.688 audio only; 0.661/0.763/0.753 with transcript; supervised HMamba 0.807/0.848/0.843. English only ([paper](https://arxiv.org/pdf/2606.19910)) |
| HiPPO | Not given | Unscripted speech | Phone 0.480, sentence total 0.754 ([paper](https://arxiv.org/pdf/2512.04964)) |
| MDD-LSSG | wav2vec2-xlsr-53 + graph network | L2-ARCTIC | F1 59.52 (precision 61.36, recall 57.79) ([paper](https://arxiv.org/pdf/2606.05569)) |
| Retrieval MDD | HuBERT large | L2-ARCTIC | F1 69.60, but phone error rate 104% ([paper](https://arxiv.org/html/2511.20107v1)) |
| X-MDD | Qwen3-ASR, 1.7B | Mandarin, English | F1 78.68 Mandarin, 58.78 English; on unseen Arabic 38.07 vs 44.14 for a supervised system ([paper](https://arxiv.org/html/2610.23079)) |
| IqraEval 2026 (Arabic) | Frozen xls-r-300m + small TCN head | Arabic | Best F1 0.72; mHuBERT 94M baseline 0.44 ([paper](https://arxiv.org/pdf/2603.29087)) |
| Qwen2-Audio, zero-shot | 7B | English | Never scored poor speech low; scores clustered in the middle ([paper](https://arxiv.org/pdf/2601.16230)) |

Pedant's own comparison results (stt.md): panphon was worse than Pedant's close-sounds table in 8 languages. At 1 false fail in 20, the table caught 16% of single-sound swaps among unlisted pairs and 12% among grouped pairs, against 6% and 4% for panphon.

### GOP from ZIPA and Omnilingual on speechocean762

Pedant's ZIPA and Omnilingual models (the int8 builds the app downloads; Omnilingual is the 300M CTC model, sherpa-onnx-omnilingual-asr-1600-languages-300M-ctc-int8-2025-11-12) were scored on speechocean762's official split: 2,500 training and 2,500 test recordings, with 47,369 test sounds and 15,967 test words, the counts the papers report.

- **Method:** the expected tokens were lined up against each model's per-frame scores by CTC forced alignment. For each token, two GOP values were averaged over its aligned frames:
  - LPP, the expected token's log probability;
  - LPR, how far it falls below the best non-blank token's log probability.
- **ZIPA, per sound:**
  - Each ARPAbet sound was mapped to ZIPA's IPA tokens (for example AY to aɪ, ER0 to ə˞), and a sound of several tokens took their mean.
  - As in the speechocean762 paper, a curve for each sound (quadratic here; the paper doesn't give the degree) was fitted on the training half to turn GOP into a 0–2 score.
  - Correlation (PCC) and mean squared error (MSE) are against the experts' sound scores on the test half.
- **Omnilingual, per word:**
  - Each word's letters were aligned, with Omnilingual's space token between words, and a word's GOP is the mean over its letters.
  - One quadratic curve for all words was fitted on the training half.
  - PCC is against the experts' word accuracy on the test half.

| Model | Level | Measure | PCC, raw | PCC, fitted | MSE, fitted |
| --- | --- | --- | --- | --- | --- |
| Kaldi, LibriSpeech TDNN ([speechocean762 paper](https://arxiv.org/abs/2104.01378)) | Sound | GOP value | Not given | 0.25 | 0.69 |
| ZIPA | Sound | LPR | 0.269 | 0.370 | 0.118 |
| ZIPA | Sound | LPP | 0.138 | 0.402 | 0.115 |
| Kaldi GOP features, SVR ([speechocean762 paper](https://arxiv.org/abs/2104.01378)) | Sound | 84 GOP features | — | 0.45 | 0.16 |
| Kaldi GOP features, GOPT ([paper](https://arxiv.org/abs/2205.03432)) | Sound | 84 GOP features | — | 0.612 | 0.085 |
| Omnilingual | Word | LPR | 0.210 | 0.283 | — |
| Omnilingual | Word | LPP | 0.265 | 0.295 | — |
| Kaldi GOP features, GOPT ([paper](https://arxiv.org/abs/2205.03432)) | Word | Accuracy | — | 0.533 | — |

- **Comparable rows:** ZIPA's fitted GOP is the counterpart of the Kaldi "GOP value" row. The SVR and GOPT rows are trained models over 84 features per sound.
- **Omnilingual:** no published GOP result at word level exists to compare. GOPT's word accuracy is a trained model over sound-level features.
- **MSE:** the speechocean762 paper doesn't say how its MSE was computed, so the MSE columns may not compare.
- **Skewed scores:** 81% of the test sounds have the experts' top score of 2.0, and 90% of the test words have 10.
- **ZIPA against Kaldi:** with one GOP value per sound, ZIPA's fitted LPP scored 0.402 against
  Kaldi's 0.25. It came within 0.05 of the SVR trained on Kaldi's 84 features per sound (0.45).
- **View, untested:** if one ZIPA value nearly matches 84 Kaldi features, GOPT given ZIPA's fuller
  inputs (frame confidences, LPR, durations, the sound comparison) could pass GOPT's 0.612 on Kaldi
  features. Path 1 would test this.

### Word stress

- **Feature model:** an attention model over pitch, intensity and aligner durations, with TTS-made training data, reached 94.8% precision at 49.2% recall in English ([Korzekwa et al.](https://arxiv.org/pdf/2012.14788)).
- **Self-supervised layers:** XLS-R layer 17 encodes stress in Dutch, English, German, Hungarian and Polish; hand-made acoustic features did poorly; what the model learns is language-specific ([Bentum et al., Interspeech 2025](https://www.isca-archive.org/interspeech_2025/bentum25_interspeech.pdf)).
- **GOPT:** word stress PCC 0.291, its weakest score ([paper](https://arxiv.org/pdf/2205.03432)).

### Pitch tracking

| Tracker | Size | Licence | Results |
| --- | --- | --- | --- |
| SwiftF0 | 95,842 parameters in the paper, 14,386 on PyPI | MIT, ONNX | 16 kHz input, 16 ms hop, 46.9–2093.75 Hz; 132.6 ms for 5 s vs CREPE 5,508 ms; harmonic mean 94.07% clean, 91.80% at 10 dB; no speech-only figure ([paper](https://arxiv.org/html/2508.18440v1), [PyPI](https://pypi.org/project/swift-f0/)) |
| PESTO | 130K | Not checked | Under 10 ms latency; tested on PTDB speech ([arXiv 2508.01488](https://arxiv.org/abs/2508.01488v1)) |
| pYIN, SWIPE, small CNNs, FCNF0++ | None to 6.6M | Various | On MDB and PTDB combined: pYIN 89.4%, SWIPE 93.2%, 0.9M models about 98%, FCNF0++ 98.3% raw pitch accuracy ([paper](https://arxiv.org/pdf/2507.11233)) |

### Intonation and rhythm

- **Native templates:** WavLM features compared to up to 5 native recordings by DTW beat human agreement on phones, but intonation reached r 0.33 and 0.41 against human 0.45 and 0.47 ([paper](https://arxiv.org/pdf/2607.13721)).
- **TTS template:** DTW distance to a "golden" TTS rendering gave r −0.77 on TOEFL and −0.88 on speechocean762 total ([paper](https://arxiv.org/pdf/2409.07151v2)).
- **Voice-cloned template:** MFCC DTW against a cloned voice was weak, 0.46 to 0.65 accuracy ([paper](https://web3.arxiv.org/pdf/2507.10985)).
- **Amplitude envelope:** rhythm features alone gave ρ 0.63 for prosody and 0.70 for fluency on speechocean762 ([paper](https://arxiv.org/pdf/2609.24818)).
- **In products:** ELSA uses pitch and energy contour variation; Azure reports a Monotone error (section 1).
- **Questions versus statements:** I found no source on a small model for this.

### Fluency and level

- **Timing features:** a timing composite gave ρ 0.764 on ICNALE; blended with an LLM 0.818; a single human rater 0.62 to 0.73 (about 80 raters scored each recording, and their average is the consensus: one rater against it ρ 0.62, the median rater 0.73); describing pauses in the LLM prompt didn't help ([paper](https://arxiv.org/pdf/2608.26137)).
- **Product features:** words per second (Duolingo English Test), latency, rate and pauses (Versant), fluency features (ETS, Cambridge), from section 1.
- **Fluency measures against level, across studies:** speech rate r .76, mean length of run (syllables
  between pauses) r .72, pause frequency r −.59 (Suzuki et al. 2021 meta-analysis, as cited in
  [arXiv 2608.26137](https://arxiv.org/pdf/2608.26137)). They separate intermediate from advanced
  speakers less well (docs/research/bands.md, "Fluency measures").
- **A timing score against each rated criterion** on ICNALE's Global Rating Archive (n = 130; same
  paper, Table 5). The score uses pauses and speech rate only.

  | Criterion | Raw ρ | ρ with the holistic score held constant |
  | --- | --- | --- |
  | Fluency | .765 | +.44 |
  | Accuracy | .744 | +.27 |
  | Involvement | .739 | +.22 |
  | Intelligibility | .736 | +.22 |
  | Complexity | .713 | −.04 |
  | Comprehensibility | .712 | −.07 |
  | Logicality | .686 | −.17 |
  | Purposefulness | .684 | −.21 |
  | Sophistication | .682 | −.30 |

  - **Raw:** the score tracks every criterion, since stronger speakers do better on all of them.
  - **Held constant:** the link to fluency stays and turns negative for content criteria. The
    authors read it as measuring delivery, not overall level.
- **Prosody on the CEFR scale** (docs/research/bands.md, "Prosodic features"): A1 to B1 ask for
  intelligibility despite a strong influence from other languages on stress, rhythm and intonation;
  B2 for prosody that supports the message; C1 and C2 for stress and intonation used to express
  precise meaning and finer shades of it.
- **Prosody alone against overall level:** Microsoft's prosody score reached ρ .77 against Duolingo's
  holistic ratings, against .82 for Duolingo's scorer and .86 between humans (Cai et al. 2025,
  under "Models feeding models").
- **Filled pauses and repetitions:** not surveyed.

### Models feeding models (stacking)

One model's outputs as another's inputs, as in the roadmap's pronunciation scorer under a band
scorer. In machine learning this is stacking (stacked generalization), a cascade or a pipeline;
none of those words turned up a speaking-assessment study by name, but the shape is the field's norm.

- **The standard pipeline:** a speech recognizer, then features for fluency, pronunciation, prosody
  and text complexity, then a grader for the overall grade; some systems learn the features instead,
  end to end or "in multiple stages" ([Bannò et al. 2022](https://arxiv.org/pdf/2211.08849)).
- **A linear model on top:** ETS's SpeechRater, used in real tests, scores with linear regression
  over its features only, and calls more advanced methods ongoing work
  ([SpeechRater v5.0](https://files.eric.ed.gov/fulltext/EJ1202795.pdf)).
- **Networks under a linear model:** an earlier system for the Spoken CALL Shared Task scored with
  two networks, one on the words and one on the audio, and combined their scores with a linear
  regression; Papi et al. combined several networks by a mixture of experts instead
  ([Papi et al. 2020](https://arxiv.org/pdf/2106.12475)).
- **Duolingo's pronunciation scorer for unscripted speech** (Cai et al. 2025, Duolingo English Test;
  CC BY; [Language Learning](https://onlinelibrary.wiley.com/doi/full/10.1111/lang.70000), read
  from the full text). Not a cascade into a level predictor, as searches suggested: the "ML
  classifier trained to predict the human CEFR rating" was used only to balance the sample by level.
  - **Model:** hierarchical, after Liu et al. (2023): a phoneme recognizer's frame features averaged
    for each sound and joined with embeddings of the expected sounds and their similarity; a
    transformer over the sounds, averaged into words; a transformer over the words, averaged into the
    utterance; one fully connected layer gives the score.
  - **Unscripted speech:** Whisper's transcript serves as the expected text; it's cut into segments
    of 10–35 words, aligned to the audio, each scored, and the response's score is their average
    weighted by duration.
  - **Labels:** 2,624 samples of about 30 seconds from 1,312 test takers, 29 first languages and L1
    English speakers, across all six CEFR levels; one holistic 1–6 rating (A1–C2) from three CEFR
    scales (overall phonological control, sound articulation, prosodic features), by trained expert
    raters; about 20% rated twice. Agreement: QWK .85, Spearman .84, ICC .85.
  - **Results:** against the expert ratings, five-fold cross-validation (Cai, Naismith, Kostromitina,
    Teng, Yancey and LaFlair, 2025, "Developing an Automatic Pronunciation Scorer: Aligning Speech
    Evaluation Models and Applied Linguistics Constructs", *Language Learning* 75(S1), 170–203,
    [doi:10.1111/lang.70000](https://doi.org/10.1111/lang.70000), Table 5):

    | Method | Spearman ρ | 95% CI | QWK | 95% CI |
    | --- | --- | --- | --- | --- |
    | Human against human | .86 | .84–.88 | .87 | .84–.88 |
    | Their scorer, trained on their ratings | .82 ± .02 | .81–.84 | .81 ± .01 | .80–.83 |
    | Microsoft's prosody score | .77 | .75–.78 | .71 | .69–.74 |
    | Microsoft's pronunciation score | .75 | .74–.77 | .70 | .68–.73 |
    | Whisper (medium) confidence | .72 | .71–.74 | .69 | .67–.72 |
    | Their scorer, trained on speechocean762 | .71 | .69–.73 | .65 | .63–.68 |
    | Averaged goodness of pronunciation | .66 | .64–.68 | .60 | .58–.65 |

    Each score is for a whole response of about 30 seconds, against one holistic 1–6 rating. The
    rated dataset isn't stated to be public.
  - **Bias:** little by gender; lower scores on Windows than Mac, which the authors trace to audio
    quality and the training data; some by language family, such as Indo-Aryan speakers.
- **A network on each sound's goodness of pronunciation:** each sound's GOP and posteriors go through
  a small transformer (24 dimensions, three layers) and pooling to classify the sentence's score;
  read speech only ([Wong and Chen](https://arxiv.org/pdf/2603.25150)).
- **Hierarchical scoring of unscripted speech:** HiPPO scores sounds, words and sentences from
  speech alone, tested only on speechocean762 ([arXiv 2512.04964](https://arxiv.org/pdf/2512.04964)).
- **Pronunciation among the features:** expert-designed features combined with learned acoustic
  ones, pronunciation a weaker predictor than some others
  ([Language Assessment Quarterly](https://www.tandfonline.com/doi/pdf/10.1080/15434303.2023.2292265)).
- **Not found:** a comparison of a network pronunciation scorer feeding a linear level model against
  one feeding a network level model, the roadmap's Path 1 and Path 2 mixes.

### Techniques compared

Results as each paper reports them. On speechocean762 the measure is Pearson correlation (PCC)
with the human scores on the test set; higher is better. A row taken from a later paper's
comparison table names that paper as its source.

**Trained on speechocean762's scores.** Columns: phone; word accuracy, stress, total; sentence
accuracy, completeness, fluency, prosody, total.

| Technique | Phone | W acc | W stress | W total | S acc | S comp | S flu | S pro | S total | Source |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Deep features transferred from a recognizer (Lin and Wang 2021) | | | | | | | | | .720 | MuFFIN Table III |
| Self-supervised model fine-tuned, BLSTM head (Kim et al. 2022) | | | | | | | .780 | .770 | | MuFFIN Table III |
| LSTM on Kaldi GOP features | .591 | .514 | .294 | .531 | .720 | .076 | .745 | .747 | .741 | MuFFIN Table III |
| GOPT, transformer on Kaldi GOP features | .612 | .533 | .291 | .549 | .714 | .155 | .753 | .760 | .742 | MuFFIN Table III |
| 3M: GOP plus self-supervised and prosody features | .656 | .598 | .289 | .617 | .760 | .325 | .828 | .827 | .796 | MuFFIN Table III |
| Gradformer | .646 | .598 | .334 | .614 | .732 | .318 | .769 | .767 | .756 | MuFFIN Table III |
| HierGAT, graph attention | .683 | .648 | .327 | .663 | .798 | .531 | .840 | .833 | .821 | MuFFIN Table III |
| 3MH, hierarchical context-aware | .693 | .682 | .361 | .694 | .782 | .374 | .843 | .836 | .811 | MuFFIN Table III |
| Joint scoring and error detection (Ryu, Kim and Chung 2023) | | | | | .719 | | .775 | .773 | .743 | MuFFIN Table III |
| JAM, joint scoring and error detection | .664 | .622 | .241 | .638 | .773 | .205 | .831 | .829 | .805 | MuFFIN Table III |
| MuFFIN, hierarchical with error detection | .742 | .705 | .315 | .714 | .807 | .768 | .841 | .832 | .830 | MuFFIN Table III |
| HierCB, hand-designed features with multi-task pretraining | .680 | .630 | .355 | .645 | .772 | .677 | .827 | .822 | .796 | Li et al. 2025 |
| HMamba, state-space model | .74 | .71 | .37 | .72 | .81 | .28 | .85 | .84 | .83 | Wang et al. 2025, Table 1 |
| JCAPT, bidirectional Mamba with sound attributes | .720 | .699 | .270 | .711 | .783 | .551 | .834 | .824 | .806 | JCAPT |
| Golden speech from zero-shot TTS, fused with 3M | .647 | .615 | | .628 | | | | | | Lo et al. 2024 |
| Azure Pronunciation Assessment (commercial) | | .623 | | | .700 | .258 | .715 | .842 | .782 | Wang et al. 2025a |
| Qwen2-Audio-7B fine-tuned | .38 | .51 | .11 | .52 | .69 | | .74 | .73 | .72 | Wang et al. 2025, Table 1 |
| Qwen2-Audio-7B fine-tuned with preference training (SimPO) | .38 | .52 | .08 | .53 | .68 | | .73 | .73 | .72 | Wang et al. 2025, Table 1 |
| Qwen2-Audio-7B fine-tuned, one level at a time, plus private data | | .63 | .15 | .64 | .76 | | .80 | .78 | .78 | Wang et al. 2025 |
| Qwen2-Audio, BDPO (S / M) | .40 / .42 | .57 / .52 | | | .62 / .66 | | .72 / .73 | .71 / .71 | | Parikh et al. 2026a, Table 3 |
| Qwen2-Audio, rubric-guided, several raters' scores (MRR.GC) | | | | | ≈ .81 averaged over accuracy, fluency and prosody | | | | | Parikh et al. 2026b |

- MuFFIN's rows are the mean of five runs. In Lo et al. 2024, 3M itself scores .636 / .598 / .614
  on the same three columns, and HiPAMA, hierarchical with attention over aspects, .616 / .575 / .591.
- JCAPT also reports error detection F1 51.05, against 41.40 for Ryu, Kim and Chung's joint model.
- The fine-tuned Qwen2-Audio scores about .9 PCC on Microsoft's private test set, but Spearman
  correlation there is about .6.

**Same features, different scoring model** (Kim et al. 2022): a fine-tuned HuBERT Large with three
heads. KESL is a holistic score on a Korean learners' English set.

| Head | KESL holistic | speechocean762 fluency | speechocean762 prosody |
| --- | --- | --- | --- |
| Linear regression | .78 | .72 | .72 |
| MLP | .80 | .73 | .74 |
| BLSTM | .82 | .78 | .77 |

**Not trained on speechocean762's scores.**

| Technique | Result | Source |
| --- | --- | --- |
| GPT-4o, all levels in one prompt | Phone .241; word .216; sentence accuracy .459, fluency .418, prosody .406, completeness .116, total .445; 41.5% of utterances left unscored | Wang et al. 2025a |
| GPT-4o, sentence only | Sentence total .502; 43.8% unscored | Wang et al. 2025a |
| Qwen2-Audio, zero-shot | Accuracy .206, fluency .053, prosody .140, completeness −.021 | Parikh et al. 2026c |
| Transcript and recognized IPA described to an LLM (TextPA) | Accuracy / fluency: gpt-4o-mini .507 / .466, Gemini 2.0 Flash .532 / .557; Gemini 2.0 Flash given the audio .562 / .556 | Chen, Ma and Hirschberg 2025 |
| Masked HuBERT tokens, no scores used | Sentence .60, against .57 for GOP without regression; with regression GOP .64, GOP with BLSTM and MLP .67, deep features .72, GOPT .74 | Liu, Shi and Wang 2023 |
| Token surprisal from native speech | Phone / word / sentence .597 / .694 / .688 from audio, .661 / .763 / .753 with the transcript | Token surprisal paper |

On MultiPA's open-response data, TextPA with gpt-4o-mini scored accuracy .728 and fluency .650; the
MultiPA model .618 / .683; the two combined .769 / .784 (Chen, Ma and Hirschberg 2025).

**Holistic level, unscripted speech.**

- **Speak & Improve 2025, assessment track** (from the NTNU paper's Table 2):

  | Entry | RMSE | PCC | Spearman |
  | --- | --- | --- | --- |
  | perezoso, 1st | .364 | .826 | .830 |
  | NTNU, 2nd: wav2vec 2.0 and Phi-4 | .375 | .820 | .827 |
  | nhanphan, 3rd | .384 | .801 | .815 |
  | Baseline: Whisper and BERT | .440 | .726 | .727 |

- **ICNALE, from audio against from text:** frozen wav2vec 2.0 reached 77.9% CEFR accuracy against
  53.5% for a BERT text baseline (Bañno and Matassoni 2022, as reported in arXiv 2608.26137).
- **Duolingo's holistic scorer:** see Cai et al. 2025 under "Models feeding models".

**Papers:** [MuFFIN](https://arxiv.org/pdf/2510.04956) (Yan, Tsai and Chen 2025);
[GOPT](https://arxiv.org/pdf/2205.03432); [3M](https://arxiv.org/pdf/2208.09110);
[3MH](https://arxiv.org/pdf/2305.18146); [HiPAMA](https://arxiv.org/pdf/2211.08102);
[HierCB](https://arxiv.org/pdf/2509.16876) (Li, Yan, Wang and Chen 2025);
[JCAPT](https://arxiv.org/pdf/2506.19315) (Yang, He and Chen 2025);
[golden speech](https://arxiv.org/pdf/2409.07151v2) (Lo, Tsai, Sung and Chen 2024);
[Wang et al. 2025](https://arxiv.org/pdf/2509.15701), fine-tuning Qwen2-Audio;
[Wang et al. 2025a](https://arxiv.org/pdf/2503.11229), GPT-4o;
[Parikh et al. 2026a](https://arxiv.org/pdf/2606.09470), BDPO;
[Parikh et al. 2026b](https://arxiv.org/pdf/2603.16889), rubric-guided;
[Parikh et al. 2026c](https://arxiv.org/pdf/2601.16230), zero-shot;
[TextPA](https://arxiv.org/html/2509.14187v1); [Liu, Shi and Wang 2023](https://arxiv.org/pdf/2305.19563);
[token surprisal](https://arxiv.org/pdf/2606.19910); [Kim et al. 2022](https://arxiv.org/pdf/2204.03863);
[NTNU at S&I 2025](https://arxiv.org/pdf/2506.05121); [Bañno and Matassoni 2022](https://arxiv.org/pdf/2210.13168).

### Expected pronunciations

- **espeak-ng:** GPLv3; Pedant uses its whole-phrase reading with liaisons (DECISIONS.md).
- **Wiktionary:** CC BY-SA 4.0; Pedant's dictionaries are built from English Wiktionary via kaikki.org (README.md, CREDITS.md); IPA coverage is poor (Quentin); dictionary expected sounds were tried and rejected (DECISIONS.md).
- **CharsiuG2P:** ByT5-tiny, 7.3M to 20.6M parameters, trained on WikiPron, ipa-dict and espeak output, word level only, PER 8.8% to 9.7% ([paper](https://www.arxiv.org/pdf/2204.03067), [model](https://huggingface.co/charsiu/g2p_multilingual_byT5_tiny_16_layers_100)). Licence not checked.
- **Epitran:** MIT; covers 22 of Pedant's 25 languages, missing da, el and sk, with Norwegian as Nynorsk only ([repo](https://github.com/dmort27/epitran)).

### Where the expected sounds come from

| Source | Built on Wiktionary? | Where its pronunciations come from |
| --- | --- | --- |
| Pedant's dictionaries | Yes | English Wiktionary via kaikki.org (README.md, CREDITS.md) |
| WikiPron | Yes | Scraped from Wiktionary ([MFA 2026 paper](https://arxiv.org/pdf/2606.18466)) |
| MFA dictionaries and MFA's G2P | Yes, for all of Pedant's languages it covers | WikiPron, plus a G2P model trained on it ([MFA 2026 paper](https://arxiv.org/pdf/2606.18466)) |
| CharsiuG2P | Mostly | WikiPron, ipa-dict and espeak-ng output ([paper](https://www.arxiv.org/pdf/2204.03067)) |
| ipa-dict | Depends on the language | German, Korean and Persian from Wiktionary; others from CMUdict, INT, Folkets lexikon and other named sources; French (France), Norwegian and Swahili give no source ([README](https://github.com/open-dict-data/ipa-dict)) |
| GLÀFF (French) | Yes | Built from French Wiktionary ([paper](https://core.ac.uk/download/50537754.pdf)) |
| ZIPA's training labels | Partly | Epitran and CharsiuG2P ([ZIPA paper](https://arxiv.org/html/2505.23170v1)) |
| espeak-ng | No link found | Spelling rules and exception lists written by contributors and improved from speakers' feedback; Wikipedia named as a phonetics reference; sources per language not documented ([add\_language.md](https://chromium.googlesource.com/chromiumos/third_party/espeak-ng/+/HEAD/docs/add_language.md)) |
| Piper; wav2vec2 espeak model | No link found | espeak-ng's phones (Phonemizer.kt; [model card](https://huggingface.co/facebook/wav2vec2-xlsr-53-espeak-cv-ft)) |
| Epitran | No | Hand-written maps, from "references like Wikipedia and Omniglot as well as published grammars" ([paper](https://preview.aclanthology.org/fix_video/L18-1429.pdf)) |
| XPF | No | Rules written by hand by students from each language's phonology documentation; CC BY-NC-SA 4.0 ([manual](https://cohenpr-xpf.github.io/XPF/manual/xpf_manual.pdf)) |
| VoxCommunis | No | Made with XPF and Epitran ([MFA 2026 paper](https://arxiv.org/pdf/2606.18466)) |

### Pronunciation sources not built on Wiktionary

espeak-ng covers all 25 languages. Beyond it, this is what I found for each language. Lexicons list words with transcriptions; rule systems convert spelling.

| Language | Best source not from Wiktionary, and how it was made | Notation | Stress | Size | Licence |
| --- | --- | --- | --- | --- | --- |
| cs | No lexicon found; XPF and Epitran rules | IPA | Not marked in the rules I read | None | XPF CC BY-NC-SA 4.0; Epitran MIT |
| da | NST Danish: "all transcriptions have been done manually" ([Språkbanken](https://www.nb.no/sprakbanken/wp-json/wp/v2/language-resource/30827)) | SAMPA | Not stated on the page | 237,873 | CC0 |
| de | MARY-TTS German dictionary, "manually created" ([paper](https://arxiv.org/pdf/1807.10311)); PHONOLEX is larger but paid ([BAS](https://www.bas.uni-muenchen.de/Bas/BasPHONOLEXeng.html)) | Not stated | Not stated | 26,231 in the paper; the repository's de.txt has 36,324 lines ([repo](https://github.com/marytts/marytts-lexicon-de/tree/master/modules/de/lexicon)) | MARY-TTS: the repository holding the dictionary is LGPL-3.0 ([LICENSE](https://github.com/marytts/marytts-lexicon-de/blob/master/LICENSE)); PHONOLEX paid, no redistribution |
| el | GreekLex 2: hand-written rules, 98% agreement with another lexicon on 24,627 words ([paper](https://pmc.ncbi.nlm.nih.gov/articles/PMC5322960)) | IPA-style symbols | Yes, stressed syllable for each word | About 35,300 | Database not stated; the article is CC BY 4.0 |
| en | CMUdict, made by CMU's Speech Group ([Wikipedia](https://en.wikipedia.org/wiki/CMU_Pronouncing_Dictionary)); an IPA copy is on [Zenodo](https://zenodo.org/records/7500805) | ARPAbet (IPA in the Zenodo copy) | Yes, 0, 1 or 2 on each vowel | 134,000+ | BSD-2-Clause; Zenodo copy MIT |
| es | Santiago Spanish Lexicon, made for speech recognition; how it was made isn't stated ([OpenSLR](https://openslr.org/34/)) | Not stated | Not stated | 556 KB compressed | Apache-2.0 |
| fi | prosodic1b, word list from the Institute for the Languages of Finland ([ipa-dict](https://github.com/open-dict-data/ipa-dict)) | IPA | Not checked | Not checked | GPL-2.0 |
| fr | Lexique 4.15 (3.83 before it); how its transcriptions were made isn't stated in what I read ([Lexique](https://www.lexique.org/), [dataset](https://huggingface.co/datasets/FrancophonIA/Lexique3/viewer/default/train), [pylexique](https://pylexique.readthedocs.io/en/stable/readme.html)) | Its own one-character code | None in the examples shown | About 190,000 word forms in 4.15; 143,000 rows in 3.83 | CC BY-SA 4.0: "Lexique est distribuée sous une licence CC BY-SA 4.0" ([Lexique](https://www.lexique.org/)) |
| hi | No lexicon found; a rule-based letter-to-sound tool whose schwa deletion was 99.20% right on 14,460 words ([paper](https://arxiv.org/pdf/1705.02452)) | IPA | Yes, with syllable weight | None | GNU, version not stated |
| hu | No lexicon found; XPF and Epitran rules | IPA | Not marked in the rules I read | None | XPF CC BY-NC-SA 4.0; Epitran MIT |
| id | No lexicon found; Epitran, XPF (flagged compromised) | IPA | Not marked in the rules I read | None | Epitran MIT; XPF CC BY-NC-SA 4.0 |
| it | PhonItalia: Festival output checked by hand, 98.35% agreement on a blind check ([paper](https://pearl.plymouth.ac.uk/bitstream/10026.1/9972/2/phonItalia.pdf)) | Its own code | Yes, with open and close mid vowels | 120,000 | "Non-commercial research use, under a creative commons license" ([LINGUIST List](https://linguistlist.org/issues/24/3960/)) |
| nl | CGN lexicon: built from CELEX and RBN, standard forms generated by CGN's G2P ([CGN](https://lands.cls.ru.nl/cgn/doc_English/topics/version_1.0/lexicon/README_cgnlex7.htm)); INT data in ipa-dict, converted automatically from several sources with no review ([issue](https://github.com/open-dict-data/ipa-dict/issues/30)) | CGN phone set; IPA in ipa-dict | CGN: main stress where CELEX has it | CGN 181,579 | CGN terms not stated; INT offered CC BY, not confirmed in the thread |
| no | NB Uttale: NST plus four more dialect areas from linguists' rules, 25,500 new words checked by linguists ([documentation](https://www.nb.no/sbfil/uttaleleksikon/NB_Uttale_v_1_0_documentation.pdf)) | NOFABET, X-SAMPA and IPA | Yes: stress, secondary stress and both tones | 785,000+ | CC0 on the catalogue page ([Språkbanken](https://nb.no/sprakbanken/en/resource-catalogue/oai-nb-no-sbr-79)); the documentation states none |
| pl | No lexicon found; CLARIN-PL G2P tool ([record](https://b2find.eudat.eu/dataset/58c3801a-ecfe-5cc5-ae1e-6e765338d0b5)), Epitran | Not stated | Not stated | None | BSD-2-Clause |
| pt (Brazil) | Aeiouadô, São Paulo: hand-written rules plus a classifier, F1 0.98; word list from Portuguese Wikipedia ([NILC](https://sites.google.com/view/nilc-usp/aeiouad%C3%B4)) | X-SAMPA and IPA | Yes, with syllables | Not stated | CC BY 4.0 |
| pt (Portugal) | pt-lex: about 1,000 entries checked by hand, the rest from a G2P with 53.8% word error rate; word list from Wikipedia ([repo](https://github.com/msamribeiro/pt-lex)) | Its own phone set | Not stated | Not stated | MIT, use unrestricted |
| ro | RoLEX: MaRePhoR and RoSyllabiDict plus predictions, "thoroughly manually validated" ([repo](https://github.com/adrianastan/rolex)); MaRePhoR from the Scrabble word list and SpeechDat ([site](https://speech.utcluj.ro/marephor/)) | SAMPA (MaRePhoR) | RoLEX yes | RoLEX 330,866; MaRePhoR 72,375 | RoLEX not stated; MaRePhoR CC BY-NC 3.0 |
| ru | RuLex: stress from Mueller's dictionary, grown by contributors ([repo](https://github.com/poretsky/rulex)); Koziev's stress list, CC0 ([repo](https://github.com/Koziev/NLP_Datasets)), built from Wiktionary and Wikipedia, with each lemma's stress carried to its forms ([README](https://github.com/Koziev/NLP_Datasets/tree/master/Stress)) | Spelling with stress | Yes | About 60,000 to start | RuLex GPL-2.0, LGPL-2.1; Koziev CC0 |
| sk | No lexicon found; XPF (flagged compromised) | IPA | Not marked in the rules I read | None | CC BY-NC-SA 4.0 |
| sl | OptiLEX, inflected forms of SSKJ2 headwords ([ZRC SAZU](https://omp.zrc-sazu.si/zalozba/catalog/book/2021)); Sloleks, with accents ([CJVT](https://www.cjvt.si/en/?p=2363)) | MRPA | OptiLEX not stated; Sloleks has accents | 698,357 | CC BY-SA 4.0 |
| sr | No lexicon found; srLex has no pronunciations ([record](https://b2find.eudat.eu/dataset/aea68ca3-269b-54b4-a0fb-f7589fa96b1b)); Epitran | IPA | Not marked in the rules I read | None | Epitran MIT |
| sv | NST Swedish: about a quarter by hand, the rest by an inflector ([Språkbanken](https://www.nb.no/sprakbanken/en/resource-catalogue/oai-nb-no-sbr-22)) | SAMPA | Not stated on the page | 927,167 | CC0 |
| sw | No lexicon found; Epitran, XPF (flagged compromised) | IPA | Not marked in the rules I read | None | Epitran MIT; XPF CC BY-NC-SA 4.0 |
| tr | No lexicon found; XPF and Epitran rules | IPA | Not marked in the rules I read | None | XPF CC BY-NC-SA 4.0; Epitran MIT |
| uk | lang-uk stress dictionary, from the Dictionaries of Ukraine of the Ukrainian Linguistic Information Fund ([repo](https://github.com/lang-uk/ukrainian-word-stress-dictionary)) | Spelling with an accent after the stressed vowel | Yes, stress only | 2,931,496 in the README; 2.7M in another list | Not stated |

Full lexicons not from Wiktionary turned up for 15 languages: da, de, el, en, es, fi, fr, it, nl, no, pt, ro, ru, sl and sv. Ukrainian has stress only. For cs, hi, hu, id, pl, sk, sr, sw and tr, only rule systems turned up. Aeiouadô and pt-lex take their word lists from Wikipedia, not Wiktionary, and neither takes pronunciations from either.

Checked against a list Quentin shared, which was found by web search alone:

- **Confirmed:** NST Swedish and Norwegian are CC0, CMUdict is BSD with 0, 1 or 2 stress on vowels, NB Uttale marks secondary stress, and Aeiouadô is CC BY 4.0.
- **Resolved:** NST Danish is CC0, and its transcriptions were all made by hand.
- **Still not stated:** GreekLex 2's database licence (only the article is CC BY 4.0) and the lang-uk dictionary's licence. The lang-uk data comes from the Ukrainian Linguistic Information Fund's dictionaries.
- **Differs:** PhonItalia's announcement limits it to non-commercial research. pt-lex is mostly G2P output, with about 1,000 entries checked by hand. Koziev's own accent model on Hugging Face is CC BY-NC-SA 4.0 ([model](https://huggingface.co/inkoziev/accentuator/tree/main)). The CC0 stress list is built from Wiktionary and Wikipedia ([README](https://github.com/Koziev/NLP_Datasets/tree/master/Stress)), so it isn't a source outside Wiktionary.
- **New:** MARY-TTS (de), GreekLex 2 rules (el), Santiago (es), the Hindi rule tool, CGN (nl), RoLEX (ro), OptiLEX (sl), RuLex (ru).
- **Not checked by me:** the list says stress is fixed by rule in fi, cs, sk, hu, pl and sw, and mostly so in tr and id.

### Made-up mispronunciations

- **TTS:** phone-to-phone, text-to-speech and speech-to-speech methods; detectors scored AUC 0.93 to 1.0 on synthetic errors but about 0.70 to 0.75 on real ones ([Korzekwa et al.](https://ar5iv.labs.arxiv.org/html/2207.00774)).
- **Azure:** pretrains on TTS-made data (section 1).

### Data with learner labels

| Dataset | Languages | Labels | Licence |
| --- | --- | --- | --- |
| speechocean762 | English, Mandarin speakers | Phone, word and sentence, including stress and prosody; 5,000 utterances | Apache-2.0 ([README](https://huggingface.co/datasets/mispeech/speechocean762/blob/main/README.md)) |
| L2-ARCTIC | English | Phone errors | CC BY-NC |
| Korean learners' corpus | en, fr, de, es, ru (also ja, zh); 1,200 hours | Sentence pronunciation and prosodic fluency 1–5; automatic phone tags; beginner to advanced | Not stated; held at AI-Hub ([LREC 2024](https://aclanthology.org/2024.lrec-main.334.pdf)) |
| OMPAL | Mandarin | Pronunciation | Not a Pedant language ([paper](https://www.isca-archive.org/interspeech_2025/hsieh25b_interspeech.pdf)) |

Apart from the Korean corpus, all the learner-labelled data found is English.

## 3. Fit with Pedant's pipeline

### Phone symbols

| Pair | Fit | Detail |
| --- | --- | --- |
| ZIPA and espeak-ng | Mostly fits | ZIPA splits its 15 most common diacritics into their own tokens; Pedant splits espeak's text the same way and treats stress, length, nasal, rhotic and tie marks as near misses (Matching.kt, Speech.kt). g and ɡ are made equal (DECISIONS.md). Phonemizer drops espeak's stress marks. |
| ZIPA and Wiktionary | Poor | Wiktionary mixes broad and narrow transcriptions; dictionary sounds were rejected (DECISIONS.md). |
| ZIPA and Piper | Fits | Piper is fed espeak's phones; ZIPA's hearing of Piper is the second reference. ZIPA misses sounds at the very start of a clip, so Pedant pads a quarter second (Speech.kt). |
| ZIPA and wav2vec2 espeak model | Fits | Same espeak symbol family; a second \~300M model. |
| ZIPA and MMS aligner | Doesn't fit | MMS uses romanised letters, not phones. |
| ZIPA and Omnilingual | Same kind of model, different symbols | Both are CTC models with 20 ms frames, so their frames line up one to one ([Omnilingual paper](https://arxiv.org/pdf/2511.09690), [model card](https://huggingface.co/bezzam/omniasr-ctc-300m-v2)). ZIPA's probabilities are over sounds; Omnilingual's are over 9,812 characters, so they say how well the audio fits a spelling. Whether GOP works on them is what Pedant's "GOP on Omnilingual" test is for (grading-tests.md). Both need ONNX Runtime directly for the full probabilities; sherpa-onnx returns Omnilingual's text, tokens and timestamps ([sherpa-onnx](https://k2-fsa.github.io/sherpa/onnx/omnilingual-asr/models.html)). |
| ZIPA and GOPT | Doesn't fit as released | GOPT was trained on Kaldi English phone features; it would need retraining on ZIPA's features and labelled data per language. |
| ZIPA and stress | Doesn't fit | ZIPA's 127 tokens include no stress or tone marks (the token list of zipa-large-crctc-ns-800k), so ZIPA's output never marks stress. Stress grading would need another measure, such as pitch, and Phonemizer to keep espeak's marks as the target. |
| ZIPA and lexicons not built on Wiktionary | Needs conversion | NST and PHONOLEX are in SAMPA, Lexique in its own one-character code, and Sloleks and slovene\_g2p offer IPA or SAMPA. Each needs a mapping to ZIPA's symbols before it can be compared. |

### Timing

- **Frames:** ZIPA 20 ms, its fbank input 10 ms, Omnilingual about 20 ms, SwiftF0 16 ms, Silero VAD 32 ms windows. All take 16 kHz audio, as Pedant records (Speech.kt). Joining them means matching by time, since 16 and 20 ms frames only line up every 80 ms.
- **GOP:** needs ZIPA's full probabilities; sherpa-onnx returns only the chosen symbols, so GOP needs ONNX Runtime directly, with 80 mel bins every 10 ms, no dither, audio in −1 to 1 (stt.md).

### Languages

- **Pedant's 25:** cs da de el en es fi fr hi hu id it nl no pl pt ro ru sk sl sr sv sw tr uk.
- **Phones and references:** ZIPA's supervised data covers 88 languages and pseudo-labels about 4,000; espeak-ng covers all 25 in Pedant today.
- **Narrower components:** Epitran 22 of 25; MFA dictionaries 13, all from WikiPron; full lexicons not built on Wiktionary 15, plus stress only for Ukrainian; the stress study 5 (de, en, hu, nl, pl); the Korean learners' corpus 5 (de, en, es, fr, ru); speechocean762 and L2-ARCTIC English only.
- **Products:** prosody grading in Azure and Speechace is English only.

### Licences

| Component | Licence | Bearing on Pedant (GPL-3.0-or-later, free) |
| --- | --- | --- |
| ZIPA | CC BY-NC-SA 4.0 | Downloaded on first use and used unchanged (CREDITS.md). A fine-tuned ZIPA, or a head trained on it, would carry NC and SA. NC rules out any commercial use. |
| espeak-ng | GPLv3 | Fits. |
| Omnilingual ASR | Apache-2.0 | Fits. A fine-tuned Omnilingual would stay Apache-2.0. |
| SwiftF0, Silero VAD, Epitran | MIT | Fit. |
| MFA dictionaries | CC BY 4.0 | Built mostly from Wiktionary, which is CC BY-SA 4.0; the sources I read don't say how the two licences fit. |
| Wiktionary | CC BY-SA 4.0 | Already a separate download. |
| NST lexicons (da, no, sv), NB Uttale; Koziev stress list | CC0 | Fit, with no conditions. Koziev's list is built from Wiktionary and Wikipedia. |
| CMUdict | BSD-2-Clause | Fits, with credit. |
| Aeiouadô | CC BY 4.0 | Fits, with credit. |
| pt-lex | MIT | Fits. |
| Santiago Spanish Lexicon | Apache-2.0 | Fits. |
| Sloleks, OptiLEX, Lexique | CC BY-SA 4.0 | Share-alike, like Wiktionary. |
| MARY-TTS German dictionary | LGPL-3.0 (its repository) | Fits GPL-3.0-or-later. |
| XPF | CC BY-NC-SA 4.0 | Non-commercial, like ZIPA. |
| MaRePhoR | CC BY-NC 3.0 | Non-commercial. |
| PhonItalia | Creative Commons, non-commercial research | Non-commercial, and limited to research. |
| RuLex | GPL-2.0, LGPL-2.1 | Needs checking against GPL-3.0-or-later. |
| PHONOLEX | Paid licence | No redistribution, so it can't ship with the app. |
| speechocean762 | Apache-2.0 | Training allowed. |
| L2-ARCTIC | CC BY-NC | Non-commercial. |
| GreekLex 2, lang-uk stress dictionary, RoLEX, CGN lexicon, POWSM, PhoneticXEUS, CharsiuG2P, MMS aligner, PESTO, Korean corpus, LUPo | Not checked or not stated | Needs checking before use. |

### Memory and speed

- **Budget:** the minimum is an 8 GB phone; the Omnilingual recognizer takes 358 MB, and Piper with ZIPA 453 MB; ZIPA is released while Gemma replies; memory pressure pushes Gemma out (DECISIONS.md, docs/plans/memory-and-speed.md).
- **Small heads:** GOPT (27K), SwiftF0 (under 100K) and PESTO (130K) add very little.
- **Second encoders:** wav2vec2 espeak and POWSM (about 300M) or PhoneticXEUS (580M) are each as large as ZIPA or larger.
- **GOP cost:** alignment-free GOP grows with frames × (phones + vocabulary), on ZIPA's existing output.
- **Omnilingual GOP:** uses the 300M model Pedant already loads, so it adds no model. It needs Omnilingual's per-frame output through ONNX Runtime, as ZIPA's GOP does. With 9,812 symbols, the alignment-free GOP cost per frame is larger than on ZIPA's output (my inference from the cost above). Meta's inference code takes up to 40 seconds of audio; Pedant already cuts long turns into pieces of up to 20 seconds (ROADMAP.md). The 1B model is 3.7 GiB in FP32 against 1.3 GiB for 300M.

### Where it touches docs/plans/grading-tests.md

- **GOP clean-up, GOP per sound, GOP and speed, GOP without short words:** alignment-free and substitution-aware GOP.
- **Mispronunciations from two transcripts:** the CTC faithfulness and phone-insertion findings.
- **Pitch tracking (SwiftF0), Intonation against the voice:** the pitch table and the TTS-template results.
- **Word stress:** the stress studies; stress marks are currently dropped.
- **Question and statement endings:** no source found.
- **Pause length, Sentence ends:** timing-feature results.
- **Band and level tests:** the level-scoring results and the lack of non-English learner data.
- **GOP on Omnilingual, Changed words, Omnilingual in place of ZIPA:** the letter-level evidence under GOP on letter probabilities, all from other models; none tests Omnilingual.

## Pronunciation in Free talk, with no target phrase

In Free talk the learner says what they like, so there is no phrase to compare against. Each approach below either builds its reference from what a recognizer heard, or does without one. Each is a candidate for Pedant's experiments, with its evidence and open questions. Unless a line says otherwise, the evidence is from English.

For context, DECISIONS.md lists under Free talk ("decided, not built") expected words from Gemma's transcript and dropping words that weren't said with alignment-free GOP. The sound-alike check, where Piper says what was heard and ZIPA compares, is another reference built from a transcript.

### 1. The recognizer's words as the reference, scored by a native model (SpeechRater)

- **How:** a recognizer tuned to learner speech writes the words; a second acoustic model, trained on native and high-scoring responses, force-aligns the audio to those words. Features are likelihoods per word, letter or second, and vowel durations against native norms ([Chen, Zechner and Xi 2009](https://aclanthology.org/N09-1050.pdf); [SpeechRater v5 report](https://files.eric.ed.gov/fulltext/EJ1202795.pdf)).
- **Needs:** a recognizer, an aligner with a native-trained model, a pronunciation lexicon, and native vowel duration norms (from 1,602 native responses in the 2009 paper).
- **Evidence:** on 1,257 TOEFL practice responses, with word accuracy of about 50–60%, the best likelihood feature correlated |r| 0.475 with human scores from recognizer words against 0.549 from human transcripts. Keeping only words with confidence 0.9 or more raised it from 0.444 to 0.477 on the full set ([2009](https://aclanthology.org/N09-1050.pdf)). In v5, word error rate is 28.5% to 38.5%, and the whole system (all features, not pronunciation alone) reaches r .557 against human–human .591 ([report](https://files.eric.ed.gov/fulltext/EJ1202795.pdf)).
- **Outside English:** none found.
- **Failure modes:** misheard words give wrong likelihoods; using recognizer words instead of transcripts cut correlations by about 6% to 21% ([2009](https://aclanthology.org/N09-1050.pdf)).
- **Open questions:** whether ZIPA or Omnilingual posteriors can stand in for the native acoustic model, and where native duration norms would come from in 25 languages.

### 2. The recognizer's words as the reference, with likely error pronunciations

- **How:** each recognized word gets its dictionary pronunciations plus candidates from accent rules (final deletion, cluster reduction, voicing and others) and from a G2P's other readings of the spelling. Forced alignment over all of them gives each word a probability of being mispronounced ([Kyriakopoulos, Knill and Gales 2020](https://www.isca-archive.org/interspeech_2020/kyriakopoulos20_interspeech.pdf)).
- **Needs:** a lexicon, a G2P trained on it, a list of accent rules, and an aligner.
- **Evidence:** on three corpora (BULATS spontaneous, SELL read, LeaP interviews), word-level detection worked on LeaP but not on BULATS or SELL; speaker-level error tendencies were diagnosed well on all three. Human transcripts in place of the recognizer's gave only minor gains. F1 is given only in figures.
- **Outside English:** none found.
- **Failure modes:** only recognized words are scored, so recognition errors carry through; annotators marked only a fraction of errors, which the authors give as the main cause of the weak word-level results.

### 3. Phone distances within one speaker

- **How:** the recognizer's words give a phone sequence; each speaker's 47 English phones are modelled from their own speech, and the 1,081 distances between pairs become the features, with no comparison to native models ([Kyriakopoulos, Knill and Gales 2017](https://www.isca-archive.org/slate_2017/kyriakopoulos17_slate.pdf)).
- **Needs:** a recognizer, enough speech per speaker for each phone (sparse phones are marked missing), and graded data to train the scorer.
- **Evidence:** on BULATS spontaneous answers, with 47.5% word error rate, the distances alone reached PCC 0.751 with expert grades, against 0.737 for the baseline features and 0.832 combined. They also predicted the speaker's first language far better than the baseline (69.0% against 53.1% on one set).
- **Outside English:** none found.
- **Failure modes:** accuracy falls as word error rate rises; short answers give too little speech per phone.

### 4. Audio alone, with no recognizer

- **How:** a self-supervised model's representation of the whole answer goes straight to a scorer, with no transcript.
- **Evidence:** on Italian children's spontaneous English (TLT-school), wav2vec 2.0 reached PCC 0.927 for the holistic score, against 0.749 for BERT on the recognizer's transcript; the largest gains included the pronunciation subscore, whose numbers are only in a figure ([Bannò and Matassoni 2022](https://arxiv.org/pdf/2210.13168)). On Linguaskill, audio alone reached PCC 0.908, against 0.932 for hand-made features and 0.943 for all three combined; it did worst on the read-aloud part and never predicted above B2 to C1 ([Bannò et al.](https://ar5iv.labs.arxiv.org/html/2211.08849)).
- **Outside English:** on spontaneous L2 Finnish and Finland Swedish, models trained on top of fine-tuned wav2vec2 recognizers reached κ 0.583 (Finnish) and 0.276 (Swedish) for the pronunciation rubric, against human–human κ 0.513 and 0.162; the paper notes machine scores are compared with averaged ratings and human agreement between two raters, so the two aren't like for like. It doesn't say whether the pronunciation head sees the transcript ([Kurimo et al. 2023](https://www.isca-archive.org/slate_2023/kurimo23_slate.pdf)).
- **Needs:** graded answers in each language to train on (about 300 to 3,900 answers in the 2022 study).
- **Failure modes:** one score per answer, with no word or sound to point to; the Linguaskill model couldn't reach the top levels alone.

### 5. Recognizer confidence

- **How:** how sure the recognizer is of each word stands in for how clear the pronunciation was.
- **Evidence:** on spontaneous monologues, Whisper's mean token confidence rose with level: 0.87 for intermediate French learners, 0.89 for advanced and 0.94 for native speakers, with about 70% level classification. Low-confidence tokens and misheard words pointed to segment and stress errors, such as "Herculean" heard as "her clean" ([Arnold 2024](https://taylorarnold.org/pdf/2024-whisperl2.pdf)). SpeechRater used confidence to choose which words to score (section 1). The CTC overconfidence findings are under GOP on letter probabilities.
- **Outside English:** none found.
- **Failure modes:** BPE splits long words into low-confidence pieces, so confidence can reflect the tokenizer rather than the speaker ([Arnold 2024](https://taylorarnold.org/pdf/2024-whisperl2.pdf)); max-probability confidence is overconfident on wrong words ([Laptev and Ginsburg](https://arxiv.org/pdf/2212.08703)).

### 6. Transcripts and phones described to an LLM

- **How:** a recognizer's transcript, a phone recognizer's IPA and an aligner's phones with pauses are given to a text LLM as text, which scores accuracy and fluency; the accuracy score is averaged with how closely the heard IPA matches the transcript's dictionary IPA ([TextPA](https://arxiv.org/html/2509.14187v1)). MultiPA instead uses a larger Whisper's transcript as a stand-in target and aligns phones to it ([MultiPA](https://arxiv.org/pdf/2308.12490)).
- **Evidence:** on 50 open-ended clips from Mandarin-speaking learners, TextPA reached PCC 0.728 for accuracy, GPT-4o-mini given the audio 0.674, MultiPA 0.618, and MultiPA with TextPA 0.769 ([TextPA](https://arxiv.org/html/2509.14187v1)). MultiPA's word-level score reached 0.39 ([MultiPA](https://arxiv.org/pdf/2308.12490)).
- **Needs:** a recognizer, a phone recognizer, an aligner and a dictionary (espeak-based in TextPA), and an LLM.
- **Outside English:** none found.
- **Failure modes:** the test set is 50 clips; the authors report run-to-run variation and invented reasoning; MultiPA's word scores attach to recognized words that may be wrong and vary between runs.

### 7. Distance to native recordings

- **How:** frame representations of each word are compared with native speakers saying the same word, by dynamic time warping ([Bartelds et al.](https://arxiv.org/pdf/2011.12649v2)).
- **Evidence:** on the Speech Accent Archive, distance correlated r −0.87 with native-likeness ratings, against −0.77 for distance between phonetic transcriptions.
- **Needs:** native recordings of the same words, so free speech needs a source for them. Using Piper's voice in that place is untested in what I read (my inference).
- **Outside English:** on Norwegian dialects the neural distance did worse than transcriptions (r 0.49 against 0.66).
- **Failure modes:** results depend on choosing the right layer; word-level correlations were lower than for whole paragraphs.

Letter-level CTC scoring, with no lexicon, is covered under GOP on letter probabilities; its Finland Swedish study used learners' free answers.

### Transcripts that hide errors

Every approach above except 4 and 7 takes its reference from a transcript, so an error the transcript corrects can't be scored.

- Whisper-Large kept 67.3% of the 20 most frequent learner errors and XLSR-1B 72.3%; a 300M CTC model fine-tuned on learner speech, decoded without a language model, kept 82.7%. The authors say a language model tends to smooth errors out ([error-preserving ASR](https://aclanthology.org/2024.acl-long.348.pdf)).
- Whisper drops fillers, repetitions and false starts; on Linguaskill it recovered 15.4% of such words, and fine-tuning or soft prompts raised recall to about 82–83% ([Ma et al. 2023](https://arxiv.org/pdf/2307.09378)).
- PRiSM's finding that encoder-CTC models are most faithful and audio LLMs normalise toward the expected form is under Phone recognition.

### Where these bear on docs/plans/grading-tests.md

| Test | Bears on |
| --- | --- |
| When Omnilingual hears nothing | 1, 5; 4 and 7 need no transcript |
| GOP's clean-up settings | 1 (confidence filter), 5, hidden errors |
| GOP on Omnilingual | 5; letter-level CTC |
| Changed words | 2 (lexical errors) |
| Omnilingual in place of ZIPA | 1, 4; letter-level CTC |
| Short words in a phrase | None found for free speech |
| Pass mark by band | 1, 3 |
| Omnilingual's word match by band | 5, hidden errors |
| Short-word allowance by band | None found for free speech |
| GOP per sound | 2, 6 |
| GOP and speaking speed | 1 (features normalised by speaking rate) |
| GOP without short words | None found |
| Mispronunciations from two transcripts | 2, 6, hidden errors |
| Sentence ends from Gemma's transcript | None in this section |
| Pause length | None in this section |
| Pitch tracking | None in this section |
| Word stress | 5 (stress heard through misrecognitions) |
| Intonation against the voice | 7 |
| Question and statement endings | None in this section |
| Band from Omnilingual's transcript | 1, 4, hidden errors |
| Side by side | 6, hidden errors |
| GOP clean-up before judging | 1, 5, hidden errors |
| Pass mark for level | 1, 3, 4 |
| Close sounds for level | 2, 3, 7 |
| Worst words | 1, 2, 5 |
| Intonation for level | None in this section |
| Tie-break near the line | 4 |
| Weight by task | 3, 4 (results differ by task part) |

## 4. Thin or conflicting evidence

- **SwiftF0 size:** the paper and PyPI give different parameter counts.
- **Phone recognizer ranking:** it changes between L2-ARCTIC, speechocean762 and EpaDB, so no single model leads on learner speech.
- **Azure's numbers:** the product is stated only as "PCC above 0.5"; 0.656 is from a blog.
- **ELSA:** its correlation is for the IELTS overall score, not pronunciation alone.
- **Synthetic errors:** results on made-up errors overstate results on real ones (0.93–1.0 vs 0.70–0.75 AUC). Pedant's FLEURS tests use native speech with made-up errors.
- **Intonation:** automatic scores agree with humans less than humans agree with each other.
- **Learner data:** non-English learner labels exist only in the Korean corpus, whose licence isn't stated.
- **Where pronunciations come from:** espeak-ng doesn't document a source for each language; Lexique's method wasn't stated in what I read; the Hindi lexicon's and LUPo's release couldn't be confirmed; MFA's CC BY 4.0 licence sits on CC BY-SA data without explanation.
- **Lexicon details:** PhonItalia's paper says Creative Commons while its announcement says non-commercial research only; lang-uk's size is 2,931,496 in its README and 2.7M elsewhere; the licences of GreekLex 2, lang-uk, RoLEX and the CGN lexicon couldn't be confirmed; MARY-TTS's German dictionary has 26,231 entries in its paper and 36,324 lines in its repository; the Santiago lexicon's notation and method aren't described on its page.
- **Unverified claims:** a "17 MB engine" claims phone PCC 0.580 and sentence 0.710 without naming its benchmark ([dev.to](https://dev.to/fabiosuizu/17mb-vs-12gb-how-a-tiny-model-beats-human-experts-at-pronunciation-scoring-3jhm)); offline SDKs weren't verified.
- **Not covered:** filled pauses and repetitions; a question versus statement classifier.
- **Omnilingual:** no learner-speech results for the CTC models; the accent findings are for the 7B and LLM 3B models; what changed from v1 to v2 isn't documented; a paper on syllable tokenization for atypical speech ([arXiv 2612.12935](https://arxiv.org/html/2612.12935)) couldn't be read because of a fetch limit.
- **Free talk pronunciation:** almost all the evidence is English; the only non-English free-speech results are Finnish and Finland Swedish. TextPA's free-speech set is 50 clips. Two sources couldn't be read: the Language Assessment Quarterly paper on spontaneous L2 Finnish and Swedish (the site refused the fetch) and a Radboud thesis on L2 intelligibility (the fetch failed).

## Views

These are my views, not findings.

- **Shape:** the documented products all split the work and draw the pronunciation signal from the recognizer's probabilities. That points to one CTC recognizer as the large model, with small parts on its output, rather than a second large model. Pedant already runs two CTC recognizers, ZIPA and Omnilingual, so which one carries GOP is what its tests decide.
- **First step:** most per-sound methods above need full CTC probabilities, so running ZIPA, and Omnilingual for its GOP test, through ONNX Runtime directly comes before them.
- **Omnilingual:** the letter-level results differ by spelling and none comes from Omnilingual, so splitting the "GOP on Omnilingual" results by language looks like the informative cut, with deep and shallow spellings apart.
- **Expected sounds:** MFA, WikiPron and CharsiuG2P add nothing that Pedant's Wiktionary data doesn't already hold. The lexicons for 15 languages in the table are the ones that could check espeak-ng from outside Wiktionary, for example by comparing each against espeak-ng on FLEURS words. The CC0 and CC BY ones (NST, NB Uttale, CMUdict, Aeiouadô) are the least restricted.
- **Data:** the Korean learners' corpus is the only learner data found for French, German, Spanish and Russian, and its access terms are worth asking about.
- **Intonation:** SwiftF0 compared against Piper's rendering is the cheapest route the sources support, but given the agreement figures, feedback only seems the right use.
- **Fluency and prosody across bands:** timing (speech rate, run length, pauses) separates the lower
  and intermediate bands better than intermediate from advanced. The higher bands are judged on
  content and on prosody used for meaning, which current measures handle worst (intonation against
  native recordings r .33–.41).
- **Licence:** anything trained on top of ZIPA stays non-commercial and share-alike; anything trained on Omnilingual stays Apache-2.0.

## Sources

- Azure: [transparency note](https://learn.microsoft.com/en-us/azure/foundry/responsible-ai/speech-service/pronunciation-assessment/transparency-note-pronunciation-assessment), [limitations](https://learn.microsoft.com/en-us/azure/foundry/responsible-ai/speech-service/pronunciation-assessment/characteristics-and-limitations-pronunciation-assessment), [how-to](https://learn.microsoft.com/en-ca/azure/ai-services/speech-service/how-to-pronunciation-assessment), [hierarchical transformer blog](https://techcommunity.microsoft.com:443/t5/azure-ai-services-blog/speech-service-update-hierarchical-transformer-for-pronunciation/ba-p/3740866)
- Speechace: [API docs](https://api-docs.speechace.com/llms-full.txt), [patent US11527174](https://patents.google.com/patent/US11527174)
- [ELSA, SLaTE 2023](https://www.isca-archive.org/slate_2023/anguera23_slate.pdf)
- Duolingo: [English Test technical manual](https://www.peb.ufrj.br/images/documentos/DET-technical_manual-V01.pdf), [blog](https://blog.duolingo.com/how-were-improving-learning-with-anonymized-speech-data)
- [Pearson Versant validation report](https://pearson.com/content/dam/one-dot-com/one-dot-com/pearson-languages/en-gb/pdfs/versant-resources/validation-report-versant-by-pearson-english-speaking-and-listening-test.pdf)
- ETS: [SpeechRater v5](https://www.ets.org/research/policy_research_reports/publications/report/2018/jyzm.html), [N09-1050](https://preview.aclanthology.org/fix_video/N09-1050.pdf)
- [Cambridge auto-marker, Interspeech 2023](https://www.isca-archive.org/interspeech_2023/nicholls23_interspeech.pdf)
- [Google Search pronunciation practice](https://blog.google/products/search/how-do-you-pronounce-quokka-practice-search/)
- [Flowchase](https://arxiv.org/pdf/2307.02051)
- Phone recognition: [ZIPA](https://arxiv.org/html/2505.23170v1), [PRiSM](https://arxiv.org/html/2601.14046), [POWSM](https://arxiv.org/html/2510.24992v2), [PhoneticXEUS](https://arxiv.org/html/2603.29042v1), [BranchShine](https://arxiv.org/pdf/2606.22824), [edge WavLM](https://arxiv.org/pdf/2608.10206), [wav2vec2 espeak model](https://huggingface.co/facebook/wav2vec2-xlsr-53-espeak-cv-ft), [IPA model bias](https://arxiv.org/pdf/2606.11639)
- Alignment: [MMS aligner tutorial](https://docs.pytorch.org/audio/stable/tutorials/forced_alignment_for_multilingual_data_tutorial.html), [MFA releases](https://github.com/MontrealCorpusTools/mfa-models/releases), [MFA docs](https://mfa-models.readthedocs.io/en/latest/dictionary/Urdu/index.html)
- GOP and detection: [GOP-SF](https://arxiv.org/html/2507.16838v3), [substitution-aware GOP](https://arxiv.org/pdf/2506.02080), [GOPT](https://arxiv.org/pdf/2205.03432), [token surprisal](https://arxiv.org/pdf/2606.19910), [HiPPO](https://arxiv.org/pdf/2512.04964), [MDD-LSSG](https://arxiv.org/pdf/2606.05569), [retrieval MDD](https://arxiv.org/html/2511.20107v1), [X-MDD](https://arxiv.org/html/2610.23079), [IqraEval 2026](https://arxiv.org/pdf/2603.29087), [Qwen2-Audio zero-shot](https://arxiv.org/pdf/2601.16230)
- Stress: [Korzekwa et al.](https://arxiv.org/pdf/2012.14788), [Bentum et al.](https://www.isca-archive.org/interspeech_2025/bentum25_interspeech.pdf)
- Pitch: [SwiftF0 paper](https://arxiv.org/html/2508.18440v1), [SwiftF0 PyPI](https://pypi.org/project/swift-f0/), [PESTO](https://arxiv.org/abs/2508.01488v1), [SWIPE kernels comparison](https://arxiv.org/pdf/2507.11233)
- Intonation and rhythm: [native templates](https://arxiv.org/pdf/2607.13721), [envelope rhythm](https://arxiv.org/pdf/2609.24818), [golden TTS](https://arxiv.org/pdf/2409.07151v2), [voice-cloned DTW](https://web3.arxiv.org/pdf/2507.10985)
- Synthetic errors: [Korzekwa et al.](https://ar5iv.labs.arxiv.org/html/2207.00774)
- Level scoring: [ICNALE timing](https://arxiv.org/pdf/2608.26137)
- Techniques compared: [MuFFIN](https://arxiv.org/pdf/2510.04956), [3M](https://arxiv.org/pdf/2208.09110), [3MH](https://arxiv.org/pdf/2305.18146), [HiPAMA](https://arxiv.org/pdf/2211.08102), [HierCB](https://arxiv.org/pdf/2509.16876), [JCAPT](https://arxiv.org/pdf/2506.19315), [Qwen2-Audio fine-tuning](https://arxiv.org/pdf/2509.15701), [GPT-4o](https://arxiv.org/pdf/2503.11229), [BDPO](https://arxiv.org/pdf/2606.09470), [rubric-guided](https://arxiv.org/pdf/2603.16889), [zero-shot HuBERT](https://arxiv.org/pdf/2305.19563), [Kim et al. 2022](https://arxiv.org/pdf/2204.03863), [NTNU at S&I 2025](https://arxiv.org/pdf/2506.05121)
- Stacking: [Bannò et al. 2022](https://arxiv.org/pdf/2211.08849), [SpeechRater v5.0](https://files.eric.ed.gov/fulltext/EJ1202795.pdf), [Papi et al. 2020](https://arxiv.org/pdf/2106.12475), [Cai 2025](https://onlinelibrary.wiley.com/doi/full/10.1111/lang.70000), [Wong and Chen](https://arxiv.org/pdf/2603.25150), [HiPPO](https://arxiv.org/pdf/2512.04964), [Language Assessment Quarterly](https://www.tandfonline.com/doi/pdf/10.1080/15434303.2023.2292265)
- Data: [speechocean762](https://huggingface.co/datasets/mispeech/speechocean762/blob/main/README.md), [Korean learners' corpus](https://aclanthology.org/2024.lrec-main.334.pdf), [OMPAL](https://www.isca-archive.org/interspeech_2025/hsieh25b_interspeech.pdf)
- Expected pronunciations: [CharsiuG2P paper](https://www.arxiv.org/pdf/2204.03067), [CharsiuG2P model](https://huggingface.co/charsiu/g2p_multilingual_byT5_tiny_16_layers_100), [Epitran](https://github.com/dmort27/epitran)
- Pedant repository: docs/research/stt.md, docs/research/bands.md, docs/plans/grading-tests.md, DECISIONS.md, CREDITS.md, app source (Speech.kt, Matching.kt, Phonemizer.kt)
- Where pronunciations come from: [MFA 2026 paper](https://arxiv.org/pdf/2606.18466), [MFA English dictionary write-up](https://mmcauliffe.medium.com/creating-english-ipa-dictionary-using-montreal-forced-aligner-2-0-242415dfee32), [ipa-dict](https://github.com/open-dict-data/ipa-dict), [GLÀFF](https://core.ac.uk/download/50537754.pdf), [Epitran paper](https://preview.aclanthology.org/fix_video/L18-1429.pdf), [XPF manual](https://cohenpr-xpf.github.io/XPF/manual/xpf_manual.pdf), [espeak-ng add\_language.md](https://chromium.googlesource.com/chromiumos/third_party/espeak-ng/+/HEAD/docs/add_language.md)
- Lexicons not built on Wiktionary: [NST Danish](https://www.nb.no/sprakbanken/wp-json/wp/v2/language-resource/30827), [NST Bokmål](https://www.nb.no/sprakbanken/wp-json/wp/v2/language-resource/30800), [NB Uttale](https://nb.no/sprakbanken/en/resource-catalogue/oai-nb-no-sbr-79), [NST Swedish](https://www.nb.no/sprakbanken/en/resource-catalogue/oai-nb-no-sbr-22), [PHONOLEX](https://www.bas.uni-muenchen.de/Bas/BasPHONOLEXeng.html), [Lexique dataset](https://huggingface.co/datasets/FrancophonIA/Lexique3/viewer/default/train), [pylexique](https://pylexique.readthedocs.io/en/stable/readme.html), [PhonItalia](https://pearl.plymouth.ac.uk/bitstream/10026.1/9972/2/phonItalia.pdf), [RuLex](https://github.com/poretsky/rulex), [Sloleks accentuation](https://www.cjvt.si/en/?p=2363), [slovene\_g2p](https://www.github.com/clarinsi/slovene_g2p), [CLARIN-PL G2P](https://b2find.eudat.eu/dataset/58c3801a-ecfe-5cc5-ae1e-6e765338d0b5), [LUPo](https://celga-iltec.uc.pt/lupo/), [Hindi schwa lexicon](https://arxiv.org/abs/2004.10353), [ukrainian-word-stress](https://pypi.org/project/ukrainian-word-stress)
- More lexicons: [NB Uttale documentation](https://www.nb.no/sbfil/uttaleleksikon/NB_Uttale_v_1_0_documentation.pdf), [CMUdict](https://en.wikipedia.org/wiki/CMU_Pronouncing_Dictionary), [CMUdict in IPA](https://zenodo.org/records/7500805), [PhonItalia announcement](https://linguistlist.org/issues/24/3960/), [Aeiouadô](https://sites.google.com/view/nilc-usp/aeiouad%C3%B4), [pt-lex](https://github.com/msamribeiro/pt-lex), [GreekLex 2](https://pmc.ncbi.nlm.nih.gov/articles/PMC5322960), [GreekLex site](https://psychology.nottingham.ac.uk/greeklex/), [Koziev plugin page](https://community.obsidian.md/plugins/russian-rhymes), [Koziev accentuator](https://huggingface.co/inkoziev/accentuator/tree/main), [lang-uk stress dictionary](https://github.com/lang-uk/ukrainian-word-stress-dictionary), [MaRePhoR](https://speech.utcluj.ro/marephor/), [RoLEX](https://github.com/adrianastan/rolex), [Santiago lexicon](https://openslr.org/34/), [CGN lexicon](https://lands.cls.ru.nl/cgn/doc_English/topics/version_1.0/lexicon/README_cgnlex7.htm), [INT data thread](https://github.com/open-dict-data/ipa-dict/issues/30), [MARY-TTS German dictionary](https://arxiv.org/pdf/1807.10311), [OptiLEX](https://omp.zrc-sazu.si/zalozba/catalog/book/2021), [srLex](https://b2find.eudat.eu/dataset/aea68ca3-269b-54b4-a0fb-f7589fa96b1b), [Hindi rule lexicon](https://arxiv.org/pdf/1705.02452)
- Omnilingual and letter-level GOP: [Omnilingual paper](https://arxiv.org/pdf/2511.09690), [Omnilingual repo](https://github.com/facebookresearch/omnilingual-asr), [sherpa-onnx Omnilingual models](https://k2-fsa.github.io/sherpa/onnx/omnilingual-asr/models.html), [v2 model card](https://huggingface.co/bezzam/omniasr-ctc-300m-v2), [Cis Labs aligner](https://huggingface.co/Cis-Labs/omniasr-ctc-300m-forced-aligner), [accent gaps study](https://arxiv.org/html/2610.17761), [GigaSpeechBench](https://arxiv.org/html/2606.28884v3), [Pashto benchmark](https://arxiv.org/pdf/2604.04598v1), [Richter et al. 2023](https://www.isca-archive.org/interspeech_2023/richter23b_interspeech.pdf), [Phan et al. 2025](https://arxiv.org/html/2506.01156v1), [segmentation-free GOP](https://arxiv.org/pdf/2507.16838), [Naowarat et al. 2023](https://www.isca-archive.org/interspeech_2023/naowarat23b_interspeech.pdf), [Laptev and Ginsburg](https://arxiv.org/pdf/2212.08703), [GOP without alignment](https://arxiv.org/pdf/2603.25150), [Marjou 2021](https://aclanthology.org/2021.sigtyp-1.1.pdf), [Orthographic depth](https://en.wikipedia.org/wiki/Orthographic_depth)
- Free talk pronunciation: [Chen, Zechner and Xi 2009](https://aclanthology.org/N09-1050.pdf), [SpeechRater v5 report](https://files.eric.ed.gov/fulltext/EJ1202795.pdf), [Kyriakopoulos et al. 2017](https://www.isca-archive.org/slate_2017/kyriakopoulos17_slate.pdf), [Kyriakopoulos et al. 2020](https://www.isca-archive.org/interspeech_2020/kyriakopoulos20_interspeech.pdf), [Bannò and Matassoni 2022](https://arxiv.org/pdf/2210.13168), [Bannò et al. Linguaskill](https://ar5iv.labs.arxiv.org/html/2211.08849), [Kurimo et al. 2023](https://www.isca-archive.org/slate_2023/kurimo23_slate.pdf), [Arnold 2024](https://taylorarnold.org/pdf/2024-whisperl2.pdf), [TextPA](https://arxiv.org/html/2509.14187v1), [MultiPA](https://arxiv.org/pdf/2308.12490), [Bartelds et al.](https://arxiv.org/pdf/2011.12649v2), [error-preserving ASR](https://aclanthology.org/2024.acl-long.348.pdf), [Ma et al. 2023](https://arxiv.org/pdf/2307.09378)
