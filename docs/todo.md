# TODO

Tactical task list for the **current phase only**. For the phased roadmap and what has
shipped, see [roadmap.md](roadmap.md). Chores and parked ideas live in beads (`bd list`);
deferred *gameplay* scope lives in roadmap.md's phase bullets.

Current focus: **§3.30 — double dribble, SHIPPED (2026-11).** The eighth sub-phase of the
Phase 3 revisit (`gametime-1hg`), [decisions.md](decisions.md) **#056**. Executed as planned:
the same-seed diff moved only labels (#056 E). **Next session: the Phase 3 revisit's next
design pass**, which rewrites this file.

**The change, in one line:** a tenth turnover cause, `DOUBLE_DRIBBLE`, carved out of
`TRAVELLING`'s weight so that nothing but the label of some travels changes.

---

## Design pass — how each question resolved

The reasoning behind #056's letters. Deleted when §3.30 closes; the letters are the record.

| Q | Question | Resolved as | In plain terms |
|---|---|---|---|
| 1 | What it stands for | #056 B | ESPN logs two dribble labels: `Double Dribble` (95) and `Disc Dribble` (49, the rulebook's discontinued dribble). Dave's call: `Double Dribble` only, **0.27%** |
| 2 | Where its share comes from | #056 C | Steals are on target (8.36 vs 8.41), so leave them alone (Dave). Adding 0.27 on top would dilute `STOLEN` 56.0% → 55.85% and steals by ~0.02. Taking it from `TRAVELLING` keeps the total at 100, which is also the direction real data points (travelling 3.6% real vs 6% engine). Re-sourcing all ten was the bigger option, not taken |
| 3 | Flat or leaned | #056 B | Flat. `ballSecurity` already gates the turnover; leaning on it again counts it twice |
| 4 | Bundle with `gametime-8yi` | #056 E | Alone. 8yi has its own design question (who drew the charge) and a schema change |
| 5 | Classification | #056 A | A dead-ball violation (the bead said live-ball). No engine consequence: turnovers carry no live/dead flag |

**Why the stream does not move (#056 D).** `pickCause` draws once, `roll = u × total`, and
walks `TurnoverCause.values()` in declaration order. With `DOUBLE_DRIBBLE` declared right
after `TRAVELLING` and `5.73 + 0.27 = 6.0`, the total and every other cause's interval are
unchanged: `STOLEN` still owns `[0, 56)`, so `pickStealer` runs on the same turnovers, and
`OFFENSIVE_FOUL` (the only other cause with a consequence: a `FOUL` event, `recordFoul`,
the bonus) keeps its interval. The rolls in the top 0.27 of `TRAVELLING`'s interval now read
`DOUBLE_DRIBBLE`. Nothing else in any game changes. ⚠ Floating point: `5.73 + 0.27` and
`6.0` can differ in the last bit, which could flip a roll that lands exactly on a boundary.
The same-seed diff is the proof, not this argument.

### Real turnover mix (ESPN play-by-play, 2025-26 regular season)

Every completed game (1,231; the Cup final in, All-Star out), counted from the play type.
35,699 turnovers, 14.5 per team-game. Steals are read from the turnover play's text.

| Engine cause | Engine weight | Real share | ESPN types |
|---|---|---|---|
| `STOLEN` | 56 | **58.0%** | `Bad Pass` / `Lost Ball` with a steal (8.41 per team-game) |
| `SHOT_CLOCK_VIOLATION` | 10 | 4.6% | `Shot Clock` |
| `OFFENSIVE_FOUL` | 9 | 10.2% | `Offensive Foul` |
| `BAD_PASS` | 8 | 12.1% | `Out of Bounds - Bad Pass`, `Bad Pass` without a steal |
| `TRAVELLING` | 6 → 5.73 | 3.6% | `Traveling` |
| **`DOUBLE_DRIBBLE`** | **0.27** | **0.27%** | `Double Dribble` (95) |
| `LOST_BALL_OUT_OF_BOUNDS` | 4 | 6.5% | `Out of Bounds - Lost Ball`, `Lost Ball` without a steal |
| `3_SECONDS_VIOLATION` | 3 | 0.34% | `3-Second` |
| `8_SECONDS_BACKCOURT_VIOLATION` | 2 | 0.14% | `8-Second` |
| `OVER_AND_BACK` | 2 | 0.80% | `Back Court` |
| *(none)* | | 3.4% | `Out of Bounds - Step` 2.3%, `Offensive Goaltending` 0.41%, `Palming`, `5-Second`, `Disc Dribble` ~0.15% each, and rarer types |

The rare violations run 2–14× real and `SHOT_CLOCK_VIOLATION` about 2×. Re-weighting them
is out of scope (#056 E, `gametime-3aw`).

---

## §3.30 execution plan (decisions.md #056 — resolved)

**Build preamble.** JDK 25 (the default; no `JAVA_HOME` needed). The **JaCoCo gate is
per-package and runs at `install`, not `test`**: invoke the `test-coverage` skill; a green
`mvn test` does not prove it passes. Invoke `project-docs` before touching any doc. Step 1
touches `TurnoverResolver` and `SimConfig`, so run the sim tests **alone** afterwards
(CLAUDE.md).

**⚠ EXPECTED BLAST RADIUS: labels only.** No seeded game should change but for some
`TRAVELLING` events reading `DOUBLE_DRIBBLE`. A seeded assertion that counts `TRAVELLING`
(or all causes) may move; anything else moving (points, steals, fouls, minutes, a
reconciliation line) is a **finding**: stop and check #056 D before re-baselining. Profile
from the ENVIRONMENT; confirm `Profiles: local,baseline` and every reconciliation line `OK`:

```bash
cd gametime-service && for s in 1000 2000 3000 4000 5000; do SPRING_PROFILES_ACTIVE=local,baseline mvn -q -pl gametime-app test -Dtest=CalibrationHarness -Dcalibration=true -DcalibrationSeed=$s -DfailIfNoTests=false > /tmp/h-$s.txt; done
```

**Step 0 — baseline**
- [x] Run the five seeds **before any change**; keep the output.

**Step 1 — the cause (#056 A, B, C, D)**
- [x] `TurnoverCause`: `DOUBLE_DRIBBLE("DOUBLE_DRIBBLE")` declared **directly after
      `TRAVELLING`** (one-line javadoc: a dribble violation).
- [x] `TurnoverResolver.causeWeight`: `case DOUBLE_DRIBBLE -> config.toWeightDoubleDribble();`
      flat, no lean.
- [x] `SimConfig`: field, constructor parameter (`@DecimalMin("0.0")`), assignment and
      accessor beside `toWeightTravelling`. The count goes **66 → 67** in all four places: the
      header comment (~24), `baseline()`'s javadoc (~932), its error message (~941) and the
      `BASELINE_PROFILE` javadoc (~952), plus `SimConfigProfileBindingTest.EXPECTED_TUNABLE`.
- [x] `application-baseline.properties`: `sim.to-weight-travelling=5.73`,
      `sim.to-weight-double-dribble=0.27` on the next line; "The nine to-weight-*" → ten.
      Check no other profile sets a `to-weight-*` (none does today).

**Step 2 — the harness**
- [x] The cause-mix block (~970) prints `%.2f` so 0.27% is readable, and its header no
      longer says "no target": `DOUBLE_DRIBBLE` carries `(target 0.27%)`.
- [x] The steals line (~909): "the nine cause weights" → ten.
- [x] **Same-seed proof:** the five seeds again, `diff` against Step 0. Identical but for the
      cause-mix block (its format, `TRAVELLING` down ~0.27 points, the new line). Any other
      difference is a finding. Then confirm the 5-seed `DOUBLE_DRIBBLE` share sits near 0.27%
      (~14 per 5,000 turnovers is noisy: judge it pooled).

**Step 3 — tests**
- [x] `TurnoverResolverTest`: `pickCauseCoversAllNineCauses` → all causes (100k draws reach a
      0.27% cause ~270 times). Add a test that the weight is read: `DOUBLE_DRIBBLE` at 0 never
      drawn, or its share near 0.27% over many draws.
- [x] Re-baseline only label-counting assertions, and list them in the commit message.
- [x] Full suite, the sim tests alone, then `mvn install` (the JaCoCo gate).

**Step 4 — docs**
- [x] [game-events.md](game-events.md): `DOUBLE_DRIBBLE` in the `TURNOVER` row (~127) and the
      "other seven causes" list (~39) → eight; "nine turnover causes" (~31, ~99) → ten; the
      no-counterparty row (~190): eight unforced causes.
- [x] [possession-flow-turnover.puml](possession-flow-turnover.puml): nine → ten (title, ~4,
      ~21, ~27); `DOUBLE_DRIBBLE` in the non-steal list after `TRAVELLING`; "NULL on all
      eight … Seven have no counterparty" → nine / eight.
      [possession-flow.puml](possession-flow.puml) ~52 and ~111, CLAUDE.md ~139: ten causes.
      Render with `plantuml -DPLANTUML_LIMIT_SIZE=16384 -tpng docs/possession-flow*.puml` and
      look at the PNGs.
- [x] [game.md](game.md) ~95 and ~303: ten causes.
- [x] [calibration.md](calibration.md): a **Double-dribble share** `TARGET (sourced)` row
      (0.27%, Current from Step 2); the steals row (~81) "the nine" → ten; the cause-mix row
      (~94) re-measured. A *Sources* line: turnover causes counted from ESPN play-by-play
      (the table above, `Double Dribble` only, not `Disc Dribble`).
- [x] [engine-traps.md](engine-traps.md) ~405: the cause weights → #027, `DOUBLE_DRIBBLE`'s
      weight and placement → **#056**; ~367 "all nine causes" → ten.
- [x] `TurnoverCause` class javadoc: `DOUBLE_DRIBBLE` is unforced, charged like `TRAVELLING`.
- [x] [roadmap.md](roadmap.md): §3.30 to `[x]` with a few-line landing note citing #056.
- [x] [CLAUDE.md](../CLAUDE.md): *Current state* names §3.30; the counts read **67 tunables /
      32 statics**.
- [x] Regenerate `docs/constants.md` (`mvn -f gametime-service/pom.xml -pl gametime-tools
      compile exec:java` from the repo root).
- [x] Edit any #056 letter the build diverged from. Close `gametime-1hg` after
      `grep -rn gametime-1hg docs/ CLAUDE.md`.

### Do NOT

- **Declare `DOUBLE_DRIBBLE` anywhere but directly after `TRAVELLING`** (#056 D). At the end
  of the enum it relabels the four causes after it; before `OFFENSIVE_FOUL` it moves charges,
  fouls and the stream.
- **Add the weight on top of the nine** or re-tune `to-weight-stolen` (#056 C, #042 I):
  steals are derived and on target.
- **Lean the weight on a skill** (#056 B).
- **Fold `Disc Dribble` into the target** (#056 B, Dave's call).
- **Re-weight the other causes** toward the real mix in this pass (#056 E).

### Open at execution

- Whether the harness check on the 0.27% share is a pooled 5-seed figure or a band: it is
  too rare to judge per seed.

### Verified facts (design pass, against code)

- `TurnoverResolver.pickCause` (~40) makes one `nextDouble()` draw, `roll = u × total`, and
  walks `TurnoverCause.values()` in declaration order. Four causes lean:
  `SHOT_CLOCK_VIOLATION` (acumen, pressure), `OFFENSIVE_FOUL` and `BAD_PASS` (teamOffense);
  `TRAVELLING` and the causes after it are flat.
- `PossessionEngine.resolveTurnover` (~358) draws `pickStealer` only for `STOLEN` and emits a
  second `FOUL` event only for `OFFENSIVE_FOUL`; every other cause is one `TURNOVER` event
  with the outcome string and no draw.
- `BoxScoreSummarizer` (~204) reads only `STOLEN`'s outcome; the turnover count takes every
  cause. The harness tallies causes by outcome string in a `HashMap` and prints in enum order.
- The nine `to-weight-*` live only in `application-baseline.properties` (~117–125); they
  total 100.

---

## Where deferred work lives (not here)

Pointers only; the reasoning lives at the destination.

- **Phase structure and seams** → [roadmap.md](roadmap.md), the Phase 3 revisit
- **Why per-game noise runs above real** (the rest of the late close-share gap) →
  `gametime-iqs`
- **Per-player realism** (shot location, skill balance, seed data) → `gametime-9up`,
  [risks.md](risks.md)
- **Other strategic substitutions** (going small, hot hand, closing lineups, garbage time,
  score-aware rotation) → `gametime-zcv`, narrowed by #054
- **Top-minutes slot** → `gametime-asb`; **plus/minus** → `gametime-qs7`
- **The other cause weights against the real mix** → `gametime-3aw`
- **The charge drawer and a charges-drawn stat** → `gametime-8yi`
- **Held balls** → `gametime-dcr`; **event time vs `game.played_at`** → `gametime-vpe`
- **Historical summarization, retention and season-close rollups** → `gametime-1b1`
- **Seed roster history gap** → `gametime-6x9`
- **PER** → `gametime-bnp`
- **Calibration targets, residuals and the rules for moving them** →
  [calibration.md](calibration.md), the source of truth
- **Engine traps and measured elasticities** → [engine-traps.md](engine-traps.md)
- **Open seams of a shipped engine sub-phase** → that entry's letters in
  [decisions.md](decisions.md): technicals **#032**, foul trouble and defender
  over-dispersion **#031**, the foul handoff **#047**, sub cadence **#051**, who comes in
  **#052**, the check interval **#053**, late swaps **#054**
- **Chores and parked ideas** → beads (`bd ready`; `bd list --status deferred`)
- **Live risks** → [risks.md](risks.md)

**Standing facts (true every phase):**

- `CalibrationHarness` is disabled by default; run it with `-Dcalibration=true
  -DcalibrationSeed=NNNN` and judge the 5-seed mean. **Re-run after any `SimConfig`
  change.** The sim profile comes from the environment, `SPRING_PROFILES_ACTIVE=local,baseline`;
  the `-D` form does not reach the forked Surefire JVM. `baseline` must always be in the list
  (it carries all 66 tunables), and **order is positional**: putting it last lets it win and
  silently neutralizes an era profile. The report's effective-config dump catches that.
- **Do not touch `MAX_OFFENSIVE_RETENTIONS_PER_POSSESSION`'s baseline value** without its
  own recalibration pass (#034 B).
