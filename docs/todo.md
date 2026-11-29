# TODO

Tactical task list for the **current phase only**. For the phased roadmap and what has
shipped, see [roadmap.md](roadmap.md). Chores and parked ideas live in beads (`bd list`);
deferred *gameplay* scope lives in roadmap.md's phase bullets.

Current focus: **§3.29 — skill sensitivity, SHIPPED (2026-11).** The seventh sub-phase of
the Phase 3 revisit, [decisions.md](decisions.md) **#055**. Executed as planned, every
checkpoint to the decimal (#055 G). **Next session: the Phase 3 revisit's next design pass**,
which rewrites this file.

**The problem, in one line:** the engine responds to skill about 7× more steeply than real
basketball, so unequal teams win by impossible margins and late games are rarely close.

---

## Design pass — how each question resolved

The reasoning behind #055's letters. Deleted when §3.29 closes; the letters are the record.

| Q | Question | Resolved as | In plain terms |
|---|---|---|---|
| 1 | The real figures | #055 E | Sourced from ESPN 2025-26 (below). The figure that decides margins is the **team-strength spread**, true sd 5.87 points a game; final margins and the late close share follow from it plus game noise |
| 2 | The slope instrument | #055 F | A report-only **parity pass**: one engine-only round robin of the 34 harness teams per seed (561 games, ~10 s) for the team spread, factor spreads, final and late margins and star lines, plus a ±2 all-skills ladder. The ladder has no real counterpart in skill units: its target (~4.2 points per skill point) is derived from the sourced spread, so it is observed |
| 3 | Which levers | #055 A, B | The slope is entirely in the contest sensitivities (all at zero: 0.4 points per skill point, from 29.8). Shares: make contest 42%, turnovers 25%, off rebounds 9.5%, team efficiency 4%, every other ≤2%. Dave's call: **two groups**, the make contest at 0.068 and every other contest ×0.073. Uniform ×0.09 left shooting too flat; landing the factor spreads overshot the team spread; a shooter-weighted contest (offense 0.12, defense 0.02) gave louder stars but made a defender irrelevant to FG% |
| 4 | Holding the averages | #055 D | One re-landing pass, eight knobs (and the four block bases), no coupled pair or saturation in the way. `base-three` must move: Dave lifted its freeze for this pass. `base-offensive-rebound` does not (the split holds) |
| 5 | Tunable or static | #055 C | Static, by CLAUDE.md's form rule: model shape, and no consumer (an era profile) for a knob. One new static, `SHOT_SENSITIVITY`; 66 tunables / 32 statics |
| 6 | Scope | #055 H, I | Out: per-player shot-location spread (`gametime-9up`), slot 1 (`gametime-asb`), the per-game noise behind the rest of the late gap (`gametime-iqs`, Dave's call). §3.28's swaps triple as a by-product and are not re-tuned |

Dave's concern was stars going quiet. Measured: today's stars are absurdly loud (top
scorer 49 ppg, top-20 scorers at 70% FG) and the fix lands them near real (table below).
The per-player FG% spread that stays narrow (2.9 vs 6.0) is big men's shot location, which
four shot types cannot show.

### Real figures (ESPN, 2025-26 regular season)

| Measure | Real | Source |
|---|---|---|
| Team-strength spread (true sd, points/game) | **5.87** (raw 6.11; OKC +11.1, WSH −12.0) | Scoreboard finals, 1,231 games (Cup final in, All-Star out). True = raw variance minus the within-team game variance ÷ 82 |
| Mean \|final margin\| · median · sd | 13.27 · 11 · 16.40 | Same finals |
| Games decided by ≤3 / ≤5 / ≤10 | 14.4% / 24.5% / 47.8% | Same |
| Games decided by ≥15 / ≥20 / ≥30 | 37.1% / 22.8% / 7.8% | Same |
| Late steps within 5 / within 10 | **31.5% / 50.7%** | Play-by-play, same games: last 4:48 of Q4 plus all overtime, time-weighted. At 4:48 left: 27.9% / 48.1% |
| Team FG% diff · FGA diff/g · FTr diff (sd across 30 teams) | 2.37 pp · 2.41 · 3.24 | Scoreboard team stat lines |
| Per-team points sd · corr(home, away points) | 12.27 · 0.13 | Regulation finals |
| Stars (players with ≥40 games) | top 33.5 ppg; top-10 28.7; 0.50 per team at 25+, 1.33 at 20+; top-20 scorers 48.6% FG, 61.0% TS | Season stats by athlete |
| TS% sd, ≥8 FGA/g · FG% sd, ≥300 FGA | 3.58 · 6.04 (36.0–70.0) | Same |

### Prototype measurements (throwaway, reverted)

On `main` at `a4ceb42` (§3.28 merged), in a scratch worktree. The sensitivities were read
from the environment and the bases set by `SIM_*` overrides; the probe proved neutral
(same-seed report identical). Round robin = every pair of the 34 harness teams once,
engine only; 10 seeds unless marked.

**The slope** (all skills of one side ±2, 300 pairings, same seeds, seed 1000; points a
game per skill point):

| Variant | Slope | Variant | Slope |
|---|---|---|---|
| today | 29.8 | every contest sensitivity at zero | 0.4 |
| make contest off | 17.1 | uniform ×0.25 / ×0.15 / ×0.10 / ×0.08 | 9.5 / 6.9 / 4.4 / 3.7 |
| turnover contest off | 22.4 | the four 0.5 sites at 0.05, the rest unchanged | 7.8 |
| off-rebound contest off | 27.0 | **#055, re-landed (3 seeds)** | **4.3** |
| team efficiency off | 28.5 | block, and-1, rebound foul, acumen, FT, foul draw, shot mix off | 29.1–30.0 each |

**Parity** (round robin):

| Variant | Team sd (true) | FG diff | FGA diff | Mean \|m\| | ≤5 | ≥20 | Late ≤5 / ≤10 | Player FG% sd |
|---|---|---|---|---|---|---|---|---|
| today | 43.4 | 12.77 | 7.82 | 52.7 | 5.5% | 78.5% | 6.8% / 12.9% | 11.6 |
| zero skill (1 seed) | 0 | — | — | 13.8 | — | — | 26.1% / 46.9% | — |
| uniform ×0.09 (3 seeds) | 5.10 | 1.57 | 2.57 | 15.1 | 22.3% | 31.1% | 24.8% / 44.1% | 2.6 |
| factor spreads, shot 0.075 + ×0.08 (1 seed) | 7.13 | 2.33 | 2.33 | 15.6 | — | — | 24.4% / 43.3% | 2.9 |
| two groups, bases unchanged | 5.94 | 2.09 | 2.26 | 15.1 | 22.9% | 31.0% | 25.0% / 44.8% | 2.8 |
| two groups, re-landed (R2) | 5.79 | 2.12 | 2.81 | 15.5 | 22.3% | 31.0% | 24.8% / 43.6% | 2.9 |
| **#055 (R3)** | **6.06** | **2.22** | **2.77** | **15.5** | **22.0%** | **31.0%** | **24.1% / 43.3%** | **2.9** |
| real | 5.87 | 2.37 | 2.41 | 13.27 | 24.5% | 22.8% | 31.5% / 50.7% | 6.04 |

**Stars** (round robin, 3 seeds, players with ≥15 games):

| Variant | Top ppg | Top-10 | 25+ / team | 20+ / team | Top-20 FG% | Top-20 TS% | TS% sd |
|---|---|---|---|---|---|---|---|
| today | 49.1 | 42.8 | 1.04 | 1.68 | 70.5 | 87.5 | 15.5 |
| two groups (R2) | 30.4 | 27.4 | 0.39 | 1.16 | 49.6 | 62.0 | 3.8 |
| shooter-weighted, 0.12 / 0.02 (not re-landed) | 31.6 | 28.8 | 0.52 | 1.28 | 52.9 | 65.5 | 4.9 |
| real | 33.5 | 28.7 | 0.50 | 1.33 | 48.6 | 61.0 | 3.6 |

**The calibration rows** (standard harness, 10 seeds 1000–10000):

| Row | today | flattened, bases unchanged | R2 | **#055 (R3)** | real |
|---|---|---|---|---|---|
| Points | 114.69 | 121.12 | 114.00 | **114.56** | 115.6 |
| FG% · 3P% | 46.47 · 35.99 | 46.60 · 33.36 | 46.39 · 35.76 | **46.42 · 35.68** | 47.1 · 36.0 |
| FGA · 3PA | 89.36 · 37.08 | 100.84 · 40.55 | 89.41 · 37.10 | **89.48 · 37.10** | 89.1 · 37.0 |
| Turnovers · steals | 14.76 · 8.28 | 7.50 · 4.25 | 14.80 · 8.31 | **14.84 · 8.37** | 14.5 · 8.4 |
| Off · def rebounds | 12.10 · 31.85 | 13.32 · 35.79 | 12.09 · 31.83 | **12.10 · 31.80** | 11.3 · 32.4 |
| Assists · blocks | 26.53 · 4.94 | 29.72 · 4.32 | 26.36 · 4.96 | **26.38 · 4.96** | 26.7 · 4.8 |
| FTA · FT% | 23.60 · 77.47 | 18.24 · 74.91 | 23.07 · 77.07 | **23.51 · 77.60** | 23.5 · 78.0 |
| Fouls · and-1s | 19.53 · 1.66 | 16.46 · 1.58 | 19.58 · 1.67 | **19.54 · 1.65** | 19.9 · — |
| Foul-outs | 0.296 | 0.066 | 0.141 | **0.151** | 0.106 |
| Subs · slot 1 | 31.25 · 37.05 | 31.09 · 37.22 | 31.41 · 36.87 | **31.41 · 36.85** | 31.1 · 35.5 |
| Team-periods in bonus | 51.8% | 38.2% | 53.3% | **53.4%** | — |
| Reversals late (/min) | 0.008 | 0.024 | 0.026 | **0.024** | 0.052 |

R2 is the two groups with the first eight re-landed knobs; R3 adds `ft-base` 0.739 and
`non-shooting-foul-share` 0.402 and runs #055's exact literals. All four reconciliation
lines `OK` on every seed. The parity row's R3 figures: ladder 3.96 / 4.48 / 4.50 points per
skill point (3 seeds); stars top 30.3 ppg, top-10 27.7, 0.39 per team at 25+, 1.13 at 20+,
top-20 49.6% FG and 62.1% TS, TS% sd 3.9.

Read off it:

- **Flattening alone moves nearly every row** (the bases were absorbing the skill lift),
  and **one re-landing pass puts them back.** No row needs a second lever.
- **Foul-outs fall 0.30 → 0.15** at unchanged foul totals, toward a real 0.106. Not
  traced to one contest.
- **The late close share stalls near 25% / 44%** however flat the slope: with zero skill
  effect it is 26% / 47%. Per-game noise (residual sd ~17 against a real ~14) is the rest of
  the gap, accepted (#055 H).
- **The engine's factors add coherently.** Landing the FG% and FGA spreads on real
  overshoots the team spread (7.1); real factors are nearly independent. Land the team
  spread.
- **Reversals late 0.008 → ~0.026 a minute**, §3.28's swaps firing in the close games that
  now exist. Real is 0.052.

---

## §3.29 execution plan (decisions.md #055 — resolved)

**Build preamble.** JDK 25 (the default; no `JAVA_HOME` needed). The **JaCoCo gate is
per-package and runs at `install`, not `test`**: invoke the `test-coverage` skill; a green
`mvn test` does not prove it passes. Invoke `project-docs` before touching any doc. Steps 1–3
touch `SimConfig`, `GameData`, `PossessionEngine` and the resolvers, so run the sim tests
**alone** afterwards (CLAUDE.md).

**⚠ EXPECTED BLAST RADIUS: every seeded game changes** (Step 2 moves every contest
probability). Every seeded assertion re-baselines and that is expected; an **invariant**
test failing (five on the floor, check-out/check-in pairing, the draw count, points
reconciliation, counters vs the log) is a finding. Steps 1 and 3 add no RNG draw. Judge by
**10-seed** means. Profile from the ENVIRONMENT; confirm `Profiles: local,baseline` and all
four reconciliation lines `OK`:

```bash
cd gametime-service && for s in 1000 2000 3000 4000 5000 6000 7000 8000 9000 10000; do SPRING_PROFILES_ACTIVE=local,baseline mvn -q -pl gametime-app test -Dtest=CalibrationHarness -Dcalibration=true -DcalibrationSeed=$s -DfailIfNoTests=false > /tmp/h-$s.txt; done
```

**Step 0 — baseline**
- [x] Run the ten seeds **before any change**; keep the output. Expect the *today* column of
      the calibration table above to the decimal.

**Step 1 — the parity pass, before any constant moves (#055 F)**
- [x] `GameData` tallies the closing-window steps and how many start within 5 and within 10
      points (`|home score − away score|`, read where `PossessionEngine.simulate` already
      computes `homeMargin`, ~94), one sample per step. Follow `SwapReversals`' path; no
      static counters, no RNG.
- [x] `CalibrationHarness` gains a report-only **Parity** section, printed after the main
      report and before *Skill population* so the lines diff clean. Engine only, no DB: build
      each side as `GameSimulator.simulate` does (`buildRotation`, `CoachModifiers.from`,
      `RotationState`, an `L64X128MixRandom`) and call `PossessionEngine.simulate`.
  - **Round robin**: for `i < j` over `TEAMS` in order, home is `i` when `i + j` is even,
    else `j`; seeds `calibrationSeed`, `+1`, … in that order (561 games).
  - **Team spread**: each team's mean margin `r` over its 33 games; within = the mean over
    teams of the variance of its margins; true sd = √max(0, var(r) − within ÷ 33). Print raw
    and true, `(target ~5.87 — SOURCED, ESPN 2025-26)`.
  - **Factor spreads**, sd over the 34 teams: FG% − opponent FG% (pp), (FGA − opponent
    FGA) ÷ 33, 100·FTA/FGA − the opponent's. Ballparks 2.37 · 2.41 · 3.24.
  - **Final margins**: mean |m|, ≤5, ≥20 (ballparks 13.3, 24.5%, 22.8%). **Late**: the
    tally's within 5 / within 10 (ballparks 31.5% / 50.7%).
  - **Stars**: players with ≥15 games on the floor: top ppg, top-10 mean, players at 25+ and
    20+ per team, top-20 scorers' FG% and TS% (`PTS / (2·(FGA + 0.44·FTA))`), TS% sd at ≥8
    FGA a game. Observed, real figures printed beside them. Per-player FG% sd at ≥300 FGA:
    watch-only for `gametime-9up` (real 6.04).
  - **Ladder**: every `i < j` pair, shuffled with `new Random(42)`, the first 300; for each
    of Δ = −2 and +2, pairing `k` plays home `pair[0]`, away `pair[1]`, shifts the home side
    when `k` is even, else the away side, seed `calibrationSeed + k`. Shift every roster
    player's acumen, ballSecurity, passing, teamOffense, drive, freeThrows, longRange,
    perimeter, post, offenseRebound, finishing, foulDrawing, individualDefense,
    teamDefense, defenseRebound, rimProtection, stealing and shotContest by Δ, unclamped
    (foulProne and the unread skills stay). Print the shifted side's margin at each Δ and
    the slope (difference ÷ 4), `(derived ~4.2 from the sourced spread; observed)`.
- [x] Run the ten seeds. Expect the *today* parity row above to the decimal; the main report
      byte-identical to Step 0.

**Step 2 — the sensitivities (#055 A, B, C)**
- [x] New `SimConfig.SHOT_SENSITIVITY = 0.068`, beside `SENSITIVITY`; `ShotResolver.isMade`
      (~59) uses it. `contestProbability` takes the sensitivity as a parameter (its three
      callers pass theirs), or a sibling method: the builder's call.
- [x] `SENSITIVITY` 0.5 → **0.0365**: the turnover (`turnoverProbability` ~1112), off-rebound
      (`ReboundResolver` ~60) and no-basket-foul (`FoulResolver.isFoul` ~59) contests.
- [x] `BLOCK_SENSITIVITY` 0.12 → **0.00876**, `AND_ONE_SENSITIVITY` and
      `REBOUND_FOUL_SENSITIVITY` 0.10 → **0.0073**, `ACUMEN_SENSITIVITY` 0.05 → **0.00365**,
      `TEAM_EFFICIENCY_SENSITIVITY` 0.08 → **0.00584**. Exactly these literals: they are what
      the prototype ran.
- [x] Untouched: `FT_SENSITIVITY`, `SHOT_MIX_SENSITIVITY`, `ASSIST_SENSITIVITY`,
      `TO_CAUSE_SENSITIVITY`, `COACH_SENSITIVITY`, `ENDURANCE_DRAIN_SENSITIVITY`,
      `FOUL_TROUBLE_VALUE_SENSITIVITY`.
- [x] Statics 31 → **32** wherever counted (CLAUDE.md, engine-traps.md's index preamble);
      tunables stay 66.
- [x] `CalibrationHarness.printOffsets` (~1459–1466): the four make-base rows read
      `SHOT_SENSITIVITY`.
- [x] Rewrite each touched javadoc to say what the value is now; the "far below the global
      0.5" rationale on the rare-event sensitivities no longer holds (all scale together).

**Step 3 — re-land the bases (#055 D)**, in `application-baseline.properties` only:
- [x] `base-turnover` 0.062 → **0.125**; `base-three` 0.3375 → **0.358**; `ft-base` 0.705 →
      **0.739**; `base-no-basket-foul` 0.178 → **0.24**; `non-shooting-foul-share` 0.427 →
      **0.402**; `base-block-drive` 0.084 → **0.1109**, `-post` 0.072 → **0.0950**,
      `-perimeter` 0.0345 → **0.0455**, `-three` 0.0075 → **0.0099**; `and-one-base` 0.055 →
      **0.068**. `base-offensive-rebound` does not move.
- [x] Re-measure `PERSONAL_FOULS_PER_TEAM_GAME` (the flagrant divisor) at the landing and set
      it if it moved (#034 G).
- [x] Ten seeds. Expect the **#055 (R3)** columns above to the decimal, main report and
      parity alike. Outside noise of them is a finding: stop and look before touching a
      constant.

**Step 4 — tests**
- [x] Re-baseline every seeded assertion that moves and list them in the commit message.
- [x] `SimConfigTest`: the shot contest reads `SHOT_SENSITIVITY`, the other three
      `SENSITIVITY`; ~105 derives a ballSecurity from `SENSITIVITY` (re-check it still means
      what it says). `FoulResolverTest` ~452 (`AND_ONE_SENSITIVITY < SENSITIVITY / 2`) still
      holds (0.0073 < 0.01825): keep it only if it still states a rule.
- [x] `GameDataTest` / `PossessionEngineTest`: the late tally counts closing-window steps
      only, one per step, and its buckets by `|margin|`.
- [x] Full suite, the sim tests alone, then `mvn install` (the JaCoCo gate).

**Step 5 — docs**
- [x] [calibration.md](calibration.md): a **Team-strength spread** `TARGET (sourced)` row;
      `ballpark (sourced)` rows for final margins, the late close share and the three factor
      spreads; `observed` rows for the ladder and the star lines; each with its *Sources*
      line (the table above). The *Points*, *3P%* (the `base-three` freeze is lifted by
      #055 D: say what the rule is now), *Fouls*, *Foul-outs*, *Turnovers* and *Skill
      population* sections re-stated for the new landing (the "what each constant absorbs"
      table shrinks ~14×). The late-reversals row's rule: the close-game share is no longer
      the main cap. Update the harness `(target ~N)` strings in the same change. Re-measure
      the Current column at 5 seeds 1000–5000 and re-date it.
- [x] [engine-traps.md](engine-traps.md): the knob → `#NNN` index gains the seven
      sensitivities → **#055**; re-word the lines that cite `SENSITIVITY = 0.5` (blocks'
      rationale, the turnover-sensitivity warning, the turnover slope 0.92 / elasticity 0.35,
      which must be re-measured) to the shipped values.
- [x] [possession-flow-model.md](possession-flow-model.md) (~27–39): the contest formula and
      the sensitivity values, and a §3.29 line in its history block.
- [x] [risks.md](risks.md): delete "Skill sensitivity is ~10× too steep" if the TARGET lands;
      keep only what is still a live risk (per-player spread → `gametime-9up`).
- [x] [roadmap.md](roadmap.md): §3.29 to `[x]` with a few-line landing note citing #055; the
      Phase 5 note no longer needs the risks.md warning.
- [x] [CLAUDE.md](../CLAUDE.md): *Current state* names §3.29; the counts read **66 tunables /
      32 statics**.
- [x] Regenerate `docs/constants.md` (`mvn -f gametime-service/pom.xml -pl gametime-tools
      compile exec:java` from the repo root).
- [x] No diagram changes: no branch moves. Confirm the flow notes don't state a sensitivity.
- [x] Edit any #055 letter the build diverged from (G at least, with the 10-seed landing).
      Close `gametime-nj4` after `grep -rn gametime-nj4 docs/ CLAUDE.md`.

### Do NOT

- **Re-tune a sensitivity toward the late close share** (#055 H): game noise caps it at
  ~26% / 47% with no skill effect at all.
- **Land the factor spreads instead of the team spread** (#055 A): the engine's factors add
  coherently and the team spread overshoots (7.1).
- **Touch `base-offensive-rebound`** (#042 D3): the split holds at the landing.
- **Re-tune `sim.defensive-swap-probability`** as swaps rise (#054 H, #055 H).
- **Flatten `FT_SENSITIVITY`** or the shot-mix, assist, cause or coach sensitivities
  (#055 B).
- **Chase the per-player FG% spread** (2.9 vs 6.04) with the make contest: it is shot
  location (`gametime-9up`).
- **Add a `sim.*` knob** for any sensitivity (#055 C).
- **Give the parity pass its own RNG stream or a DB write**: engine only, a fresh seeded
  generator per game, as `GameSimulator` builds one.
- **Reorder the contest arithmetic** (`base + s × (off − def) / 10`, then the clamp): the
  R3 columns reproduce to the decimal only in that form.

### Open at execution

- Where the parity pass lives: a nested class of `CalibrationHarness` (as `SkillPopulation`)
  or its own file. The builder's call; it must print within the harness run.
- `contestProbability`'s shape (Step 2).
- How the late tally is named and carried in `GameData`.

### Verified facts (design pass, against code)

- `contestProbability(base, off, def)` (`SimConfig` ~1084) is linear and clamped through
  `clampProbability`, not logistic: `base + SENSITIVITY × (off − def) / 10`. Its callers are
  `ShotResolver.isMade` (~59), `FoulResolver.isFoul` (~59, `baseNoBasketFoul` vs
  `foulDrawing` and `20 − foulProne`) and `ReboundResolver.isOffensiveRebound` (~60).
  `turnoverProbability` (~1109) passes `SENSITIVITY` to `rareEventProbability`.
- `blockProbability` (~1098), `isAndOne` (`FoulResolver` ~101) and `resolveReboundFoul`
  (~239) use their own sensitivities through `rareEventProbability`;
  `chemistryMakeMultiplier` (~845) multiplies the make probability by the acumen and
  team-efficiency factors.
- Assists only label a made shot (`PossessionEngine` ~680): `ASSIST_SENSITIVITY` moves no
  points. `TO_CAUSE_SENSITIVITY` re-partitions turnovers, never their count (#027 A).
- `PossessionEngine.simulate` computes `homeMargin` and the `closing` flag before
  `advancePossession` on every step (~90–96), with no draw between.
- `GameSimulator.buildRotation(Team)` is package-private, in `sim`, as `CalibrationHarness`
  is; `TeamQueryService.getTeam` maps a fresh `Team` each call, so shifting a ladder side's
  skills does not leak into the next game.
- `PlayerGameState` copies every skill at construction (~153–167); its counters
  (`getPoints`, `getFieldGoalsAttempted`, …, `getOnFloorPossessions`) are what the parity
  pass reads.
- The harness's 34 `TEAMS` play neighbors only (two distinct pairings per seed), so it
  cannot measure a team spread: hence the separate round robin.
- `CalibrationHarness.printOffsets` reads `SimConfig.SENSITIVITY` for the four make bases,
  turnovers, the no-basket foul and the off rebound (~1459–1478).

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
