# Calibration targets

**What the simulation is tuned toward, where it sits now, and the rules for reading and
moving each number.** This is the source of truth for targets. It is a reference, not a
history: how a target was argued or which pass landed it is in
[decisions.md](decisions.md); constants that bite are in [engine-traps.md](engine-traps.md).

Live constant values are in `application-baseline.properties`, not here, so they cannot
drift from the file that binds them. This doc names the knob and the rule.

## Measuring

`CalibrationHarness` is disabled by default and **reports, never gates**:

```bash
mvn -f gametime-service/pom.xml test -pl gametime-app -Dtest=CalibrationHarness -Dcalibration=true -DcalibrationSeed=1000 -DfailIfNoTests=false
```

- **Profile comes from the environment**: `SPRING_PROFILES_ACTIVE=local,baseline`. A `-D`
  flag does not reach the forked Surefire JVM, and the failure looks like a database
  error. Confirm the report's `Profiles:` line before trusting any number.
- **Judge by the mean of several `-DcalibrationSeed` runs.** Per-seed noise is about ±1.5
  points. Technicals, flagrants and 3P% need 5 seeds as a hard floor.
- **Every target here belongs to the `baseline` profile.** Era profiles are supposed to
  miss most of them. On a non-baseline run the harness drops the `(target ~N)` strings and
  prints a delta against the baseline landing; a delta claims nothing about what a number
  should be. There is no per-profile target set.
- **The harness self-verifies four identities**: assists+blocks vs. the box score, FT
  sources summing to total FTs (empty `UNKNOWN` bucket), points (events = box score = final
  score), and the rebound pool (every `REBOUND` naming a player is a box-score rebound).
  A `MISMATCH` on any of them invalidates the rows it feeds: fix the instrument first.
- **The harness keeps its own copy of the penalty tally** (per team-period, for the
  bonus-rate line), separate from `GameData.isInBonus`. A foul kind excluded from one and
  not the other (today only `TECHNICAL_FOUL`) makes the instrument disagree with the engine.

**When a target changes**, update this table **and** the harness `(target ~N)` strings in
the same commit. **When a target becomes sourced**, record the named source and season,
whether it is a league average or per-team mean, and whether it is pace-adjusted.

## The table

Per team per game unless noted. **Current** is the 5-seed mean (seeds 1000–5000) on the
`baseline` profile, re-measured 2026-11-29 with the flattened skill slope and its base
re-landing. Every contest probability moved, so every seeded game changed. The parity rows
come from the harness's separate round robin (see *Team-strength spread*). Sourced rows are
Basketball-Reference league averages, per game, 2025-26, except where a row names another
source.

**Type:** `TARGET` = calibrated, steer by it. `ballpark` = a plausibility range; judge
against it but do not calibrate to it. `observed` = no target, reported for visibility.

Five rows are **known residuals**, deliberately out of band: def rebounds, off rebounds,
fouls, 3P% and top-starter minutes. They are not drift and not a to-do list; the reason is
in each row.

