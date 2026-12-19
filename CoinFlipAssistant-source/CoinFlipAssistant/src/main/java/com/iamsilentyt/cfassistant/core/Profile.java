package com.iamsilentyt.cfassistant.core;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/** Per-server chat rules. Editable in config/cfassistant/servers.json */
public class Profile {
    public static final String MONEY = "\\$?\\s*(?<amount>\\d[\\d,]*(?:\\.\\d+)?\\s*[kmbtKMBT]?)";

    public String name = "default";
    public List<String> match = new ArrayList<>();
    /** The "GAME SUMMARY / Winner: / Loser: / Amount" block used by BananaSMP. */
    public boolean useSummary = true;
    /** Regex with named group "amount" (+ optional "opponent"): a line that means YOU won. */
    public List<String> winPatterns = new ArrayList<>();
    public List<String> lossPatterns = new ArrayList<>();
    /** Regex with named groups "w", "l", "amount": "X won the coinflip against Y for $Z". */
    public List<String> versusPatterns = new ArrayList<>();

    private transient List<Pattern> w, l, v;

    public static Profile generic(String name, String... match) {
        Profile p = new Profile();
        p.name = name;
        for (String m : match) p.match.add(m);
        p.winPatterns.add("(?i)coin\\s*flip.*\\byou\\s+(?:have\\s+)?won\\b.*?" + MONEY);
        p.lossPatterns.add("(?i)coin\\s*flip.*\\byou\\s+(?:have\\s+)?lost\\b.*?" + MONEY);
        p.versusPatterns.add("(?i)(?<w>\\S+)\\s+won\\s+the\\s+coin\\s*flip\\s+(?:against|vs\\.?|versus)\\s+(?<l>\\S+).*?" + MONEY);
        return p;
    }

    public boolean matches(String host) {
        for (String m : match) if (host.contains(m.toLowerCase())) return true;
        return false;
    }

    private static List<Pattern> compile(List<String> src) {
        List<Pattern> out = new ArrayList<>();
        if (src == null) return out;
        for (String s : src) {
            try { out.add(Pattern.compile(s)); } catch (PatternSyntaxException ignored) { }
        }
        return out;
    }

    public List<Pattern> wins() { if (w == null) w = compile(winPatterns); return w; }
    public List<Pattern> losses() { if (l == null) l = compile(lossPatterns); return l; }
    public List<Pattern> versus() { if (v == null) v = compile(versusPatterns); return v; }

    public static List<Profile> defaults() {
        List<Profile> l = new ArrayList<>();
        l.add(generic("BananaSMP", "bananasmp"));
        l.add(generic("BlockFun", "blockfun"));
        l.add(generic("AppleMC", "applemc"));
        l.add(generic("FireMC", "firemc"));
        return l;
    }

    public static Profile pick(List<Profile> profiles, String host) {
        for (Profile p : profiles) if (p.matches(host)) return p;
        return generic("default");
    }
}
