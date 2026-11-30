# Engine traps & findings

**Written for whoever is about to change the engine — in practice a Claude session.**
Not an introduction to the engine; read [possession-flow.puml](possession-flow.puml) for
that. **Every line exists to stop a specific expensive mistake.**

**Read this before touching the simulation engine.** One line per fact that no source
file holds: the traps, the measured elasticities and saturation results, the wrong-way
levers, the "do not reach for this knob" refusals, and a knob → `#NNN` index. ⚠ **Current
values and current landings are deliberately NOT copied here** — read
`application-baseline.properties` / `SimConfig` for values and `calibration.md` for
landings, where they cannot go stale.

Each line points at its `#NNN` entry in [decisions.md](decisions.md) — that file is the
**archive** the ~1,700 `#NNN` citations in the Java and docs resolve into. You should
rarely need to open it; read this instead, and follow a pointer only when you need the
full reasoning behind one decision.

⚠ **These findings are load-bearing.** They are what later phases actually reach for, and
several were discovered only by a phase measuring something an earlier phase asserted.
Where two records disagree, the newer `#NNN` wins and the line below says so.

---

## The findings


### ⚠ Wrong-way levers and inert knobs — reach for these and you get the opposite

- **⚠ `base-no-basket-foul` (ex-`BASE_FOUL`): the wrong-way finding is SUPERSEDED — the
  sign FLIPPED, and the engine's own comments still disagree about it.**
  **#028 E (§3.10, 2026-07)** measured 0.15 → 0.138 moving points *up* 115.6 → 116.1 —
  a shooting foul ENDS a possession for ~1.5 expected FT points, worth less than the live
  shot it replaces — and #030/#031 re-flagged it as "do not reach for it".
  **#036 C (§3.16, 2026-08) then DISPROVED it at the current configuration**: 0.15 → 0.11
  over 3 seeds *lowered* points 118.3 → 117.1 (and FTA 34.0 → 29.1), because #028 was
  measured **pre-§3.12**, before perimeter and three shots could draw fouls.
  ✅ **RESOLVED 2026-09 by direct measurement** (gate step 3). This entry previously
  said the properties file "matches #036" while `SimConfig.java` alone was stale. That
  was wrong: **all three sites stated #028's superseded direction.** Swept at seed 1000,
  one variable, nothing else changed:
  | `base-no-basket-foul` | Points | FGA | FTA | Fouls |
  |---|---|---|---|---|
  | 0.140 | 114.7 | 91.0 | 20.9 | 17.94 |
  | **0.178 (baseline)** | **114.8** | **89.3** | **23.8** | **19.33** |
  | 0.210 | 115.6 | 87.6 | 26.7 | 20.74 |
  **Raising it RAISES points, monotonically** — #036's sign confirmed, #028 dead. All
  three comments were corrected to match.
  ⚠ **It is NOT a points lever, and that is the operative fact** — points move **+0.9
  across a 50% swing** while FTA moves **+5.8** and FGA **−3.4**. Nearly inert on points,
  strong on FGA/FTA/fouls, which are over-determined through it (~1.4 FGA per foul).
  **Tune it against FGA, never against points.**
- **Blocks are floor-free, and the four `base-block-*` have an elasticity of ~0.55, not
  ~1.0.** Taking `blockProbability` off `PROB_FLOOR` cost **0.68 blocks** (4.42 → 3.74,
  5-seed means), so the floor had been propping up every weak-blocker matchup, not only
  threes. Scaling all four bases ×1.25 moved blocks ×1.13; ×1.5 landed 4.81. The contest
  term drives the rate, and a mismatch now clamps to zero. *(Before #046 `base-block-three`
  sat at 0.005 under the 0.02 floor and was inert.)* → **#046**
- **The flattened block contest moved blocks from threes to the rim at the same total.**
  At #055's landing a three is blocked 1.0% of the time (2.8% before) and a drive 11.1%
  (9.2%); post 9.9% (7.8%) · perimeter 4.3% (5.0%) (5 seeds 1000–5000, the harness's
  `FG% by shot type` block).
  On the old steep contest the skill term, not the base, set the three rate. → **#055**