| Measure | Type | Target | Current | Rule |
|---|---|---|---|---|
| Points | TARGET (sourced) | 115.6 | 114.90 | Not independent: points track **FGA**, since threes and FTs sit on target. Tune FGA, not this |
| FG% | TARGET (sourced) | 47.1% | 46.62% | Set by `base-drive` / `base-post` / `base-perimeter`. **`base-three` does not move to land it**; see 3P% |
| 2P% *(derived)* | TARGET (sourced) | 55.0% | 54.10% | `(FGA×FG% − 3PA×3P%) / (FGA − 3PA)`. See *2P%* below |
| 3P% | TARGET (sourced) | 36.0% | 36.10% | **Residual-class row.** `base-three` is frozen against this row; only a pass that changes the make contest's slope re-lands it, in the same pass. It moves about ±0.5 with who is on the floor and with any reshuffle of the seed stream (a new RNG draw alone moved it −0.5 at 10 seeds): an accepted gap, not tuned toward. The ±0.25 band is tighter than the row's run-to-run spread (about 0.15 sem), so it can fail by chance: judge the band before the number, and a reshuffle against a same-code control |
| Assists | TARGET (sourced) | 26.7 | 26.46 | A putback (`shooter == rebounder`) is assisted at `OFFENSIVE_REBOUNDER_ASSIST_LEAN` (0.5) × the ordinary chance. **Do not re-land with `sim.base-assist`** |
| Turnovers | TARGET (sourced) | 14.5 | 14.88 | `sim.base-turnover`, floor-free via `turnoverProbability` (`clampRareProbability`). Slope ~+1.12 TO per +0.01 base (elasticity 0.94). See *Turnovers*. Steals derive from this |
| Blocks | TARGET (sourced) | 4.8 | 4.95 | On target. The block roll is floor-free (`clampRareProbability`), so all four `base-block-*` are live. Scale the four together to keep their ratios, and expect ~0.55 elasticity |
| Top-starter minutes | TARGET (sourced) | ~34–36 | 36.9 | **Residual (+0.9 over the band), accepted.** Real is 35.5. The sub thresholds are the wrong lever: they change how minutes are cut into stints, not a player's share, and chasing it with them breaks the stint and substitution rows. Open as `gametime-asb`. See *Sources for the foul and minutes rows* |
| Minutes ceiling | TARGET (sourced) | nobody over ~42 | not measured | Real: a player tops 42 in 3.6% of team-games, overtime included |
| Substitutions | TARGET (sourced) | 31.1 | 31.36 | Check-outs per team-game, subs at period breaks included (the engine has no breaks). Set by the energy rates, `sim.sub-reentry-energy-threshold` and `sim.fatigue-check-interval`, together with the stint row; a longer interval starves subs, and the sub thresholds alone trade subs for stints. See *Sources for the foul and minutes rows* |
| Stint length (min) | ballpark (sourced) | 6.9 (starters 7.5, bench 5.7) | 6.62 (7.25 / 5.70) | Team minutes ÷ check-ins, starter check-ins included, lineups carried across periods. Judge the starter / bench split with the count: short starter stints with long bench ones can fake the count |
| Sub moments | ballpark (sourced) | 20.9 | 21.03 | A team's rotation steps with at least one sub, any cause. Set with the grouped share by `sim.fatigue-check-interval`: **do not re-tune the interval toward either** |
| Grouped share | ballpark (sourced) | 57% | 59.5% | Subs made in a step with two or more ÷ all subs. The harness's late ratio (closing-window moments per step ÷ the game's, ~1.11) is watch-only and depends on how the interval lines up with the period |
| Reversals, late (/team-min) | ballpark (sourced) | 0.052 | 0.0228 | A out for B, then B out for A within 60 s of game clock, counted where the second swap falls; late = the closing window. **About half of real, accepted.** It follows the share of close late games (43% within 10 against a real 51%), which game noise caps; see *Team-strength spread*. **Do not raise `sim.defensive-swap-probability` toward it.** Judge at 10 seeds (0.024) |
| Reversals, elsewhere (/team-min) | ballpark (sourced) | 0.008 | 0.0017 | The same count outside the closing window: fatigue and foul-trouble subs undone quickly. Not tuned |
| Fouls | TARGET (sourced) | 19.9 | 19.53 | **Residual (−0.37).** Lever is `base-no-basket-foul`. Over-determined with FGA: each extra foul costs **1.49 FGA**, so closing the gap would pull FGA out of band. It moves only as a side effect of re-landing FGA. `PERSONAL_FOULS_PER_TEAM_GAME` (the flagrant divisor) must be re-measured whenever the foul rate moves |
| FTA | TARGET (sourced) | 23.5 | 23.42 | `sim.non-shooting-foul-share`. See *Non-shooting-foul share* |
| FT% | TARGET (sourced) | 78.0% | 77.84% | `sim.ft-base`. Realized FT% is `ftBase + 0.20 × (freeThrows − 10)/10`, read per attempt, so the base is not the landing. See *Skill population against the scale* |
| 3PA | TARGET (sourced) | 37.0 | 37.10 | `sim.shot-share-*`. Charged three share is 41.3% vs a real 41.5% |
| FGA | TARGET (sourced) | 89.1 | 89.30 | `sim.base-no-basket-foul`, **not** `non-shooting-foul-share` (both foul branches return before an attempt is charged). Bought against Fouls |
| Off rebounds | TARGET (sourced) | 11.3 | 11.93 | **Residual (+0.63), reported not tuned.** See *Rebound pool* |
| Def rebounds | TARGET (sourced) | 32.4 | 31.72 | **Residual (−0.68), reported not tuned.** The pool total itself is 43.65 vs 43.70. See *Rebound pool* |
| Pace (poss/48) | TARGET (sourced) | 99.4 | ~100 nominal | |
| Steals | observed | 8.4 | 8.36 | **Derived, not tuned**: turnovers × the `STOLEN` share. Do not chase 8.4; the ten `to-weight-*` are frozen and the share is not a lever |
| Foul-outs | ballpark (sourced) | 0.106 | 0.150 | `sim.foul-trouble-keep-probabilities`. Also moves with every FGA re-landing on the foul lever. See *Foul-outs* |
| Players at 4 / 5 / 6 fouls | ballpark (sourced) | 1.01 / 0.43 / 0.11 | 1.12 / 0.55 / 0.15 | The real diagnostic for foul-outs |
| Technicals | ballpark (soft source) | ~0.31–0.34 | 0.367 | 5 seeds only. See *Technicals* |
| Flagrants | ballpark (soft source) | ~0.10–0.12 | 0.153 | 5 seeds only; coarsest row. See *Flagrants* |
| Flagrant-2s | none | | 0.029 | The ejection driver (15% share of flagrants) |
| Ejections | none | | 0.037 | Both causes |
| Fouled-three rate | ballpark | ~2% of 3PA | 3.15% *(corrected)* | Scale-free. Judge the corrected figure, not the raw tally (1.75%) |
| 3-FT trips | ballpark | ~0.3–0.6 | 1.17 *(corrected)* | The range was set at half the current 3PA, so the count scales with 3PA |
| And-1s | ballpark | ~4–6% of made FG | 1.67 (4.0%) | |
| Fouls / team / period | observed | | 4.81 | The bonus threshold is 5, so the penalty rate is volatile |
| Team-periods in bonus | observed | | 53.3% | A result, not a knob, but it **prices** the FTA share |
| Out of bounds | observed | | 4.20 | |
| Turnover cause mix | observed | `STOLEN` dominant | 56.3% | No per-cause target but the row below |
| Double-dribble share | TARGET (sourced) | 0.27% | 0.30% | Flat `sim.to-weight-double-dribble` over a total of 100, carved from `to-weight-travelling`. ~9 a seed: judge it pooled over 5 seeds |
| Period-by-period FG% | observed | flat | flat | Correct fatigue behavior |
| **Team-strength spread** (true sd, pts/g) | TARGET (sourced) | 5.87 | 5.92 | The parity round robin. Set by the contest sensitivities as a group, **not** by any base. Land this, not the factor spreads below. See *Team-strength spread* |
| Team FG% · FGA · FTr differential (sd over teams) | ballpark (sourced) | 2.37 pp · 2.41 /g · 3.24 | 2.17 · 2.69 · 3.30 | The four factors. The engine's add coherently, so landing them on real overshoots the team spread |
| Mean \|final margin\| · ≤5 · ≥20 | ballpark (sourced) | 13.3 · 24.5% · 22.8% | 15.6 · 22.0% · 31.1% | Follows the team spread plus per-game noise, which runs above real (`gametime-iqs`) |
| Late steps within 5 / 10 | ballpark (sourced) | 31.5% / 50.7% | 23.9% / 42.7% | Closing-window steps by the score at their start. **Capped by game noise**: 26% / 47% with no skill effect at all. Do not re-tune a sensitivity toward it |
| Ladder slope (pts/g per skill point) | observed | ~4.2 *(derived)* | 4.18 | Every contested skill of one side ±2. No real counterpart in skill units; the ~4.2 is derived from the team spread |
| Stars: top ppg · top-10 · 25+ / 20+ per team | observed | real 33.5 · 28.7 · 0.50 / 1.33 | 30.6 · 27.8 · 0.40 / 1.13 | Players with ≥15 round-robin games |
| Stars: top-20 FG% · TS% · TS% sd | observed | real 48.6 · 61.0 · 3.58 | 49.9 · 62.4 · 3.82 | TS% sd over players at ≥8 FGA a game |
| Player FG% sd (≥300 FGA) | observed | real 6.04 | 2.86 | Watch-only: the gap is shot location, which four shot types cannot show (`gametime-9up`). Do not chase it with the make contest |

