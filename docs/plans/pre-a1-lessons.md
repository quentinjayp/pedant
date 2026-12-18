# Plan: Pre-A1 lessons

The plan for ROADMAP.md's "Investigate LLM and/or non-LLM backed guided lessons for pre-A1", broken
into tasks. Built, but for task 4 (see Tasks). It follows the decisions in DECISIONS.md, "Pre-A1
lessons", whose "As built" lists the judgement calls made in building it, and the research in
docs/research/bands.md, "Pre-A1".

## Context

Pre-A1 is "a 'milestone' halfway towards Level A1", where the learner "relies upon a repertoire of
words and formulaic expressions" (CEFR Companion Volume, page 243). Courses start there with a "unit 0"
of greetings, names, numbers and days, then go on to everyday tasks. The lessons teach those phrases
directly: the learner hears a phrase and says it back, rather than saying it in their own language
first, and then recalls it in a quiz.

## Where lessons live

**Beside conversations, not inside them.** Lessons are a sibling of conversations, with their own
entries on the home page, which then has, in order: Continue conversation, New conversation,
Continue lesson, Lessons (and Settings). Continue lesson goes back to the lesson last left unfinished. The
Lessons page has the language first, then the topics and their lessons. Conversations and their
levels (Basic, Independent) are unchanged.

## How a lesson runs

A lesson teaches a few phrases, one after another, then has a few exercises, then ends with its quiz.