- **`base-turnover` is off `PROB_FLOOR`; its linear slope is ~+1.12 turnovers per +0.01 of
  base (relative elasticity 0.94; points −2.3).** Measured at #055's landing, 5 seeds
  same-seed. At `SENSITIVITY` 0.0365 the skill term stays within ±0.07 on the 1–20 scale, so
  no attempt clamps and the base passes through one-for-one (at the old 0.5 a quarter of
  starters clamped at 0.0: elasticity 0.35). → **#048 · #055**
- **⚠ Do not move `SENSITIVITY` on `isTurnover` alone.** `isTurnover` runs *after*
  `pickShooter`, so its slope filters weak handlers (whose shooting skills correlate via
  `handle`/`intelligence`/`composure`) out before `ShotResolver`: at the old 0.5, testing
  `0.15` on turnovers alone pulled `FG%` down 1.2 and `3P%` down 1.3. #055 moved it with
  every other contest and re-landed shooting in the same pass. → **#042 D4 · #055**
- **`PROB_FLOOR` floors any deliberately-rare carve, making the knob one-directional.**
  First hit in §3.10: halving `REBOUND_FOUL_BASE` 0.030 → 0.015 **silently did nothing**
  (points moved 0.1). Fixed by `rareEventProbability` (#028), reused by design in #029,
  and taken again in a new shape by #030 (`FOUL_MULT_THREE` targets *exactly* 2% — on the
  floor — so a `0.0` multiplier would have floored back up, destroying A1's off-switch).
  → **#028 impl note · #030 unplanned fix 1 · #032 H**
- **`BLOCK_SENSITIVITY` exists because one shared sensitivity is wrong for rare events.**
  At the old global 0.5 a rim protector (14) vs an average finisher (10) blocked ~23% of
  shots (elite NBA ~5–6%): on a thin base the *contest term* drives the rate. #055 scaled
  every sensitivity together, so the ratio between them still holds. → **#025 impl note ·
  #055**
- **`SHOT_MIX_SENSITIVITY` is invisible in the aggregates by construction.** The shares are
  normalized, so raising or lowering it moves *who* takes which shot, never the league mix.
  The only honest check is per player: a high-`longRange` specialist should visibly
  out-shoot a low-`longRange` big without either reaching a degenerate share. → **#040 C**

### ⚠ Emergent drifts — the configured number is not the observed one

- **The rebounding-foul split is configured 75/25 but OBSERVES 78/22.** Defensive fouls
  compound: each retained possession generates another miss and another roll. Left
  emergent — **do not back-solve the weights** unless a consumer needs the observed split
  to hit a target. → **#028**
- **Turnovers rose 13.5 → 14.2 in §3.10 and it was CORRECT.** Not drift: more glass
  scrambles → more possessions → more fatigue → worse `ballSecurity`, via `isTurnover`'s
  `fatigueFactor()` dependency. A real §3.5 emergent effect, and it moved *toward* the
  ~14 target. → **#028**
- **A player tips off at a FULL TANK, which contradicts #023 B's own wording.** The entry
  says energy is "derived from" endurance/energy at construction; as built every player
  starts at `MAX_ENERGY`, and the two attributes act per-possession instead (`endurance`
  slows drain, `energy` speeds recovery). Deliberate, user-approved — recorded so code and
  decision do not silently disagree. **`fatigueFactor(MAX_ENERGY) == ×1.0` must mean "full
  tank" for everyone**, which a per-player max would break. → **#023 impl note**
- **About 20% of substitutions break position, and it is NOT a roster gap.** Every
  cross-group swap is a fallback: nobody in the pool shared a group. The pool is small
  because few bench players are rested to the re-entry threshold at once; only VAN lacks a
  guard in its first four. Widening the pool would be the coach's call, not a fix. **And
  the floor's mix barely moves** (no guard on the floor 1.3% → 1.1%): the rule changes who
  comes in, not what the five hold. → **#052 D/H**
- **How many fatigue checks fall in the closing window depends on how the interval lines
  up with the period**, not on the interval's size. The window is Q4's last 20 steps at
  neutral pace; a game-wide count at 8 checks there twice (late sub moments 0.86× the
  game's rate), at 7 three times (1.10×). ⚠ Changing the interval, or pace, re-prices the
  late rate; re-measure the late ratio, don't assume it. → **#053 A/G**
- **An and-1 that turns FLAGRANT produces THREE scoring channels on one possession** —
  basket counts, 2 FTs awarded, offense keeps the ball. Nothing else in the engine does
  this; **it looks exactly like a double-count bug in a play-by-play and is not one.**
  The flagrant's 2 FTs *replace* the and-1's 1. #029 B's "never forks the possession" is
  superseded for this case only. → **#029 follow-up · #034 C**
- **The `shot-share-*` keys are shares of DRAWS, not of charged attempts.** A stopped shot
  charges no FGA, and a three is stopped far less often than a drive, so a three draw
  converts to a charged attempt more often. The three *draw* share must sit **below** the
  target share of attempts: setting the keys to the target percentages does not return
  them. Tune against the measured 3PA line at 5 seeds. → **#040 E**

### ⚠ Saturated levers — more of the input moves nothing

- **⚠ Measured under the per-possession roll, which #051 replaced** (one roll per new foul,
  held through the period); not re-measured since. Still do not reach for the curve.
  **The foul-trouble sit curve is SATURATED.** Raising it to `{0.25,0.75,0.95}` gives
  0.407 foul-outs and `{0.40,0.90,0.98}` gives 0.382 — **~60% more substitutions move
  the number by nothing**. The binding constraint is that an earned return sends the
  player back into the same over-dispersed defender draw that gave him the fouls;
  benching harder returns him *sooner*. **Do not simply raise the sit curve.**
  → **#031 impl note + follow-up** *(#047: the defender draw is not the cause — see the next line.)*
- **The re-entry threshold ALONE barely moves the sub count**: 90 took subs 87.5 → 81.3,
  because at the old drain a player tires about 4 minutes into every stint. Slower tiring
  is what lengthens stints; the threshold only stops the early return. → **#051 B**
- **Any earlier return from a foul-trouble sit raises foul-outs.** Holding to the next
  period: 0.21 · plus the closing window: 0.27 · a 12-step Q4/OT hold: 0.28 · no hold: 0.34
  (10 seeds). A returning player brings his fouls back into the same defender draw.
  → **#051 E/F**
- **Spreading fouls evenly across the five barely moves foul-outs.** Redrawing 75% of
  shooting-site fouls across the five by `foulProne` took foul-outs 0.38 → 0.32 and left the
  4 and 5 rows where they were. Fouls handed out purely by minutes played still give about
  0.26 foul-outs (a Poisson estimate, not a harness run). **Concentration is not the cause.**
  → **#047**
- **The 5-foul row ignores `foul-trouble-keep-probabilities`.** It reads 0.57–0.59 on every
  curve from `0.80/0.60` to `0.50/0.25`. Only the 4 and 6 rows respond, in opposite
  directions. → **#047**
- **⚠ SUPERSEDED by #051: the margin no longer exists** (the hold replaced it). Kept as history.
  **`FOUL_TROUBLE_FRESHNESS_MARGIN`: a LARGER margin makes foul-outs WORSE.** Sweep:
  12 → 0.53 (vetoed ~69% of fired rolls), 8 → 0.46, 4 → 0.51, 2 → 0.40, **1 → 0.377**,
  0 → 0.40. Both ends bad. **1.0 is optimal and sits BELOW one possession's drain (2.6)** —
  the anti-oscillation guarantee comes from the margin *plus* a returning player entering
  at a full tank, not from the constant being large. → **#031 divergence**
- **§3.12's per-shot-type foul multipliers are worth ~0.3 points across their ENTIRE
  defensible range** (swept 0.25/0.30/0.35). `PERIMETER` was therefore set on **realism,
  not points**. A supposedly-free re-centering lever that is nearly weightless.
  → **#030 impl note (3) + Recalibration E**
- **`REBOUND_FOUL_BASE` alone cannot absorb §3.10's lift** — ~1 point across its useful
  range. → **#028 E**

### ⚠ Over-determined / coupled pairs — one knob, two rows

- **FGA and Fouls move through ONE knob.** `non-shooting-foul-share` re-partitions an
  already-charged foul; `base-no-basket-foul` moves the foul rate and pulls FGA with it.
  Three consecutive phases saw the same shape: nudging `base-no-basket-foul` fixed FGA
  *and* pulled Fouls toward target as a free side effect. → **#042 · #043 · #044**
- **⚠ #042's headline: Decision B's FTA/FGA coupling DOES NOT EXIST.** B claimed
  `non-shooting-foul-share` "raises FTA and lowers FGA in the same motion" at ≈ −0.62 FGA
  per 0.05. **Measured ≈ +0.03 — FGA does not move at all.** In `PossessionEngine`'s foul
  block *both* branches `return` before `recordFieldGoalAttempt()`, so neither charges an
  FGA and re-partitioning between them cannot touch it. **A modelling error, not the
  engine, instrument or a clamp.** Consequence: **FGA has no lever and ends a residual**,
  and the points surplus is entirely two-point volume. → **#042 D1**
- **The §3.16 share is coupled to the bonus rate.** The charge fix moves the penalty rate
  that *prices* the re-partition, so the two steps are not independent — anything moving
  the penalty rate re-prices `non-shooting-foul-share`. → **#039 impl note + follow-up**
- **⚠ SUPERSEDED by #051 (margin removed); the energy rates now couple to the re-entry
  threshold instead** — the return wait is `(threshold − energy) ÷ recovery`.
  **`FOUL_TROUBLE_FRESHNESS_MARGIN` couples foul trouble to the §3.5 energy constants.**
  Retuning `ENERGY_DRAIN_/RECOVERY_PER_POSSESSION` silently retunes both the return timing
  *and* how often the soft rule can fire. Keep them together in a profile. → **#031 follow-up**
- **`fatigue-check-interval` and `base-sub-energy-threshold` move together.** A longer
  interval alone starves subs (8 at the old threshold of 62: 26.5 subs against 31.1); the
  threshold buys them back and then trades subs against stints. ⚠ **The one pool per check
  is not a guard today**: rebuilding it between swaps gave identical games (2 seeds),
  because a tired player (below 68 × at most 1.2 = 81.6) is never rested to the 95 re-entry
  line. Raise a sub threshold past `sub-reentry-energy-threshold` and a player pulled at a
  check could come straight back in a rebuilt pool. → **#053 A/B/C**
- **`PERSONAL_FOULS_PER_TEAM_GAME` is an EMERGENT, shot-mix-derived divisor**, not a
  constant. 19.0 → 20.15 (#039) → **17.82** (#040, −11.5%, the largest drift — §3.17 touched
  no foul constant at all) → 18.52 (#042) → **19.08** (#043) → measured 19.015 and
  **deliberately left** (#044, a −0.34% drift the flagrants row cannot resolve).
  ⚠ **Re-measure it after any foul-rate or shot-mix move.** The drift is visible in the
  flagrants row *before* you look: at 17.82/20.15 flagrants ran 74% of ballpark.
  → **#034 G · #039 · #040 · #042 · #043 · #044**
- **The `foul-mult-*` table lands TWICE on an and-1, so it is non-linear there.** One table
  drives both foul rolls, and an and-1 must first survive the stopped-shot roll, so halving
  `foul-mult-three` more than halves the three's and-1 rate. ⚠ Do not add a second, and-1
  table to "fix" this: it would double-count a rarity the independent rolls already give.
  → **#030 B**

- **⚠ The harness is NOT "five identical skill-10 players"** — a premise several design
  passes rested on, and it is false. The seeded league has **422 distinct attribute rows**
  and every skill is computed from them at load. The five on the floor differ; an offensive
  rebounder is drawn by `offenseRebound` and so is usually a big, **and a big's own shot mix
  is interior**. Any reasoning that assumes an average, undifferentiated lineup is wrong at
  the start. → **#044**

### ⚠ Instruments that lie — fixing one moves the numbers

- **A literal in the harness silently shadowed the profile's biggest lever.**
  `CalibrationHarness` passed its own `25` to `simulate()`, so
  `sim.default-possessions-per-period` **never reached the engine on a harness run**.
  Baseline was unaffected (same value) so nothing failed — the first `nineties` run came
  back **+0.7 points on a profile that had cut pace to 21**. Caught only by the effective-
  config dump. **A caller passing its own copy of a profilable value is invisible to the
  properties file.** → **#035 impl note**
- **⚠ `Out of bounds` jumped 3.1 → 4.12 and the RATE did not change** — the block-OOB
  slices and the FT board's OOB carve began *emitting* events they had previously resolved
  silently. The instrument became complete; the engine did not move. **This is why
  `oob-total-weight` must not be tuned against that row.** → **#043**
- **⚠ Compare raw-to-raw across an instrument change.** §3.17's `Stopped shots / team` reads
  12.43 post vs 7.65 pre and *looks* doubled; like-for-like on raw visible it **FELL**,
  7.39 → 6.24. → **#040**
- **§3.16 silently broke a harness instrument**: `flushStoppedShot` classifies a stopped
  shot by its free-throw run (3 FTs ⇒ a THREE), a faithful proxy only while every stopped
  shot awarded FTs — which `COMMON_FOUL` ended. → **#039 follow-up**
- **The harness's `Fouls / team / game` counts technicals too**, so §3.13's 19.0 and
  §3.14a's ~19.4 are **not like-for-like**. → **#032**
- **The harness computes its own per-team-period foul tally**, independent of
  `GameData.isInBonus` — so the bonus exclusion had to be applied **twice** or the
  instrument would disagree with the engine in the direction of the change it measures.
  → **#032**
- **A latent points-reconciliation bug in `PossessionEngineTest`, twice.** The helper
  buckets event points by `offTeamId`, wrong for a free throw shot by the team that did
  *not* commit the foul. The engine was always right (`awardFreeThrows` takes an explicit
  `shootingTeamId`); the helper could not tell. Latent since §3.10, exposed by §3.12's RNG
  shift, then again by §3.14b's — fixed the second time by generalizing to the actual rule
  ("the FTs score for whoever did NOT commit the foul"). → **#030 unplanned fix 2 · #034 (4)**
- **The harness reads FT source straight off the `FreeThrowSource` suffix**, so a new
  free-throw award site needs its **own** enum value. Reusing one silently inflates a real
  source's share on the instrument that phase is judged by; an untagged outcome lands in
  `UNKNOWN`. → **#029 D**
- **Definition-of-done figures are 5-SEED MEANS, not what one seed prints.** Before/after
  **on the same seed** is the check that means something. → **#041**
- **⚠ A new RNG draw reshuffles every seeded game, and the reshuffle alone moves the 10-seed
  means**: §3.28's 4th rotation draw, taken and never read, moved points 115.7 → 114.7,
  FG% −0.28, 3P% −0.52 and foul-outs +0.03. Different games, not a mechanic. Judge a
  mechanic that adds a draw against a **draw-only control** (the draw in, nothing reading
  it), never against the old base. → **#054 F**
- **⚠ The close-game share caps any margin-gated rule.** On §3.28's steep skill slope only
  ~16.5% of a team's closing-window defensive steps were within 10 points, and the defensive
  swap landed ~1/6 of real reversals. #055's flattening took late steps within 10 to 43% and
  reversals to ~half of real, with the swap untouched; the rest is game noise (below). Do
  not raise the swap's chance toward it. → **#054 I · #055 H**
- **⚠ Game noise caps the close-game share, whatever the skill slope.** With every contest
  sensitivity at zero, only 26% / 47% of closing-window steps are within 5 / 10 points
  (real 31.5% / 50.7%): the engine's per-game noise (residual margin sd ~17) runs above
  real (~14). Flattening the slope cannot close that last gap; do not re-tune a sensitivity
  toward it. → **#055 H**
- **The harness's main schedule cannot measure a team spread**: its 34 teams play their two
  neighbors only. Team strength is read from a separate round robin. → **#055 F**

### ⚠ Refusals — measured, and deliberately NOT done

- **#040 N — there is no migration.** §3.17 is properties-only.
- **#042 A — no population shift could close the 3PA gap.** The cause is CONFIRMED as the
  weight formula's 5-skill/4-type collapse, not the player population. → **#040**
- **`base-three` must NOT move.** 3P% is 35.8 vs a sourced 36.0 and **held across a 1.9×
  volume change** — the whole remaining FG% gap is 2P%. → **#040 F follow-up**
- **#051's 3P% rise (~+0.5) is WHO is on the floor, not tiredness**: on-floor energy fell
  slightly (79.2 → 78.1) while 3P% rose, and each half of the change alone (slower tiring
  plus the threshold; the per-foul hold) raised it 0.4–0.6. An accepted gap; do not chase
  it with `base-three` or any other knob. → **#051 K**
- **`base-offensive-rebound` was NOT moved (user call), and #043 H is INVERTED.** H
  predicted the contest runs hot (0.378) and DefReb would overshoot; measured **0.2614**,
  slightly cold, and landing DefReb would *undershoot* by −5.2. **The binding constraint is
  the POOL, not the split** — the split (0.264 vs a real 0.259) is already correct. Both
  rows left as **reported residuals**. ⚠ The real finding: the engine generates the right
  number of misses (~49.9 vs ~49.2) but only 38.3 become a rebound — **~11.6 leak per
  team-game against reality's ~5.5**, from blocked shots and OOB. Mechanic, not rate.
  → **#042 D3 · #043**
- **`FREE_THROW_REBOUND_LEAN` is set once and NOT iterated.** It was set from the real
  ~0.19 offensive share with the realized share measured, never back-solved; the logistic
  contest means the constant is not the share. Its whole plausible spread (0.14 → 0.262)
  is worth 0.32 rebounds either way, smaller than the residual it would chase. → **#043 D**
- **The foul-trouble rule's star-protection INVERSION is deliberate.** It benches the better
  player sooner (`FOUL_TROUBLE_VALUE_SENSITIVITY` is positive on purpose), while the fatigue
  rule rides him longer. Do not "fix" it. → **#031 B**
- **`pickDefender`'s over-dispersion was NOT reduced** — it is where the 2.3× foul
  concentration actually lives, but touching it would delete correct realism and silently
  move calibrated blocks/steals/contests. → **#031 follow-up (2)** *(#047 measured that
  removing the concentration would not fix foul-outs anyway.)*
- **Scaling the foul ROLL by the defender's foul count fixes foul-outs and breaks the
  totals.** A `0.50/0.25` multiplier at 4/5 fouls lands 0.11 foul-outs but costs 1.1 FTA and
  0.55 fouls and adds 0.66 FGA. The handoff was chosen because it moves who wears a foul,
  not whether it happens. ⚠ Lowering foul-outs by any means lifts fouls and FTA about 0.3:
  players who would have fouled out stay on and keep fouling. → **#047**
- **Three consecutive passes declined the shot-`BASE_*` trim** (§3.10 stopped at 113.8,
  §3.11 and §3.12 took none) — each because it cost more calibrated FG% than the points
  miss was worth. **That is evidence about the TARGET, not about the passes**, and it is
  what created `calibration.md`. The `BASE_*` rates move points and FG% the **same
  direction**, so points-too-high and FG%-too-low cannot be reconciled by that lever.
  → **#030 E · #036**
- **The "§3.14 needs real stored state" prediction is RETIRED, not deferred.** Every
  disqualification in the model is absorbing, monotonic and per-player — the shape #023 F's
  derivation was built for. Do not predict the exception again without a genuinely
  non-monotonic mechanic. → **#034 (F) · reverses #031 H · #032 F**
- **#023 F / #028 A1: a disqualification is a DERIVED predicate, never a stored flag.**
  `isFouledOut()` / `isEjectedForFlagrant()` read monotonic counters. → **#023 · #034**

### Measured elasticities and exchange rates

- **The skill slope lives entirely in the contest sensitivities.** Shifting every skill of
  one side ±2: 29.8 points a game per skill point at #055's starting config, 0.4 with all
  nine contest sensitivities at zero. Shares (one knocked out at a time): make contest 42%,
  turnovers 25%, off rebounds 9.5%, team efficiency 4%, every other ≤2%; FT, the foul draw
  and shot mix ~0. → **#055**
- **⚠ The bases absorb the skill lift, so any sensitivity change needs a re-landing pass.**
  Contest sensitivities ×0.073 with the bases unchanged: turnovers 14.8 → 7.5, 3P%
  36.0 → 33.4, FTA 23.6 → 18.2, FT% 77.5 → 74.9 (who gets fouled changes), fouls
  19.5 → 16.5, FGA 89 → 101 (10 seeds). One pass re-landed them all. → **#055 D**
- **The engine's four factors add coherently; real ones nearly don't.** Landing the team FG%
  and FGA differential spreads on real (2.33 / 2.33) overshoots the team-strength spread
  (7.1 against 5.87). Land the team spread, not the factors. → **#055 A**
- **Flattening every contest took foul-outs 0.30 → 0.15** at unchanged foul totals (19.5),
  toward a real 0.106 (players at 4 / 5 / 6 fouls 1.07 / 0.61 / 0.28 → 1.12 / 0.55 / 0.15).
  Not traced to one contest. → **#055 G**
- **Flattening the foul contest spread who gets fouled.** The FTA-weighted mean
  `freeThrows` of the players shooting fell 13.55 → 11.8, so `ft-base`'s per-attempt lift
  fell +7.2 → +3.6 pp: that, not a population change, is why `ft-base` re-landed upward.
  → **#055 D**

- **Shot-`BASE_*` exchange rate: ~0.50% FG% per 1.0 point** (§3.12's own numbers; #029's
  was 0.6%). Reaching ~112 from 117.0 would have cost ~2.5 points of FG%, landing 43.9%
  against a ~47% target — E's stop condition fired and **no trim was taken**. → **#030**
- **The 2P% wedge is MULTIPLICATIVE, not a flat offset — pass-through 0.890.** Modelling
  it flat left 2P% 0.30 short; re-sizing off the measured pass-through landed it. At the
  landing the wedge is −4.4 and **grows with the level**. → **#042 D2**
- **rebounds→FGA elasticity is well under 1.** Predicted FGA damage +1.7, measured **+0.54**:
  an extra offensive rebound does not buy a full extra attempt (the cap and the
  foul/turnover branches consume some). → **#043**
- **Steals are DERIVED from turnovers and were not tuned**: TO landed 14.50 and steals
  followed to 8.10 against a predicted 8.05. → **#042 D5 · #041**
- **The fouled-three rate is SCALE-FREE**: 2.92% → 2.93% of 3PA across a 1.9× volume
  change — measured, not argued. → **#040 G**
- **A technical's per-check probability is ~0.00175, not ~0.0035** — the roll runs ~200×
  per team-game, not 100, because `simulate()` advances **both** rotations on **every**
  possession. A divisor of 100 would have doubled technicals. → **#032 arithmetic correction**

### ⚠ Engine invariants and structural triggers

- **No second RNG, ever; new state must be deterministic given state.** Draws are
  **unconditional and fixed-point** — a conditional draw forks the stream on its own
  outcome and makes the count state-dependent (#031, #032 divergence 2, which took the
  count 1 → 3). The load-bearing assertion is that **the count does not depend on rotation
  state**, not the count itself. → **#021 A · #023 C · #031 · #032**
  The one sanctioned exception: `isFlagrant` and `isNonShootingFoul` draw **once per
  foul**, inside an already-conditional branch, so the stream forks only on the foul's own
  outcome, never on rotation state. → **#034 · #039**
- **⚠ Hoist the DECLARATION, never the call.** `pickStealer` runs inside `if (cause ==
  STOLEN)`; hoisting the *call* would consume a draw on all ten causes and move every
  number. The code carries a ⚠ comment because it is the one edit where a plausible
  simplification breaks the premise. → **#041**
- **A retention is applied in ONE place: `resolvePossession`'s loop.** Each phase returns an
  `AttemptResult`; the loop applies the cap, the counter and the putback candidate. A new
  retention path returns `AttemptResult.retain(...)` and never touches the loop. ⚠ The cap
  is ALSO passed into every resolver that draws a board — a capped miss is *drawn* as a
  defensive outcome, so moving that check to the loop would change the events and the RNG
  stream. → **#034 B · `gametime-01n`**
- **A key/field mismatch in `SimConfig` does NOT fail loudly** — it binds `null`, and the
  first symptom was **184 NPEs**, not a bind error. Key and field name are kept in step by
  hand. Conversely, A's "no initializers" rule is enforced by **javac** (a `final` field
  with an initializer is a compile error under constructor binding), not by a test.
  → **#035**
- **⚠ A YAML description that wraps onto a line starting with `- ` breaks OpenAPI codegen**
  — it parses as a block sequence and fails with a snakeyaml error pointing at the
  *previous* property. Use a `>-` block scalar for any description long enough to wrap.
  → **#041**
- **`calibration.md` is the source of truth for targets**, superseding #022 D. Update it
  **and** the `CalibrationHarness` `(target ~N)` strings in the same change. The per-phase
  landing notes here are history — **do not retro-edit them**. → **#030**

### Where a value came from — knob → `#NNN` index

⚠ **The VALUES are not repeated here, deliberately.** They live authoritatively in
`application-baseline.properties` (66 tunables) and `SimConfig` (32 statics) since **#035**
— read them there, where they cannot go stale. **This index answers the other question:
*why* is a value what it is.** Follow the number to `decisions.md`.

- **Skill sensitivities** — `SHOT_SENSITIVITY`, `SENSITIVITY`, `BLOCK_SENSITIVITY`,
  `AND_ONE_SENSITIVITY`, `REBOUND_FOUL_SENSITIVITY`, `ACUMEN_SENSITIVITY`,
  `TEAM_EFFICIENCY_SENSITIVITY` → **#055**, with the base re-landing that came with them
  (`base-turnover`, `base-three`, `ft-base`, `base-no-basket-foul`,
  `non-shooting-foul-share`, the four `base-block-*`, `and-one-base`) → **#055 D**
- **Blocks** — `base-block-drive/post/perimeter/three` → **#025**
  ⚠ floor-free, elasticity ~0.55 — see the line above. → **#046**
- **OOB** — `OOB_TOTAL_WEIGHT` and its defense/offense split, skill-independent by
  construction → **#026**
- **Turnover causes** — the cause weights (STOLEN dominant), `TO_CAUSE_SENSITIVITY`,
  leans floored → **#027**; `to-weight-double-dribble`, carved from `to-weight-travelling`
  and declared after it → **#056**; `base-turnover` (floor-free via `turnoverProbability`)
  → **#042 · #048**
- **Rebound fouls** — `REBOUND_FOUL_BASE`, its defense/offense split,
  `BONUS_FOULS_PER_PERIOD` → **#028**
- **And-1** — `AND_ONE_BASE`, `AND_ONE_SENSITIVITY`, `AND_ONE_FREE_THROWS` → **#029**
- **Foul multipliers** — `FOUL_MULT_DRIVE/POST/PERIMETER/THREE` → **#030**
- **Foul trouble** — the sit curve, `VALUE_SENSITIVITY`, `STARTER_BONUS`,
  `BENCH_DISCOUNT_PER_SLOT`, `MIN_ROSTER_FACTOR` → **#031**;
  `foul-trouble-keep-probabilities` → **#047**; `CLOSING_WINDOW_FRACTION` → **#051**
- **Sub cadence** — `energy-drain/recovery-per-possession`, `sub-reentry-energy-threshold`
  → **#051**; who comes in (position groups, no knob) → **#052**;
  `fatigue-check-interval`, `base-sub-energy-threshold` → **#053**;
  `defensive-swap-probability`, `DEFENSIVE_SWAP_MARGIN` → **#054**
- **Technicals** — `TECHNICAL_FOULS_PER_TEAM_GAME` → **#032**; **Flagrants** —
  `FLAGRANT_FOULS_PER_TEAM_GAME`, `FLAGRANT_EJECTION_LIMIT` → **#034**
- **Shot bases and mix** — `base-drive/post/perimeter` (`base-three`'s freeze was lifted
  once, by #055 D), `ft-base`, `non-shooting-foul-share`, `base-no-basket-foul`, the four
  `shot-share-*`, `SHOT_MIX_SENSITIVITY` → **#040 · #042 · #043 · #044**
- **Free-throw rebound** — `FREE_THROW_REBOUND_LEAN` → **#043**
- **Putback** — `offensive-rebounder-shot-weight`, `OFFENSIVE_REBOUNDER_ASSIST_LEAN` → **#044**
- **Rebound split** — `base-offensive-rebound`, **unchanged and deliberately so** → **#042 D3**

⚠ **For where the engine currently LANDS** — points, FG%, FGA, rebounds, the open
residuals — read `calibration.md`'s Current column, or run the harness. **A landing
snapshot is deliberately NOT kept here**: it is a copy that goes stale the moment a
constant moves, in a file that is rarely read by a human, and a stale number gets quoted
as fact.

---