### Sources for the foul and minutes rows

All are league averages per team per game, not pace-adjusted. Every team plays 82 games, so
the league average and the per-team mean are the same number.

- **Foul-outs, players at 4 / 5 / 6 fouls, minutes: counted from ESPN box scores**, every
  2025-26 regular-season game (1,231, the in-season tournament final included). Same
  definitions as the harness: a player who appeared and finished with exactly 4, exactly 5,
  or 6 fouls; minutes slot 1 is the biggest-minutes player in each team-game. 261 foul-outs.
  Real minutes include overtime.
- **Substitutions and stint length: counted from ESPN play-by-play**, every completed
  2025-26 regular-season game (2025-10-21 to 2026-04-12; the three All-Star games excluded,
  the Cup final included). A `Substitution` play names the player entering, then the one
  leaving. Rebuilding each team's five from those plays reproduces box-score minutes within
  one minute for every player-game. 31.08 subs per team-game (sd 6.46), 4.77 of them at a
  period's opening clock; mean stint 6.91 min with lineups carried across periods
  (starters 7.47, bench 5.73). In the last 4.8 minutes of regulation teams sub 1.15× their
  rate over the rest of the game. Subs at the same game clock form one sub moment: 20.9 per
  team-game, and 57% of subs come in moments of two or more (53% within periods).