For each phrase:
1. **What it means:** the phrase, and the same phrase in the learner's own language ("Bonsoir: Good
   evening"), with a short label where it applies:
   - **Formal or informal:** only for a language with a formal "you" (languages.json's formal).
   - **Gendered:** in a gendered language (languages.json's gendered), a phrase with a form for each
     gender shows both ("Enchanté / Enchantée"), with "Say either".
2. **Listen:** Piper says it. A gendered phrase is said in both forms.
3. **Word by word:** as in Repeat word, each word said and tried. For a gendered phrase, the word that
   differs shows both forms, and either counts.
4. **The whole phrase:** said and graded, as in Repeat word. Either gendered form counts.

**Exercises,** after the phrases: shaped like the exercises courses use, made from the lesson's own
phrases (the shapes are teaching methods, borrowed; the content is Pedant's):
- **Listen and choose the meaning:** hear a phrase, pick its meaning in the learner's own language
  (courses match recordings to pictures).
- **Match questions with answers:** "How are you?" with "I'm fine, thank you" (a phrase's replies).
- **Complete the exchange:** the tutor says a line, and the learner says a reply (a phrase's replies).
- **Put the words in order,** as the quiz's question that drags words already does.
- **Hear and pick:** a number, a letter, a day or a month heard, then picked.
- **Formal or informal:** which would you say to a friend, and which to someone you don't know; only
  for a language with a formal "you".

**Personal phrases** (your name, age, where you're from) start differently: the lesson
asks the learner to say it about themselves in their own language, on its own "Make it yours" card
that shows the question ("Which country are you from?") without the model phrase, Gemma translates it, as Repeat word does, and steps 2 to 4 follow with their own phrase.

**The quiz** at the end asks for each of the lesson's tasks from memory, with nothing shown: "Give me
a greeting", "Ask how much something costs". The answer is graded on pronunciation:
- **An answer among the phrases taught** (recognised from what the speech recognizer heard) is graded
  against that phrase's sounds, as now.
- **Any other answer:** Gemma judges whether it does the task (any greeting counts, however rare or
  casual), and its pronunciation is graded against what was heard.
- **Not answered right:** the phrases that would have done it are shown and played, and the question
  is asked again later in the quiz.

**Done:** a lesson is done once each of its phrases has been said right and its quiz answered. Done
lessons are marked; there's no review schedule. (Proposal.)

## The topics and lessons

The fifteen topics, in the order courses teach them: unit 0's first (greetings, polite words, names,
how are you, numbers, days), then everyday tasks, then what courses add towards A1. The phrases below
are the English source each language's phrases are written from; each language says them its own way.

Markers: **(formal)** only for a language with a formal "you"; **(gendered)** both forms shown in a
gendered language; **(personal)** Gemma translates the learner's own version.

### 1. Greeting and taking leave
1. **Hello.** Hello; Good morning / Good day; Good evening. *Quiz:* Give me a greeting. Greet
   someone in the evening.
2. **Goodbye.** Goodbye; See you later; See you tomorrow. *Quiz:* Say goodbye.
3. **Formal and informal (formal).** The informal hello and goodbye (French "Salut") against the
   formal. *Quiz:* Greet a friend. Greet someone you don't know.

### 2. Polite words
1. **Please and thank you.** Please; Thank you; Thank you very much; You're welcome. *Quiz:* Thank
   someone. Answer someone who thanks you.
2. **Sorry and excuse me.** Sorry; Excuse me (to get attention). *Quiz:* Get someone's attention.
   Apologise.
3. **Yes and no.** Yes; No; Yes, please; No, thank you. *Quiz:* Accept something politely. Turn
   something down politely.

### 3. Introducing yourself
1. **Your name (personal).** My name is …; What's your name? (formal: both forms). *Quiz:* Say your
   name. Ask someone's name.
2. **Pleased to meet you (gendered).** Pleased to meet you. *Quiz:* Say you're pleased to meet
   someone.
3. **Where you're from (personal).** I'm from …; I live in …; Where are you from? *Quiz:* Say where
   you're from. Ask where someone is from.
4. **Spelling your name.** The alphabet, said as letters; Can you spell it?. *Quiz:* Spell your name.
5. **Your age (personal).** I'm … years old; How old are you? *Quiz:* Say how old you are.

### 4. How are you
1. **Asking.** How are you? (formal: both forms). *Quiz:* Ask how someone is.
2. **Answering.** I'm fine, thanks; Not bad; And you? *Quiz:* Say how you are. Ask back.

### 5. Numbers
1. **Zero to ten.** *Quiz:* Count to five. Say a number between one and ten.
2. **Eleven to a hundred.** The tens, and how the language builds the rest. *Quiz:* Say a number the
   app shows.
3. **Phone numbers.** My number is …; said in the language's usual groups. *Quiz:* Say a phone number
   the app shows.
4. **Prices.** … euros (the language's own currency); prices with cents. *Quiz:* Say a price the app
   shows.

### 6. Days and time
1. **Days.** The days of the week; Today; Tomorrow; What day is it today? *Quiz:* Say what day it is.
   Ask what day it is.
2. **The time.** What time is it?; It's … o'clock; half past. *Quiz:* Ask the time. Say a time the
   app shows.
3. **The date.** The months; Today is the …; My birthday is … (personal). *Quiz:* Say today's date.

### 7. Buying and asking for things
1. **I'd like.** I'd like …, please; Do you have …? *Quiz:* Ask for something politely.
2. **How much.** How much is it?; How much are they? *Quiz:* Ask the price.
3. **Ordering food and drink.** A coffee, please; The bill, please; A table for two. *Quiz:* Order a
   drink. Ask for the bill.
4. **Clothes, sizes and colours.** Colours; Do you have it in …?; a bigger / smaller size. *Quiz:* Ask
   for something in another colour.

### 8. When you don't understand
1. **I don't understand.** I don't understand; Sorry? *Quiz:* Say you don't understand.
2. **Again, slowly.** Can you repeat that?; More slowly, please. *Quiz:* Ask someone to say it again.
   Ask someone to speak more slowly.
3. **How do you say…** How do you say … in (the language)?; What does … mean? *Quiz:* Ask how to say
   something.
4. **Help.** Can you help me?; Do you speak English? (the learner's own language) *Quiz:* Ask for help.

### 9. What is it?
1. **What is this?** What is this?; What's that called?; It's a … *Quiz:* Ask what something is.

### 10. How you feel
1. **Tired, happy (gendered).** I'm tired; I'm happy. *Quiz:* Say you're tired.
2. **Cold, hungry.** I'm cold; I'm hungry; I'm thirsty (the way the language says them: French "J'ai
   froid"). *Quiz:* Say you're hungry.
3. **Sick (gendered where the language has it).** I'm sick; I don't feel well. *Quiz:* Say you don't
   feel well.

### 11. Finding your way
1. **Where is…?** Where is the station?; Where are the toilets?; Is it far? *Quiz:* Ask where
   something is.
2. **Directions.** Left; Right; Straight on; Here; There. *Quiz:* Say "turn left".

### 12. Accepting and refusing
1. **Yes please, no thank you.** OK; Of course; No, thank you; I can't. *Quiz:* Agree to something.
   Refuse politely.
2. **Simple instructions.** Wait; Stop; Come; Look. *Quiz:* Tell someone to wait.

### 13. Likes and free time
1. **I like.** I like …; I don't like …; I love … *Quiz:* Say something you like.
2. **And you?** What do you like?; Do you like …? *Quiz:* Ask someone what they like.

### 14. Family
1. **My family (personal).** This is my …; I have a brother / sister; I have … children. *Quiz:* Say
   who's in your family.
2. **Asking.** Do you have children?; Do you have brothers and sisters? *Quiz:* Ask about someone's
   family.

### 15. Health and the body
1. **The body.** Head; Arm; Leg; Stomach; Back; Hand. *Quiz:* Name a part of the body.
2. **It hurts.** My … hurts; It hurts here. *Quiz:* Say your head hurts.
3. **A doctor.** I need a doctor; Where is the pharmacy? *Quiz:* Ask for a doctor.

That's 43 lessons, with 169 phrases.

## The data

`assets/lessons.json`, written ahead like scenarios.json and openings.json:
- **Topics,** each with its lessons, in order.
- **Each lesson's phrases:** the English source, and each language's phrase. A gendered phrase has both
  forms; a formal-or-informal phrase has its label; a personal phrase has the instruction for what to
  say about yourself.
- **Each lesson's quiz:** its prompts, and which phrases answer each.
- **Each phrase's replies,** where it has any: the phrases that answer it, for the exchange and matching
  exercises.

The meaning shown with a phrase is the same phrase in the learner's own language, from the same table,
so a phrase is written once for each language and serves both as something to say and as a meaning.
Prompts and labels are in English, as the rest of the app is.

Progress: the lessons done, per language, and the place to continue, in the app's preferences ("lessons").

## Tasks

### A. Content

1. **The lesson list.** This plan's topics and lessons, reviewed and changed as wanted.
2. **The English source.** **Done.** Every phrase, label, personal instruction, reply and quiz prompt,
   in `app/src/main/assets/lessons.json`: 15 topics, 43 lessons, 169 phrases, in common everyday
   wording written for Pedant.
3. **Each language's phrases.** **Done,** for the 21 languages learned, in
   `app/src/main/assets/lessons/<code>.json`, following each language's flags (formal, gendered).
   Fresh wording, not the courses' (see DECISIONS.md). Not yet audited by a speaker.

### B. Gemma

4. **Gemma as the quiz's judge, tested.** Not done: the quiz uses it untested (on the roadmap). A small eval in a session: prompts, with answers that
   do the task and answers that don't, in several languages, judged by Gemma and checked by Claude.
   The quiz relies on it only if it's reliable.
5. **Personal phrases.** **Done:** the learner's own line translated, as Repeat word translates now, with the
   language's band set to Basic.

### C. The app

6. **Done.** **Lessons beside conversations:** the home page's Continue conversation, New conversation,
   Continue lesson and Lessons; the Lessons page with the language first, then the topics and their lessons,
   with done ones marked; Continue lesson back to the lesson last left unfinished.
7. **Done.** **A lesson:** the steps above, reusing Repeat word's listening, word by word and grading, with both
   forms for a gendered phrase and Gemma for a personal one; then its exercises.
8. **Done.** **A lesson's quiz:** free recall, graded as above.
9. **Done.** **Progress:** done lessons, per language.
10. **Memory:** not done. Gemma loads as the app starts, as it does for conversations, so it's there
    for a personal phrase or judging an answer not taught.

### D. Tests and docs

11. **Done** (LessonsTest, LessonScreenshotTest). **Tests and docs:** unit tests for reading `lessons.json` and for grading a quiz answer;
    screenshots of the Lessons page, a lesson and its quiz; DECISIONS.md and ROADMAP.md updated.

## Open questions

- **Where the weather goes:** it's in one source (LMU's course, unit 5) and has no topic.
- **A topic's quiz:** whether a topic also has a quiz mixing its lessons' prompts, once they're done.
