# Plan: Memory and speed

The plan for making a turn faster on the phone by needing less memory, broken into tasks. Tasks marked
Done are built; the others aren't. On hold for now.

## Context

A turn in Repeat word (the learner's English line, Gemma's translation, Piper reading it, word by word,
then Gemma's reply) was slow, and the app sometimes closed. Profiles on a Samsung Galaxy S23+ (8 GB,
Android 17) with Gemma 4 E4B showed why: the app needed more memory than the phone had free, so Android
pushed Gemma's model (about 2.1 GB, read from storage) out of memory, and Gemma had to read it back
while it worked. In one profile Gemma took 9 s to write a translation that took 0.9 s in the turn
before, and over 26 s to write a reply.

E4B stays: memory is saved elsewhere (see DECISIONS.md). Other apps running in the background are the
normal case, so the app has to fit alongside them.

## How it's measured

- **The parts test** (Settings, debug mode): loads each part on its own and measures its memory and
  time, and tests ideas before they're used. See PartsTest.kt.
- **Profile** (Settings, debug mode): Android's system trace of the app, with each step as a named
  block. Android limits it to 32 MB, about 23 s.
- **A session on a computer, over adb:** full Perfetto traces with no size limit, call stacks (the app
  is profileable), native heap profiles (heapprofd) and logcat.

## Done

1. **A tap never waits for a background lookup.** **Done.**
2. **The translation instructions are read as the conversation opens.** **Done.**
3. **The translation is read a sentence at a time,** as Gemma writes it. **Done.**
4. **The Tutor's note on expressions removed** for the memory it used; on the roadmap. **Done.**
5. **No speech recognizer for a word tried in the practice window,** which only ZIPA hears. **Done.**
6. **Gemma's one-off conversations set up and closed one at a time,** so two are never in memory at
   once. **Done.**