- **Reversals: counted from the same ESPN play-by-play.** A team's `Substitution` of A for B
  followed by B for A within 60 s of game clock: 0.052 per team-minute in the last ~5
  minutes against 0.008 elsewhere.
- **Technicals and flagrants are a soft source: two providers agree, neither is a full
  verified season.** ESPN 2025-26 season data gives 0.31–0.33 and 0.10; CBS Sports' player
  fouls table for 2026-27 through 2026-11-15 (about 13 games per team) gives 0.32–0.34 and
  0.11–0.12. Technicals are those assessed to players. Re-read the CBS table on a full season
  before treating either as firm.
- **Do not use ESPN's season-summary `disqualifications` field.** It reads 79 for 2025-26
  against 261 counted from box scores.
- **A sourced ballpark is still a ballpark.** Promoting one to a `TARGET` commits the engine
  to being tuned toward it and is a separate decision.

### Sources for the turnover rows

- **Counted from the same ESPN play-by-play** as the substitution rows, by play type: 35,699
  turnovers, 14.5 per team-game; steals read from the turnover play's text, 8.41 per
  team-game. The double-dribble share is ESPN's `Double Dribble` type only (95), not
  `Disc Dribble` (49).

### Sources for the parity rows

- **Team-strength spread, final margins and the factor spreads: ESPN scoreboard finals**,
  every 2025-26 regular-season game (1,231; the Cup final in, All-Star out). Raw sd of team
  net rating 6.11 (OKC +11.1, WSH −12.0); true sd 5.87 = raw variance minus the within-team
  game variance ÷ 82. Mean |final margin| 13.27, median 11, sd 16.40; ≤5 24.5%, ≥20 22.8%.
  The factor spreads are the sd over 30 teams of team-minus-opponent FG% (2.37 pp), FGA per
  game (2.41) and FTA per 100 FGA (3.24), from the same games' team stat lines.
- **Late steps: ESPN play-by-play, the same games**: the last 4:48 of the fourth quarter
  plus all overtime, time-weighted. 31.5% of that time the score is within 5, 50.7% within
  10.
- **Stars: ESPN season stats by athlete**, players with ≥40 games: top 33.5 ppg, top-10
  28.7, 0.50 per team at 25+ and 1.33 at 20+; top-20 scorers 48.6% FG and 61.0% TS. TS% sd
  3.58 at ≥8 FGA a game; FG% sd 6.04 at ≥300 FGA.

## Reading a number

A number that moves is not automatically an engine change. Before tuning, ask: **did the
engine change, did the measurement change, or is a clamp holding it?** All three have
happened here. Compare raw to raw across an instrument change; never compare a corrected
number to an uncorrected one.

The bar for the table is not "every row green". Every row is either a `TARGET` with a named
source and season, or is `observed` / `ballpark` and says so.

---

## Team-strength spread

The harness's *Parity* section plays an engine-only round robin of its 34 teams (561 games
a seed, each pair once, no database) and a ±2 all-skills ladder. The main schedule cannot
measure a spread: its teams play their two neighbors only.

- **True sd = √(var of team mean margins − mean within-team game variance ÷ 33).** The raw
  sd is printed beside it; compare true to true.
- **The lever is the contest sensitivities as a group** (`SimConfig`, statics), not any
  base: the bases move the league averages, the sensitivities move how far apart teams sit.
  Any change to a sensitivity needs a re-landing pass of the bases in the same change,
  because the bases absorb the skill lift of who plays.
