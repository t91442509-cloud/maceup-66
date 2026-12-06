package kr.maceup;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 참가자 한 명의 상태. 시간 값은 모두 System.currentTimeMillis() 기준. */
public class PlayerData {
    public static final int IRON = 4, ENCHANT = 6, SPECIAL = 12, BAN = 13;

    public int level = 0;
    public boolean reachedIron = false;
    public Stage path = null;          // DEMON 또는 ANGEL
    public String mainEnchant = null;  // density, breach, smite, bane
    public boolean alive = true;
    public long stunUntil, protectUntil, frozenUntil;
    public long diamondReady, goldReady, dashReady;
    public long lastHitAt, offlineSince;
    public UUID lastHitBy;
    public final Map<UUID, Long> killLock = new HashMap<>();

    public Stage stage() {
        if (level >= BAN) return Stage.BAN;
        if (level == SPECIAL) return path == null ? Stage.ULTIMATE : path;
        return level <= 11 ? Stage.values()[level] : Stage.ULTIMATE;
    }

    public void setLevel(int value) {
        level = Math.max(0, Math.min(BAN, value));
        if (level >= IRON) reachedIron = true;
    }

    public int density() {
        int[] early = {0, 1, 1, 2, 2, 3};
        return level < early.length ? early[level] : 3;
    }

    /** 내려찍기 상한(40)과 단계 차이 보정(4단계 이상)을 적용한 대미지. */
    public static double balanced(double raw, int attackerLevel, int victimLevel) {
        double damage = Math.min(raw, 40);
        int gap = victimLevel - attackerLevel;
        if (gap >= 4) return damage * 1.25;
        if (gap <= -4) return damage * 0.8;
        return damage;
    }

    public double bonusDamage() {
        if (level >= 10) return 3;
        if (level >= 8) return 2;
        if (level >= 3) return 1;
        return 0;
    }

    public int windBurst() {
        if (level >= 11) return 2;
        if (level >= 5) return 1;
        return 0;
    }
}
