package software.daveturner.gametime.sim;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.random.RandomGenerator;

/** One team's squad and its current five (#023, #031). ⚠ onFloor() is always exactly 5. */
public class RotationState {

  private final SimConfig config;
  private final CoachModifiers modifiers;

  /** Full squad, ordered starters-first then bench by rotationOrder (stable). */
  private final List<PlayerGameState> squad;

  /** The current on-floor five (a subset of {@link #squad}; always size 5). */
  private final List<PlayerGameState> onFloor;

  /** How far down the rotationOrder bench queue fatigue subs may draw. */
  private final int rotationDepth;

  /** Swaps made since the last {@link #drainSwaps()}, in the order made (#050 E). */
  private final List<Swap> swaps = new ArrayList<>();

  /** The period of the coming step, and whether it falls in the closing window (#051 E, F). */
  private int period = 1;

  private boolean closingWindow;

  // Rotation steps this game; fatigue subs run on multiples of the check interval (#053 A)
  private int steps;

  // Whether this team attacks next (null on a tip step), and its margin before it (#054 C)
  private Boolean attacksNext;

  private int margin;

  /** The live defensive swap: out is the player taken off, in the defender (#054 E). */
  private Swap defensiveSwap;

  // One sub: out, in, cause (#050 B), and whether nobody in the pool shared a group (#052 C)
  record Swap(PlayerGameState out, PlayerGameState in, String cause, boolean fallback) {}

  /** A chosen replacement, and whether it came from the no-match fallback (#052 C). */
  private record Replacement(PlayerGameState player, boolean fallback) {}

  // squad: starters first, then bench by rotationOrder (GameSimulator.buildRotation); 5 or more
  public RotationState(List<PlayerGameState> squad, CoachModifiers modifiers, SimConfig config) {
    if (squad.size() < 5) {
      throw new IllegalArgumentException(
          "A rotation needs at least 5 players, got " + squad.size());
    }
    this.config = config;
    this.modifiers = modifiers;
    this.squad = new ArrayList<>(squad);
    this.onFloor = new ArrayList<>(squad.subList(0, 5));
    // The starters took the floor (game.md BoxScore)
    for (PlayerGameState p : this.onFloor) {
      p.markTookFloor();
      p.markStartedGame();
    }
    this.rotationDepth = config.rotationDepth(modifiers.rotationDepthFactor());
  }

  // Set before each step: the period, and whether it is in the closing window (#051 F)
  void setClock(int period, boolean closingWindow) {
    setClock(period, closingWindow, null, 0);
  }

  // As above, plus whether this team attacks next (null if unknown) and its margin (#054 C)
  void setClock(int period, boolean closingWindow, Boolean attacksNext, int margin) {
    this.period = period;
    this.closingWindow = closingWindow;
    this.attacksNext = attacksNext;
    this.margin = margin;
  }

  /** The current on-floor five (always exactly 5). */
  public List<PlayerGameState> onFloor() {
    return onFloor;
  }

  /** The swaps made since the last call, in the order made, then forgets them (#050 E). */
  List<Swap> drainSwaps() {
    List<Swap> made = List.copyOf(swaps);
    swaps.clear();
    return made;
  }

  /** The full squad (for box-score population — every player who took the floor). */
  public List<PlayerGameState> squad() {
    return squad;
  }

  /** The jump-ball jumper: the on-floor center, else the largest, then squad order (#049 C). */
  public PlayerGameState jumper() {
    return onFloor.stream()
        .max(
            Comparator.comparing(PlayerGameState::isCenter)
                .thenComparingDouble(PlayerGameState::getSize)
                .thenComparing(p -> -squad.indexOf(p)))
        .orElseThrow();
  }

  /** Players not currently on the floor. */
  private List<PlayerGameState> bench() {
    List<PlayerGameState> bench = new ArrayList<>();
    for (PlayerGameState p : squad) {
      if (!onFloor.contains(p)) {
        bench.add(p);
      }
    }
    return bench;
  }

  // #031 F/H tiers: drain/recover, forced, foul trouble, fatigue (#053 A), defensive swap (#054);
  // plus the technical roll (#032 B/D). ⚠ A fixed four draws per call (engine-traps, invariants).
  public PlayerGameState advancePossession(RandomGenerator rng) {
    for (PlayerGameState p : onFloor) {
      p.drainForPossession();
    }
    for (PlayerGameState p : bench()) {
      p.recoverForPossession();
    }
    double foulTroubleRoll = rng.nextDouble();
    double technicalRoll = rng.nextDouble();
    double committerRoll = rng.nextDouble();
    final double swapRoll = rng.nextDouble();
    final PlayerGameState technicalCommitter = resolveTechnicalFoul(technicalRoll, committerRoll);
    replaceFouledOut();
    runFoulTroubleSub(foulTroubleRoll);
    boolean fatigueCheck = steps % config.fatigueCheckInterval() == 0;
    steps++;
    if (fatigueCheck) {
      runFatigueSubs();
    }
    runDefensiveSwap(swapRoll);
    return technicalCommitter;
  }