- **Land the team spread, not the factor spreads.** The engine's FG%, FGA and FTr
  differentials add coherently; landing each on real overshoots the team spread.
- **The late close share is capped by game noise**, not by the slope: with every contest
  sensitivity at zero it reaches only 26% / 47% within 5 / 10. The residual game sd (~17
  against a real ~14) is open as `gametime-iqs`.
- **The ladder and the star lines are observed.** The ladder has no real counterpart in
  skill units; its ~4.2 is what the sourced spread implies, so a ladder that drifts with
  the spread on target says the roster's skill spread moved, not the engine.
- **Per-player FG% spread runs narrow (2.9 against 6.0)** because four shot types cannot
  show a big man's shot location. Not a make-contest problem (`gametime-9up`).

## 2P%

- **The bases do not pass through one-for-one.** Measured pass-through of weighted-base
  movement into realized 2P% is **0.89**, and the wedge grows with the level. Aim above the
  target and size each step from the measured pass-through, not a flat offset.
- **Keep the ordering** drive > post > perimeter, mirroring rim > post-up > mid-range. A
  uniform bump is right in aggregate and wrong in composition.
- **Read the split off the harness's `FG% by shot type` block** before re-shaping it. It
  sits at drive 60.8% · post 54.7% · perimeter 43.7% · three 36.1% (5 seeds). The rows carry
  **no targets**: the engine's shot types are not real shot zones, and no per-zone figure is
  sourced.

## Non-shooting-foul share

`sim.non-shooting-foul-share` is the value that lands FTA on target. It divides only the
**pre-shot defensive foul gate** (`SHOOTING_FOUL` vs. `NON_SHOOTING_FOUL`), not all personal
fouls: `AND_ONE`, `OFFENSIVE_FOUL` and `REBOUNDING_FOUL_*` sit on separate branches.

- **Checked against two historical NBA ballparks (soft source, not a target):**
  - **~50% of personal fouls are shooting fouls.** On the 5-seed `baseline` run (`19.00`
    personal fouls = `19.37` foul events minus `0.37` technicals), `SHOOTING_FOUL` (`7.88`)
    + `AND_ONE` (`1.59`) is **`9.48` (`49.9%` of personal fouls)**, or **`41.5%`** on
    `SHOOTING_FOUL` alone. Inside the pre-shot gate `SHOOTING_FOUL` is `57.9%` (`7.88` vs.
    `5.72` `NON_SHOOTING_FOUL`); charges (`1.27`) and rebounding fouls (`2.39`) dilute it to
    the ~50% personal-foul share.
  - **~9%–10% of FGA result in a shooting foul.** Against `89.46` FGA (5 seeds),
    stopped-shot `SHOOTING_FOUL`s are **`8.8%` of FGA** (`7.88 / 89.46`), and all shooting
    fouls (`SHOOTING_FOUL + AND_ONE`) are **`10.6%` of FGA** (`9.48 / 89.46`, or **`9.7%`**
    of `FGA + SHOOTING_FOUL`).
- **Priced by the penalty rate, not the foul rate alone.** A non-shooting foul awards 2
  bonus FTs inside the penalty and none outside it. Any pass that moves the foul rate must
  re-check FTA rather than assume this value still lands it. It and `base-no-basket-foul`
  are a pair, not independent levers.
- **Tune against the FTA line, never against points.** The response is linear, about
  **−20.46 FTA per unit of share**.
- **The two FT sources move in opposite directions.** Lowering the share converts fouls to
  `SHOOTING_FOUL` (always FTs) and removes the non-shooting fouls that drew bonus FTs. Read
  the SHOOTING / BONUS split before deciding the lever is weak.
- **It does not move FGA.** Both foul branches return before an attempt is charged.

## Rebound pool

`sim.base-offensive-rebound` reaches **one of three slices** feeding the off/def rebound
rows:

| Slice | Offensive share | Set by |
|---|---|---|
| Ordinary board off a missed FG | 0.262 (real 0.259) | `sim.base-offensive-rebound`'s logistic contest, the only knob |
| A blocked shot recovered in bounds | 0.400 | the flat `sim.block-*` weights; not a contest, the side is drawn before any rebounder exists |
| A missed last free throw | ~0.17 | the same contest at `baseOffensiveRebound() × FREE_THROW_REBOUND_LEAN`, a `public static final` rule |

