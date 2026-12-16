# How the scorers' data was labelled

How each dataset named for the pronunciation scorer and the band scorer (ROADMAP.md, Grading) got
its labels: who labelled it, against what, and how well the labellers agreed. The sections up to
"Gaps" report only what the sources say, each with a link; my views are kept apart, in the last
section. Looked up 2026-12-16.

## Pronunciation: scored or marked by people

| Dataset | Language | Who labelled it, and how | Agreement reported |
| --- | --- | --- | --- |
| speechocean762 | English, by 250 Mandarin speakers (half children) | Five experts each scored every utterance on their own: each sound 0–2 (2 correct, 1 heavy accent, 0 wrong or missing; a sound left unmarked counts 2), each word's accuracy and stress, and each sentence's accuracy, completeness, fluency and prosody. The experts first agreed the expected sounds by vote, and wrote the scoring rules together. The release keeps each expert's scores and their average or median. ([paper](https://www.arxiv.org/pdf/2104.01378), [card](https://huggingface.co/datasets/mispeech/speechocean762/blob/main/README.md)) | Not reported in the paper. Microsoft's blog gives human agreement on each sound as 0.679 ([blog](https://techcommunity.microsoft.com:443/t5/azure-ai-services-blog/speech-service-update-hierarchical-transformer-for-pronunciation/ba-p/3740866)). |
| L2-ARCTIC | English, 24 speakers of six first languages | About 150 recordings per speaker (100 shared, 50 chosen for sounds hard for that speaker's first language) were marked by hand for substitutions, deletions and additions; 3,599 in all ([paper](https://www.isca-archive.org/interspeech_2018/zhao18b_interspeech.pdf), [docs](https://psi.engr.tamu.edu/l2-arctic-corpus-docs), [CTC-ATT paper](https://arxiv.org/pdf/2201.10198)) | Not found. |
| Korean learners' corpus | French, German, Spanish, Russian (also English, Japanese, Chinese), by Korean speakers | Experts scored each sentence's pronunciation accuracy and prosodic fluency; sounds are tagged automatically. The paper proposes a check and a reliability threshold for its scores ([LREC 2024](https://aclanthology.org/2024.lrec-main.334.pdf)) | The threshold's value wasn't read. |
| L2SLRD | Spanish, by 42 US learners | Native Spanish listeners rated comprehensibility and accentedness of short utterances, and some also wrote down what they heard (intelligibility): 80 listeners from five countries, then 60 and 49 more without transcribing ([dataset paper](https://www.cambridge.org/core/product/F531610392BD47B62F83BF41F572F85C/core-reader), [follow-up](https://www.cambridge.org/core/journals/studies-in-second-language-acquisition/article/revisiting-the-moderating-effect-of-speaker-proficiency-on-the-relationships-among-intelligibility-comprehensibility-and-accentedness-in-l2-spanish/B73669B41697C4D7450DF3B7D51D67B2)) | Not read. The counts found add to 189, not the 201 on its OSF page. |
| TeflonNorL2 | Norwegian, children aged 4–12, native and not | Each single word was rated 1–5 by at least one assessor, from "not identifiable as the target word" to "prototypical, adult-like" ([LREC-COLING 2024](https://aclanthology.org/2024.lrec-main.313.pdf), [data.norge.no](https://data.norge.no/en/datasets/35f8420f-6c20-360a-a368-e64c38a98467/teflonnorl2-nocasa-challenge-dataset)) | Not found. With one assessor for some words, agreement can't be measured on those. |
| IFCASL | French and German, about 100 speakers | Sounds and words were aligned automatically, and more than half corrected by hand ([LREC 2016](https://aclanthology.org/L16-1212/)) | A study of its French part had seven annotators against an expert on 18 sentences: boundaries 7.6 ms apart on average, 93% within 20 ms, with weaker agreement on devoicing. It was found only on a [mirror](https://lawinsider.com/contracts/similar/6mWbFokBmz7). |
| Dutch-CAPT **(no release found)** | Dutch | Not a released corpus as far as found: Dutch-CAPT is a training system whose 11 target sounds were chosen from three databases of 116 learners' speech ([Strik et al. 2007](https://www.isca-archive.org/interspeech_2007/strik07_interspeech.pdf)) | Not found. |
| EURONOUNCE **(no release found)** | Polish, by German speakers | 721 read sentences by 18 speakers, collected for a pronunciation tutor ([SLaTE 2009](https://www.isca-archive.org/slate_2009/cylwik09_slate.html)); its site no longer answers, and no download or catalogue entry was found | How it was marked wasn't found. |
| LeaP | German and English learners | Hand-made in Praat: sounds, syllables, words, phrases, and intonation in a modified ToBI ([Gut](https://benjamins.com/catalog/hsm.14.03gut), [review](https://www.iastatedigitalpress.com/psllt/article/id/15328/)) | Not found. No proficiency labels were found. |

## Bands: speech with levels

| Dataset | Language | Where the level comes from | Agreement reported |
| --- | --- | --- | --- |
| ICNALE Spoken Monologues | English, Asian learners | From each learner's test scores (TOEFL, TOEIC, IELTS) or a vocabulary size test converted to TOEIC, mapped to CEFR-linked bands by the test makers' 2010 guidelines. The band is the learner's, not a rating of the recording ([IAFOR paper](https://papers.iafor.org/wp-content/uploads/papers/iicehawaii2019/IICEHawaii2019_44886.pdf), [wav2vec paper](https://arxiv.org/pdf/2210.13168)) | Not applicable. |
| ICNALE Global Rating Archive | English | 140 role-plays from the Spoken Dialogues, each rated by about 80 trained raters on 10 analytic criteria, 0–10 ([timing paper](https://arxiv.org/pdf/2608.26137)) | For fluency, a single rater agrees with the others' mean at ρ 0.62 (mean over raters) to 0.73 (median). |
| Speak & Improve 2025 | English | Cambridge's annotators gave each test part a holistic 1–6 score, 2 (A1) to 5.5 (C1+); the overall score averages four parts ([corpus](https://arxiv.org/pdf/2412.11986), [challenge](https://arxiv.org/pdf/2412.11985)) | Not given in either paper; it points to a further reference. |
| NICT JLE | English, Japanese learners | Interview tests (ACTFL-ALC SST), levels 1–9 by two raters, a third when they disagree. Error tags (grammar and words only) on 167 files ([NICT](https://alaginrc.nict.go.jp/nict_jle/index_E.html), [I05-6009](https://preview.aclanthology.org/fix_video/I05-6009.pdf)) | Not found. |
| SLABank: SPLLOC | Spanish, English learners | By group: 20 learners each at school Year 9, A-level and fourth-year university ([SLABank](https://slabank.talkbank.org/access/Spanish/SPLLOC1.html)) | Not applicable. |
| SLABank: LANGSNAP | French and Spanish, British students | By time: six recordings over 21 months, before, during and after a year abroad ([SLABank](https://slabank.talkbank.org/access/French/LANGSNAP.html)) | Not applicable. |
| GLCII | Greek | 318 spoken interviews and 1,101 texts by adult learners, A1–C2 ([UD paper](https://universaldependencies.org/udw26/papers/14_Paper.pdf), [gateway](https://glc.lit.auth.gr/?lang=en)) | How levels were set wasn't found. |

## Bands: learners' texts with levels

| Dataset | Language | Where the level comes from | Agreement reported |
| --- | --- | --- | --- |
| MERLIN | Czech, German, Italian | Exam texts re-rated by trained raters with a grid linked to the CEFR ([MERLIN](https://gitlab.inf.unibz.it/commul/merlin-platform/www/-/blob/d0daf54f4dfcec1f17059bc108df5dfca821d2fb/en/mcorpus.php), [Wisniewski 2013](https://conference.pixel-online.net/conferences/ICT4LL2013/common/download/Paper_pdf/322-CEF03-FP-Wisniewski-ICT2013.pdf)) | Checked by Rasch analysis, said to be highly reliable ([Abel 2013](https://lcr2013.w.uib.no/files/2013/10/Abel_MERLIN_LCR_2013_final.pdf)); the figures are in project documentation not read ([arXiv 2102.12971](https://arxiv.org/pdf/2102.12971)). |
| KOST | Slovenian | The level of the course or programme the text was written in, mostly Leto plus; each text also has its grade and whether it was an exam or homework ([CJVT](https://www.cjvt.si/korpus-kost/en), [eLex 2025](https://www.lexicalcomputing.com/wp-content/uploads/eLex2025-23-Stritar_Kucuk.pdf)) | Not applicable; how course levels map to the CEFR wasn't found. |
| CzeSL-SGT | Czech | Texts carry CEFR levels A1–C1; how they were set wasn't found. Its error tags are automatic ([Rosen 2016](https://jakobson.korpus.cz/~rosen/public/2016_SGT_lodz.pdf), [JAZCAS 2023](https://reference-global.com/download/article/10.2478/jazcas-2023-0037.pdf)) | For CzeSL's hand-made error tags (not SGT's): kappa 0.54 for agreement errors and 0.37 for word-choice errors ([slides](https://ufal.mff.cuni.cz/~hana/bib/stidlova-etal-2011-czesl-palc-slides.pdf)). |
| PoLKo | Polish | Texts at A1–C1; how they were set wasn't found ([PoLKo](https://jakobson.korpus.cz/teitok/polko)) | Not found. |
| COWS-L2H | Spanish | The university course the student was in (SPA 1–24 learners, 31–33 heritage speakers); corrections by graduate Spanish instructors, some by two ([repository](https://github.com/ucdaviscl/cowsl2h), [LREC 2020](https://aclanthology.org/2020.lrec-1.894)) | Not found. |
| ICLE500 | English, learners of many first languages | Comparative judgement: 28 judges compared pairs of essays, and the pairs were turned into a scale and then CEFR levels ([UniversalCEFR](https://arxiv.org/html/2506.01419v2), [Thwaites et al.](https://research.dial.uclouvain.be/entities/publication/72a6c693-dd27-4021-8225-1882c07bdca6)) | UniversalCEFR's table gives "Rasch κ = −0.02", which reads as an error. Crowdsourced judges matched linguists' reliability; a later study found little evidence that such scales measure what they should ([Thwaites et al.](https://research.dial.uclouvain.be/bitstreams/cda01762-1ca0-4ad4-b42a-65e23af6a7a5/download)). |
| CEFR-ASAG | English, French speakers | 299 short answers graded by three raters against the CEFR ([UniversalCEFR](https://arxiv.org/html/2506.01419v2)) | Krippendorff's α 0.81. |
| CAES | Spanish | 30,935 texts, levels A1–C1, labelled "computer-assisted" by several annotators; each text has its writer's level ([UniversalCEFR](https://arxiv.org/html/2506.01419v2), [card](https://huggingface.co/datasets/lmvasque/caes)) | Not reported. How the writer's level was set wasn't found. |
| COPLE2 | Portuguese | 942 texts at five levels matching A1–C1 ([LREC 2016](https://aclanthology.org/L16-1511/)) | Not reported; who set the level wasn't confirmed. |
| PEAPL2 | Portuguese | 481 texts, A1–C2, by the CEFR-aligned course the writer attended ([UniversalCEFR](https://arxiv.org/html/2506.01419v2), [Multilingual probes](https://arxiv.org/pdf/2604.07095)) | Not applicable. |

## Texts rated for difficulty, not written by learners

| Dataset | Language | How it was rated | Agreement reported |
| --- | --- | --- | --- |
| Ace-CEFR | English | 890 short passages, each rated by at least two raters by the level at which a learner could produce it; ratings averaged, and gaps over one level settled by the raters as a group (about 5%) ([paper](https://arxiv.org/pdf/2506.14046)) | Quadratic weighted kappa 0.89 between the two main raters; 8% of ratings more than one level apart. |
| CEFR-SP | English | 17,000 sentences, each rated by two English teachers chosen from eight in a trial, by the level that can readily understand it ([paper](https://arxiv.org/pdf/2210.11766)) | Each chosen rater against an expert: r 0.75 and 0.73. |
| ReadMe++ | English, French, Hindi, Russian, Arabic | 9,757 sentences, rated A1–C2 by two annotators, "computer-assisted" ([UniversalCEFR](https://arxiv.org/html/2506.01419v2)) | Krippendorff's α 0.67 and 0.78. |
| CEFRLex | German, English, Spanish, French, Dutch, Swedish | Not rated: how often each word appears in textbooks and simplified readers written for each level, tagged automatically ([FLELex, LREC 2014](https://aclanthology.org/L14-1083/), [CEFRLex](https://cental.uclouvain.be/cefrlex)) | Not applicable. |

## Gaps

- Agreement wasn't found for speechocean762's own paper, L2-ARCTIC, the Korean corpus, L2SLRD,
  TeflonNorL2, Speak & Improve, NICT JLE, MERLIN's figures, and the learner text sets other than
  CEFR-ASAG.
- How levels were set wasn't found for GLCII, CzeSL-SGT, PoLKo, CAES and COPLE2.
- **No release found:** Dutch-CAPT and EURONOUNCE may not exist as datasets anyone can get.
- The ICLE500 figure in UniversalCEFR looks wrong, and wasn't checked against the source.

## Views

These are my views, not findings.

- **Four kinds of label.** People rating the speech itself (speechocean762, the Korean corpus,
  L2SLRD, TeflonNorL2, Speak & Improve, ICNALE's rating archive, MERLIN, CEFR-ASAG); a level that
  belongs to the learner, from a test, course or time (ICNALE's monologues, KOST, COWS-L2H, PEAPL2,
  SPLLOC, LANGSNAP); errors marked by hand (L2-ARCTIC, IFCASL); and how hard a text is (Ace-CEFR,
  CEFR-SP, ReadMe++, CEFRLex). Only the first kind says how good a particular recording or text is.
- **ICNALE's monologues as the band scorer's main training set** teach it to predict a learner's
  test score from one minute of speech. The ICNALE Global Rating Archive and Speak & Improve rate
  the recording itself, so they test the band scorer against the right thing.
- **Course levels** (KOST, COWS-L2H, PEAPL2) are wide: a class holds learners of different levels.
  They suit checking that scores rise with level better than training an exact band.
- **speechocean762's single first language** means its errors are Mandarin speakers' errors. The
  bar set on it says little about a French speaker learning German.