  // #032 B/C · on-floor five only, foulProne-weighted; a near-uniform draw is expected
  private PlayerGameState resolveTechnicalFoul(double roll, double committerRoll) {
    if (roll >= config.technicalFoulProbability()) {
      return null;
    }
    PlayerGameState committer = pickTechnicalCommitter(committerRoll);
    if (committer == null) {
      return null;
    }
    committer.recordTechnicalFoul();
    return committer;
  }

  // #032 C · null only if every foulProne is non-positive
  private PlayerGameState pickTechnicalCommitter(double committerRoll) {
    double totalWeight = 0;
    for (PlayerGameState p : onFloor) {
      totalWeight += Math.max(0.0, p.getFoulProne());
    }
    if (totalWeight <= 0.0) {
      return null;
    }
    double roll = committerRoll * totalWeight;
    double cumulative = 0;
    for (PlayerGameState p : onFloor) {
      cumulative += Math.max(0.0, p.getFoulProne());
      if (roll < cumulative) {
        return p;
      }
    }
    return onFloor.get(onFloor.size() - 1);
  }

  // #031 B/F, #051 D–F · ⚠ the star-protection inversion is deliberate; one decision per new foul
  private void runFoulTroubleSub(double roll) {
    PlayerGameState candidate = mostFoulTroubledCandidate();
    if (candidate == null) {
      return;
    }
    candidate.recordBenchDecision();
    if (closingWindow) {
      return;
    }
    double sitProbability =
        config.foulTroubleSitProbability(
            candidate.foulTroubleLevel(),
            modifiers.subAggressivenessFactor(),
            candidate.valueComposite(),
            candidate.isStarter(),
            candidate.getRotationOrder());
    if (roll >= sitProbability) {
      return;
    }
    Replacement replacement = replacementFor(candidate, softBench());
    if (replacement == null) {
      return; // the bench can't cover it — the rule yields and he keeps playing.
    }
    swap(onFloor.indexOf(candidate), replacement, PossessionEngine.FOUL_TROUBLE_OUTCOME);
    candidate.holdThroughPeriod(period);
  }

  // Deepest in foul trouble with an undecided foul (#051 D); ties: higher value, then squad order
  private PlayerGameState mostFoulTroubledCandidate() {
    PlayerGameState candidate = null;
    for (PlayerGameState p : onFloor) {
      // The hard tier's predicate, so the two cannot drift
      if (isDisqualified(p)
          || !p.hasUndecidedFoul()
          || config.foulTroubleSitProbabilities()[p.foulTroubleLevel()] <= 0.0) {
        continue;
      }
      if (candidate == null
          || p.foulTroubleLevel() > candidate.foulTroubleLevel()
          || (p.foulTroubleLevel() == candidate.foulTroubleLevel()
              && p.valueComposite() > candidate.valueComposite())) {
        candidate = p;
      }
    }
    return candidate;
  }

  // #031 H forced tier: fouled out or ejected (#032 F, #034 F); full bench; never below five
  private void replaceFouledOut() {
    for (int i = 0; i < onFloor.size(); i++) {
      PlayerGameState p = onFloor.get(i);
      if (!isDisqualified(p)) {
        continue;
      }
      Replacement replacement = replacementFor(p, bench());
      if (replacement != null) {
        swap(
            i,
            replacement,
            p.isFouledOut()
                ? PossessionEngine.FOULED_OUT_OUTCOME
                : PossessionEngine.EJECTED_OUTCOME);
      }
      // else: no eligible player anywhere — keep them on (floor stays at 5).
    }
  }

  // #023 C/D, #053 B: each tired player out, most tired first, only for a fresher replacement
  private void runFatigueSubs() {
    List<PlayerGameState> tired = tiredCandidates();
    if (tired.isEmpty()) {
      return;
    }
    List<PlayerGameState> rested = new ArrayList<>();
    for (PlayerGameState p : softBench()) {
      if (p.getCurrentEnergy() >= config.subReentryEnergyThreshold()) {
        rested.add(p);
      }
    }
    for (PlayerGameState out : tired) {
      Replacement replacement = replacementFor(out, rested);
      if (replacement != null && replacement.player().getCurrentEnergy() > out.getCurrentEnergy()) {
        swap(onFloor.indexOf(out), replacement, PossessionEngine.FATIGUE_OUTCOME);
        rested.remove(replacement.player());
      }
    }
  }

