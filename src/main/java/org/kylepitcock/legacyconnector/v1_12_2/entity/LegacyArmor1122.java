package org.kylepitcock.legacyconnector.v1_12_2.entity;

/** Applies the 1.12 armor limits and reduction formula to hosted legacy entities. */
public final class LegacyArmor1122 {
    private LegacyArmor1122() {}

    public static float damageAfterArmorAbsorb(float amount, double armor, double toughness, boolean bypassesArmor) {
        if (bypassesArmor) return amount;
        float legacyArmor = (float) Math.max(0.0, Math.min(30.0, armor));
        float legacyToughness = (float) Math.max(0.0, Math.min(20.0, toughness));
        float effectiveArmor = Math.max(legacyArmor * 0.2F,
                Math.min(20.0F, legacyArmor - amount / (2.0F + legacyToughness / 4.0F)));
        return amount * (1.0F - effectiveArmor / 25.0F);
    }
}
