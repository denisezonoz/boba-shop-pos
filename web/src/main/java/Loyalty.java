import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loyalty program rules (SCRUM-160, SCRUM-161, SCRUM-162).
 *
 * <ul>
 *   <li>Earning: 10 points per $1 of the order subtotal after rewards, before tax
 *       and tip, times the customer's tier multiplier (rounded down).</li>
 *   <li>Redeeming: {@link #REWARD_COST} points makes the most expensive drink's base
 *       price free (toppings are still charged). One reward per order.</li>
 *   <li>Tiers: set by lifetime points earned, which never go down when points are
 *       spent. Higher tiers earn points faster.</li>
 * </ul>
 *
 * @author Denise Zonoz
 */
final class Loyalty {
    /** Points needed for one free drink. */
    static final int REWARD_COST = 500;

    /** A loyalty tier: reached at minPoints lifetime points, earning at multiplierPercent. */
    record Tier(String name, int minPoints, int multiplierPercent) {
    }

    /** Wizard ranks, lowest to highest (we're boba wizards). */
    static final List<Tier> TIERS = List.of(
            new Tier("Apprentice", 0, 100),
            new Tier("Enchanter", 1000, 110),
            new Tier("Sorcerer", 2500, 125),
            new Tier("Archmage", 5000, 150));

    private Loyalty() {
    }

    /** The tier a customer with this many lifetime points is in. */
    static Tier tierFor(int lifetimePoints) {
        Tier current = TIERS.get(0);
        for (Tier tier : TIERS) {
            if (lifetimePoints >= tier.minPoints()) {
                current = tier;
            }
        }
        return current;
    }

    /** The next tier up, or null at the top tier. */
    static Tier nextTier(int lifetimePoints) {
        for (Tier tier : TIERS) {
            if (tier.minPoints() > lifetimePoints) {
                return tier;
            }
        }
        return null;
    }

    /**
     * Points earned on an order.
     *
     * @param subtotalCents order subtotal after rewards, before tax and tip, in cents
     * @param lifetimePoints the customer's lifetime points before this order
     */
    static int pointsEarned(long subtotalCents, int lifetimePoints) {
        if (subtotalCents <= 0) {
            return 0;
        }
        // 10 points per dollar = 1 point per 10 cents, then the tier multiplier.
        long points = subtotalCents * tierFor(lifetimePoints).multiplierPercent() / 1000;
        return (int) Math.min(points, Integer.MAX_VALUE);
    }

    /** JSON shape of a customer's loyalty status for the kiosk. */
    static Map<String, Object> summary(String email, String name, int points, int lifetimePoints, int visits) {
        Tier tier = tierFor(lifetimePoints);
        Tier next = nextTier(lifetimePoints);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("signedIn", true);
        result.put("email", email);
        result.put("name", name == null ? "" : name);
        result.put("points", points);
        result.put("lifetimePoints", lifetimePoints);
        result.put("visits", visits);
        result.put("tier", tierJson(tier));
        result.put("nextTier", next == null ? null : tierJson(next));
        result.put("rewardCost", REWARD_COST);
        result.put("canRedeem", points >= REWARD_COST);
        result.put("tiers", TIERS.stream().map(Loyalty::tierJson).toList());
        return result;
    }

    private static Map<String, Object> tierJson(Tier tier) {
        return Map.of(
                "name", tier.name(),
                "minPoints", tier.minPoints(),
                "multiplier", tier.multiplierPercent() / 100.0);
    }
}
