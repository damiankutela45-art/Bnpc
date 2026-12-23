package pl.bnpc.plugin;

import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.event.NPCRightClickEvent;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.trait.SkinTrait;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class BnpcPlugin extends JavaPlugin implements Listener {
    private final Map<Integer, NPC> npcs = new HashMap<>();
    private final Map<UUID, Integer> conversations = new HashMap<>();

    @Override public void onEnable() {
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(this, this);
        loadNpcs();
    }

    private void loadNpcs() {
        for (String key : getConfig().getConfigurationSection("npcs").getKeys(false)) {
            int id = Integer.parseInt(key);
            NPC found = CitizensAPI.getNPCRegistry().getNPC(id);
            if (found != null) npcs.put(id, found);
        }
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] a) {
        if (!(sender instanceof Player p)) { sender.sendMessage("Ta komenda jest tylko dla gracza."); return true; }
        if (!p.isOp() && !p.hasPermission("bnpc.admin")) { p.sendMessage("Brak uprawnień."); return true; }
        if (a.length < 1) return help(p);
        int id;
        try { id = Integer.parseInt(a[0]); } catch (NumberFormatException e) { return help(p); }
        String path = "npcs." + id;
        if (a.length == 1) {
            if (npcs.containsKey(id)) { p.sendMessage("NPC " + id + " już istnieje."); return true; }
            getConfig().set(path + ".name", "NPC " + id);
            getConfig().set(path + ".skin", "");
            getConfig().set(path + ".start", "intro");
            getConfig().set(path + ".nodes.intro.lines", java.util.List.of("Cześć! Skonfiguruj mój dialog w plugins/Bnpc/config.yml."));
            getConfig().set(path + ".nodes.intro.answers", new HashMap<>());
            saveConfig();
            NPC npc = CitizensAPI.getNPCRegistry().createNPC(EntityType.PLAYER, "NPC " + id);
            npc.spawn(p.getLocation()); npcs.put(id, npc);
            p.sendMessage("Utworzono NPC " + id + "."); return true;
        }
        String action = a[1].toLowerCase();
        if (action.equals("delete")) {
            NPC npc = npcs.remove(id);
            if (npc == null) { p.sendMessage("Nie znaleziono NPC " + id + "."); return true; }
            CitizensAPI.getNPCRegistry().deregister(npc); getConfig().set(path, null); saveConfig();
            p.sendMessage("Usunięto NPC " + id + "."); return true;
        }
        NPC npc = npcs.get(id);
        if (npc == null) { p.sendMessage("Najpierw utwórz NPC: /bnpc " + id); return true; }
        if (action.equals("name") && a.length >= 3) {
            String name = join(a, 2); getConfig().set(path + ".name", name); npc.setName(name); saveConfig(); p.sendMessage("Zmieniono nazwę."); return true;
        }
        if (action.equals("skin") && a.length >= 3) {
            String skin = a[2]; getConfig().set(path + ".skin", skin); saveConfig();
            npc.getOrAddTrait(SkinTrait.class).setSkinName(skin);
            p.sendMessage("Ustawiono skórkę " + skin + ". Pobranie może chwilę potrwać."); return true;
        }
        if (action.equals("text") && a.length >= 3) {
            getConfig().set(path + ".nodes.intro.lines", java.util.List.of(join(a, 2)));
            saveConfig(); p.sendMessage("Ustawiono tekst startowy."); return true;
        }
        if (action.equals("odp") && a.length >= 4) {
            String answer = a[2].toLowerCase();
            getConfig().set(path + ".nodes.intro.answers." + answer + ".text", join(a, 3));
            getConfig().set(path + ".nodes.intro.answers." + answer + ".next", "intro");
            saveConfig(); p.sendMessage("Dodano odpowiedź " + answer + ". Edytuj jej pole next w config.yml, aby wskazać dalszy dialog."); return true;
        }
        if (action.equals("test")) { startDialogue(p, id, "intro"); return true; }
        return help(p);
    }

    @EventHandler public void onNpcClick(NPCRightClickEvent e) {
        for (Map.Entry<Integer, NPC> entry : npcs.entrySet()) if (entry.getValue().equals(e.getNPC())) {
            startDialogue(e.getクリックer(), entry.getKey(), getConfig().getString("npcs." + entry.getKey() + ".start", "intro")); return;
        }
    }

    private void startDialogue(Player p, int id, String node) {
        String base = "npcs." + id + ".nodes." + node;
        if (!getConfig().isConfigurationSection(base)) { p.sendMessage("Brak węzła dialogu: " + node); return; }
        conversations.put(p.getUniqueId(), id);
        for (String line : getConfig().getStringList(base + ".lines")) {
            p.sendMessage(ChatColor.GOLD + getConfig().getString("npcs." + id + ".name", "NPC") + ": " + ChatColor.WHITE + line);
        }
        var answers = getConfig().getConfigurationSection(base + ".answers");
        if (answers == null || answers.getKeys(false).isEmpty()) { conversations.remove(p.getUniqueId()); return; }
        p.sendMessage(ChatColor.YELLOW + "Odpowiedz na czacie: " + String.join(", ", answers.getKeys(false)));
        Bukkit.getPluginManager().registerEvents(new AnswerListener(this, id, node), this);
    }

    void choose(Player p, int id, String node, String key) {
        String base = "npcs." + id + ".nodes." + node + ".answers." + key;
        if (!getConfig().contains(base + ".text")) { p.sendMessage("Wpisz jedną z pokazanych liter odpowiedzi."); return; }
        p.sendMessage(ChatColor.GREEN + "Ty: " + getConfig().getString(base + ".text"));
        conversations.remove(p.getUniqueId());
        startDialogue(p, id, getConfig().getString(base + ".next", "intro"));
    }

    boolean isTalking(Player p, int id) { return conversations.getOrDefault(p.getUniqueId(), -1) == id; }
    private boolean help(Player p) { p.sendMessage("/bnpc <id> | skin <nick> | name <nazwa> | text <tekst> | odp <litera> <tekst> | delete | test"); return true; }
    private String join(String[] a, int from) { return String.join(" ", java.util.Arrays.copyOfRange(a, from, a.length)); }
}