  // #054 A/D/E: closing window only; undo a live swap before attacking, else maybe swap on D
  private void runDefensiveSwap(double roll) {
    if (!closingWindow || attacksNext == null) {
      return;
    }
    if (defensiveSwap != null && !isLive(defensiveSwap)) {
      defensiveSwap = null;
    }
    if (defensiveSwap != null) {
      if (attacksNext) {
        swap(
            onFloor.indexOf(defensiveSwap.in()),
            new Replacement(defensiveSwap.out(), false),
            PossessionEngine.OFFENSIVE_SWAP_OUTCOME);
        defensiveSwap = null;
      }
      return;
    }
    if (attacksNext
        || Math.abs(margin) > SimConfig.DEFENSIVE_SWAP_MARGIN
        || roll >= config.defensiveSwapProbability() * modifiers.matchupAggressivenessFactor()) {
      return;
    }
    Swap best = bestDefensiveSwap();
    if (best == null) {
      return;
    }
    swap(
        onFloor.indexOf(best.out()),
        new Replacement(best.in(), false),
        PossessionEngine.DEFENSIVE_SWAP_OUTCOME);
    defensiveSwap = best;
  }

  // The largest-gain better defender sharing a group with the player he replaces (#054 E)
  private Swap bestDefensiveSwap() {
    PlayerGameState out = null;
    PlayerGameState in = null;
    double bestGain = 0.0;
    List<PlayerGameState> pool = eligible(softBench());
    for (PlayerGameState onCourt : onFloor) {
      if (isDisqualified(onCourt)) {
        continue;
      }
      for (PlayerGameState candidate : pool) {
        double gain = candidate.defenseComposite() - onCourt.defenseComposite();
        if (candidate.sharesGroupWith(onCourt) && gain > bestGain) {
          bestGain = gain;
          out = onCourt;
          in = candidate;
        }
      }
    }
    return out == null ? null : new Swap(out, in, PossessionEngine.DEFENSIVE_SWAP_OUTCOME, false);
  }

  /** The defender still on, the player he replaced on the bench and eligible (#054 E). */
  private boolean isLive(Swap swap) {
    return onFloor.contains(swap.in())
        && !onFloor.contains(swap.out())
        && !isDisqualified(swap.out());
  }

  // Mark before the swap completes: a sub may score this very possession (§3.20, tookFloor)
  private void swap(int slot, Replacement replacement, String cause) {
    PlayerGameState in = replacement.player();
    in.markTookFloor();
    swaps.add(new Swap(onFloor.set(slot, in), in, cause, replacement.fallback()));
  }

  /** The on-floor players below their sub threshold, most tired first, ties by squad order. */
  private List<PlayerGameState> tiredCandidates() {
    List<PlayerGameState> tired = new ArrayList<>();
    for (PlayerGameState p : onFloor) {
      double threshold =
          config.subEnergyThreshold(modifiers.subAggressivenessFactor(), p.isStarter());
      if (p.getCurrentEnergy() < threshold) {
        tired.add(p);
      }
    }
    tired.sort(
        Comparator.comparingDouble(PlayerGameState::getCurrentEnergy)
            .thenComparingInt(squad::indexOf));
    return tired;
  }

  // #023 F · the single filter every candidate pool passes through
  private List<PlayerGameState> eligible(List<PlayerGameState> pool) {
    List<PlayerGameState> eligible = new ArrayList<>();
    for (PlayerGameState p : pool) {
      if (!isDisqualified(p)) {
        eligible.add(p);
      }
    }
    return eligible;
  }

  // #032 F · #034 F · ⚠ one predicate, three causes: extend it, never add a removal path (#031 H)
  private boolean isDisqualified(PlayerGameState p) {
    return p.isFouledOut() || p.isEjected() || p.isEjectedForFlagrant();
  }

  // #052 B/C/E: the first eligible in squad order sharing a group, else the freshest; or null
  private Replacement replacementFor(PlayerGameState out, List<PlayerGameState> pool) {
    List<PlayerGameState> eligible = eligible(pool);
    Comparator<PlayerGameState> squadOrder = Comparator.comparingInt(squad::indexOf);
    return eligible.stream()
        .filter(p -> p.sharesGroupWith(out))
        .min(squadOrder)
        .map(p -> new Replacement(p, false))
        .or(() ->
            eligible.stream()
                .max(
                    Comparator.comparingDouble(PlayerGameState::getCurrentEnergy)
                        .thenComparing(squadOrder.reversed()))
                .map(p -> new Replacement(p, true)))
        .orElse(null);
  }

  // Fatigue and foul-trouble subs stay in the rotationDepth window; forced subs use the full bench
  private List<PlayerGameState> benchWithinDepth() {
    List<PlayerGameState> bench = bench();
    int limit = Math.min(rotationDepth, bench.size());
    return new ArrayList<>(bench.subList(0, limit));
  }

  // The soft subs' pool: the rotationDepth window less anyone held for fouls (#051 E, I)
  private List<PlayerGameState> softBench() {
    List<PlayerGameState> pool = benchWithinDepth();
    pool.removeIf(p -> !closingWindow && p.isHeldIn(period));
    return pool;
  }
}