7. **Gemma's text redrawn four times a second** as it writes, not at every word. **Done.**
8. **Freed memory given back to the phone straight away** when a model or a Gemma conversation is
   given back (the speech recognizer's 358 MB had taken 5–10 s). **Done.**
9. **ONNX Runtime's memory pool off** for the speech recognizer, ZIPA and Piper: Piper and ZIPA held
   453 MB instead of 859 MB, and were no slower. **Done.**
10. **A kept copy of the reply translation's instructions:** about 1 s faster per reply, next to no
    memory. **Done.**
11. **ZIPA given back while Gemma replies,** loaded again at the next tap. **Done.**
12. **ZIPA not loaded for the learner's English line:** it loads once the translation is written. The
    translation was 0.6–1.1 s faster. **Done.**

Tried and not used: Gemma writing one throwaway word before the first translation (the phone pushed
about 300 MB to swap to make room for it).

## Next

13. **Profile a real turn on the latest build.** Two turns in Repeat word, recorded by the computer
    session with the prompt below. Questions:
    - Does Gemma's model now stay in memory through a turn? If not, what pushes it out?
    - What is the app's own 100–250 MB (the Java heap, the dictionary, the screen, caches)?
    - How long does each step take now, against the profile of build-284?
14. **Check word by word after a short phrase.** ZIPA now loads after the translation, so after a
    phrase Piper reads in under about 3 s, word by word could start up to 1–2 s later. To be tried on
    the phone.

## Then, depending on task 13

- **The app's own memory,** if the heap dump shows something worth cutting.
- **About 70 MB that LiteRT-LM keeps after each closed one-off conversation,** until Gemma's next step:
  whether LiteRT-LM has a setting for it.
- **Whatever still pushes Gemma's model out,** if something does.

## The prompt for task 13

For the session on a computer with the phone plugged in (adb).

````text
Profile my Android app Pedant (package com.pedant.app, the latest build, profileable) over adb while I
do two turns in it, and write a report I can paste to another Claude session. Don't change any project
files; put scripts and traces in a scratch folder.

Since the last profile (build-284) the app gives memory back sooner: ONNX Runtime's memory pool is off
for the speech recognizer, ZIPA and Piper; freed memory is returned to the phone straight away; ZIPA is
given back while Gemma replies and isn't loaded for the learner's English line (it loads once the
translation is written); Gemma keeps copies of its translation and reply-translation instructions.
I want to know whether Gemma's model (about 2.1 GB of memory-mapped file pages) now stays in memory
through a turn, what still pushes it out if it doesn't, and what the app's own Java memory is.

The turn (Repeat word mode): I tap the talk button and say an English phrase; the speech recognizer
transcribes it; Gemma 4 E4B (LiteRT-LM, CPU) translates it into French; Piper reads it a sentence at a
time while ZIPA loads and works out the expected sounds; then word by word, each word said and tried;
then the whole phrase; then Gemma replies (Piper reads it) and translates its reply.

1. Record a system trace with Perfetto (adjust if rejected, and say what changed):

  buffers { size_kb: 262144 fill_policy: DISCARD }
  buffers { size_kb: 65536 fill_policy: DISCARD }
  data_sources { config { name: "linux.ftrace" target_buffer: 0 ftrace_config {
    ftrace_events: "sched/sched_switch"
    ftrace_events: "sched/sched_waking"
    ftrace_events: "sched/sched_process_exit"
    ftrace_events: "sched/sched_process_free"
    ftrace_events: "task/task_newtask"
    ftrace_events: "task/task_rename"
    ftrace_events: "power/cpu_frequency"
    ftrace_events: "kmem/rss_stat"
    ftrace_events: "vmscan/mm_vmscan_direct_reclaim_begin"
    ftrace_events: "vmscan/mm_vmscan_direct_reclaim_end"
    ftrace_events: "vmscan/mm_vmscan_kswapd_wake"
    ftrace_events: "vmscan/mm_vmscan_kswapd_sleep"
    ftrace_events: "oom/oom_score_adj_update"
    atrace_categories: "am"
    atrace_categories: "dalvik"
    atrace_categories: "view"
    atrace_apps: "com.pedant.app"
  } } }
  data_sources { config { name: "linux.process_stats" target_buffer: 1
    process_stats_config { scan_all_processes_on_start: true proc_stats_poll_ms: 1000 } } }
  data_sources { config { name: "linux.sys_stats" target_buffer: 1
    sys_stats_config { meminfo_period_ms: 1000 vmstat_period_ms: 1000 } } }
  data_sources { config { name: "android.log" target_buffer: 1 android_log_config {
    log_ids: LID_DEFAULT log_ids: LID_CRASH log_ids: LID_SYSTEM log_ids: LID_EVENTS } } }
  data_sources { config { name: "linux.perf" target_buffer: 0 perf_event_config {
    timebase { frequency: 100 }
    callstack_sampling { scope { target_cmdline: "com.pedant.app" } } } } }
  duration_ms: 180000
  write_into_file: true
  file_write_period_ms: 2500

  e.g. adb shell perfetto --txt -c - -o /data/misc/perfetto-traces/turn.pftrace < turn.pbtx
  Don't poll dumpsys meminfo during it (last time that caused 48 garbage collections in the app).
  You may run `adb logcat -b all` to a file. Tell me when it's recording; I'll do two turns. Note the
  wall-clock time of anything I tell you I'm doing.

2. Right after, with the app still open, take one Java heap dump with Perfetto:

  buffers { size_kb: 262144 }
  data_sources { config { name: "android.java_hprof" java_hprof_config {
    process_cmdline: "com.pedant.app" dump_smaps: true } } }
  duration_ms: 10000

  and run `adb shell dumpsys meminfo com.pedant.app` once.

Analyse with the Perfetto trace processor (pip install perfetto pandas).
The app marks its steps as async slices: "Tap: until listening", "Listening", "Microphone: start",
"Speech recognizer: load"/"transcribe", "Gemma: …" (each answer split into "…: reading", until its first
word, and "…: writing"; e.g. "Gemma: translate", "Gemma: reply", "Gemma: translate the reply"),
"Piper: make audio"/"play", "ZIPA: load"/"hear", "Expected sounds", "Hear a try (words and sounds)",
"Turn: English to the phrase said", "Turn: waiting for word by word", "Turn: Gemma's reply",
"Stop background lookups", "Give freed memory back", plus a counter "Pedant memory (MB)".

Report:
- whether anything was lost, and whether the markers and call stacks are there;
- a timeline of each turn: each step with when it started and how long it took;
- Gemma's model in memory: the app's file-backed RSS (rss_stat, mem.rss.file) over each turn, and in
  particular whether it drops during the turn and what was happening when it did; and the same for
  anon and swap;
- for each Gemma step: time reading and writing, its threads' run / runnable / blocked (page faults)
  time, and how much of its samples were in the kernel;
- the phone's free and available memory, kswapd and direct reclaim, and any kills, over each turn;
- the Java heap dump: total Java heap, and the biggest classes and objects by retained size (with
  what holds them); dumpsys meminfo's breakdown (Java heap, native heap, code, stack, graphics, other);
- anything in the app running that shouldn't be during a turn.
Plain text, times in ms or s, sizes in MB, no recommendations.
````