| | Offensive | Defensive | Pool |
|---|---|---|---|
| Engine | 11.93 | 31.72 | 43.65 |
| Real | 11.30 | 32.40 | 43.70 |

- **Both rebound rows are reported residuals. Do not re-open them with
  `base-offensive-rebound`**: it would distort a contest whose realized 0.262 is already
  right, to compensate for two slices it does not touch.
- **Do not re-weight the four `sim.block-*` values to chase the split.** They model where a
  swatted ball goes and are calibrated against the block rate.
- **The pool moves with FG%.** A shooting fix removes misses and shrinks it. Re-read it
  before touching the rebound knob.
- **Every actual rebound has an owner.** A "team rebound" is a possession change with no
  rebound (the `OUT_OF_BOUNDS_*` outcomes), never a bucket for unattributed rebounds.
- **A possession can end with no rebound and be correct.** The rebounding foul takes about
  2.34 per team-game off the top of the rebound phase.
- **After an offensive board** the rebounder carries `sim.offensive-rebounder-shot-weight`
  on the next shooter draw. The constant is the multiplier; the realized share of
  "rebounder is the next shooter" (35.4%) is measured and reported, **never back-solved
  into the constant**. The real figure is about 45–55% of immediate second-chance
  attempts; raising the multiplier waits on a sourced figure.

## Foul-outs

Judge by the **4/5/6 distribution**, not the headline count.

- The real figure is 0.106 and the engine sits at about 1.4 times it, the accepted landing.
  **It moves with the skill slope**, at an unchanged foul total (a steeper slope roughly
  doubles it); the contest responsible is not traced.
- **A player benched for fouls sits until the next period** except in the closing window.
  Any earlier return raises foul-outs; see `engine-traps.md`.
- **The lever is `sim.foul-trouble-keep-probabilities`**, indexed by a defender's foul
  count: the chance he wears a foul he was drawn for. Otherwise a teammate on the floor is
  charged. It moves who wears a foul, never whether it happens.
- **A steeper curve trades foul-outs for players at 4.** Measured on the steep slope: keeping
  `0.50 / 0.25` at 4 / 5 fouls took foul-outs 0.28 → 0.15 but put 1.31 players on 4.
- **The 5-foul row did not respond to the curve** (near 0.58 on every setting, on the steep
  slope); the flattened slope took it to 0.55.
- **Too many players reach 4 fouls at all**: about 1.8 against a real 1.55. No lever is
  known for this, and the handoff adds slightly to it.
- **Re-check FTA after moving the curve.** Fewer foul-outs lift fouls and FTA by about 0.3
  each. Re-land FTA on `sim.non-shooting-foul-share`.
- **Do not re-tune the sit curve.** It was measured saturated, and it is now rolled once per
  new foul: the curve says how often a foul benches him, the hold says for how long.
- **Do not trim the foul rate to reduce foul-outs.** It breaks FTA and points, which are
  sourced.
- **Spreading fouls evenly across the five does not reduce foul-outs.** See
  `engine-traps.md`.

## Technicals

A `ballpark`. `SimConfig.TECHNICAL_FOULS_PER_TEAM_GAME` is set directly from the real-world
figure, so the harness line checks that the constant is wired right; it is not a
calibration objective.

- **Judge at 5 seeds only.** One seed (102 games) is ~71 events, relative sd 11.8%; five
  seeds is ~357 events, sd 5.3%.
- **The landing sits a few percent above the constant by design.** The constant's divisor
  is the nominal possession count while the real one is pace-scaled. Do not back-solve it.
- **The per-check probability is ~0.00175.** Both rotations advance every possession, so a
  team is checked ~200 times per game. `PROB_FLOOR` is more than 10× that rate, which is why
  this rate uses the floor-free clamp.

## Flagrants

A `ballpark`, configured from a real-world figure rather than tuned toward one. The soft
source puts the real rate below the engine's. The gap is accepted.

- **5 seeds is a hard floor and the reading is still coarse**: ~33 events at 102 games,
  relative sd 17.4%.
- **Its divisor is a measured personal-foul rate** (`PERSONAL_FOULS_PER_TEAM_GAME`), so any
  pass that moves the foul rate, including one that only changed the shot mix, must
  re-measure it. Left stale the row reads low (74% of target once) and no test fails.
