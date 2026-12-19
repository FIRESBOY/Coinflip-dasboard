package com.iamsilentyt.cfassistant;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.iamsilentyt.cfassistant.core.BetRecord;
import com.iamsilentyt.cfassistant.core.Profile;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Saves bets + settings to config/cfassistant/data.json and rules to servers.json. */
public final class BetStore {
    public static final class Settings {
        public boolean autoTrack = true, sounds = true, hud = true, chatNotify = true, debug = false;
        public String filter = "";
        public List<String> patterns = new ArrayList<>(List.of("LLL", "WLWL"));
    }

    public static final class Data {
        public List<BetRecord> bets = new ArrayList<>();
        public Settings settings = new Settings();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public final Path dir = FabricLoader.getInstance().getConfigDir().resolve("cfassistant");
    private final Path dataFile = dir.resolve("data.json");
    private final Path serversFile = dir.resolve("servers.json");
    public Data data = new Data();
    public List<Profile> profiles = new ArrayList<>();

    public void load() {
        try {
            Files.createDirectories(dir);
            if (Files.exists(dataFile)) {
                Data d = GSON.fromJson(Files.readString(dataFile), Data.class);
                if (d != null) data = d;
                if (data.bets == null) data.bets = new ArrayList<>();
                if (data.settings == null) data.settings = new Settings();
                if (data.settings.patterns == null) data.settings.patterns = new ArrayList<>();
            }
            Type t = new TypeToken<List<Profile>>() {}.getType();
            if (Files.exists(serversFile)) {
                List<Profile> p = GSON.fromJson(Files.readString(serversFile), t);
                if (p != null) profiles = p;
            } else {
                profiles = Profile.defaults();
                Files.writeString(serversFile, GSON.toJson(profiles, t));
            }
        } catch (Exception e) {
            e.printStackTrace();
            if (profiles.isEmpty()) profiles = Profile.defaults();
        }
    }

    public void save() {
        try {
            Files.createDirectories(dir);
            Files.writeString(dataFile, GSON.toJson(data));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public Settings s() { return data.settings; }

    /** Bets for the currently selected server scope (empty filter = all servers). */
    public List<BetRecord> view() {
        String f = data.settings.filter;
        if (f == null || f.isEmpty()) return data.bets;
        List<BetRecord> out = new ArrayList<>();
        for (BetRecord b : data.bets) if (f.equals(b.server)) out.add(b);
        return out;
    }

    public List<String> servers() {
        List<String> out = new ArrayList<>();
        for (BetRecord b : data.bets) if (!out.contains(b.server)) out.add(b.server);
        return out;
    }

    public void cycleFilter() {
        List<String> all = new ArrayList<>();
        all.add("");
        all.addAll(servers());
        int i = all.indexOf(data.settings.filter == null ? "" : data.settings.filter);
        data.settings.filter = all.get((i + 1) % all.size());
        save();
    }
}