- `Fouls / team / game` does not include flagrants, so the two lines are not additive.

## Turnovers

`TurnoverResolver.isTurnover` delegates to `SimConfig.turnoverProbability`, which clamps
through `clampRareProbability` (`[0.0, PROB_CEILING]`, bypassing `PROB_FLOOR = 0.02`).

- **Linear slope is ~+1.12 turnovers per +0.01 of `sim.base-turnover` (relative elasticity
  0.94)**, and points fall ~2.3 with it (5 seeds, same-seed). The contest is
  `base + SENSITIVITY × (avgDefense − ballSecurity)/10`; on the 1–20 scale its skill term
  stays within ±0.07, so no attempt reaches either clamp and `Δbase` passes through
  one-for-one.
- **Do not move `SENSITIVITY` on `isTurnover` alone.** `isTurnover` runs *after*
  `pickShooter`, so its slope filters weak handlers (and correlated weak shooters) out
  before `ShotResolver`; changing it alone moves FG% and 3P% too. Every contest sensitivity
  moves together, with a re-landing of the bases.

## Skill population against the scale

The harness's report-only *Skill population* section measures all 23 computed skills over
the 422 seeded players, skills computed by the mappers as the engine loads them. Figures
are the 5-seed mean (1000–5000), `baseline`; the minutes-weighted means move ≤0.03 between
seeds.

- **The generator is centred.** Every roster mean is within ±0.5 of 10 (widest
  `offBallMovement` 10.48, `rimProtection` 9.75, `foulProne` 9.63). `foulProne` is also
  the only narrow one: sd 1.2, range 6.5–12.8, against ~3.5 and ~1–19 for the rest.
- **Who plays is not.** Weighted by minutes, every skill except `foulProne` sits **+0.7 to
  +1.6** above 10, because better players play more. By the ±1.0 rule that is
  **systemic**: `acumen` 11.31, `individualDefense` 11.56, `stealing` 11.43, `freeThrows`
  11.14, `teamDefense` 11.09, `passing` 11.03 every seed; `offenseRebound` (11.01) and
  `teamOffense` (11.00) sit on the line and flip by seed. `clutch`, `offBallMovement` and
  `transition` also flag, but the engine never reads them, so they have no effect.
- **A uniform lift cancels in a contest.** Most skills reach the engine as offense minus
  defense, so only the gap between the two sides lands in the base. What each constant
  absorbs, from on-floor means at full energy, before coach and shot-type multipliers:

| Constant | Gap the formula sees | Gap | Effect |
|---|---|---|---|
| `base-assist` | `passing − 10` | +1.03 | **+3.1 pp** |
| `ft-base` | `freeThrows − 10` | +1.14 | +2.3 pp on-floor; **+3.6 pp per attempt** |
| `base-post` | `post − individualDefense` | −0.75 | −0.5 pp |
| `base-turnover` | `(stealing+indDef)/2 − ballSecurity` | +1.00 | +0.4 pp |
| `base-perimeter` | `perimeter − (indDef+shotContest)/2` | −0.34 | −0.2 pp |
| `base-drive`, `base-no-basket-foul` | | +0.20, +0.36 | +0.1 pp each |
| everything else | blocks, three, off rebound, and-1, rebound foul, chemistry | | under ±0.05 pp or ×1.001 |

- **Only the two uncontested sensitivities still absorb much.** Assist and FT have no
  opponent and kept their slopes; every contest's slope is small enough that the
  minutes-weighted lift barely reaches its base. The shot shares (×1.04 each) are
  renormalized, so only their spread matters.
- **On-floor is a lower bound. The real absorption is per attempt.** The shooter, the
  fouled player and the defender are drawn by skill weight, so whoever is in a contest is
  better than the on-floor mean. FT is the one row with an independent check: free throws
  are shot by players averaging **11.8 `freeThrows`**, which predicts +3.6 pp. `ft-base`
  0.739 + 3.6 = 77.5%, against a realized 77.8%. Who gets fouled follows the foul contest's
  slope, so this per-attempt mean moves whenever that slope does.
- **Do not read a `base-*` constant as the league rate.** A generator pass would not remove
  this lift: the roster is already centred, and the lift comes from rotation and shot
  selection, not from how players are made. Re-run this section after any player-generation
  or skill-formula change; every constant in the table moves with it.

---

See also: [game-events.md](game-events.md), the event vocabulary these numbers are counted
from.
