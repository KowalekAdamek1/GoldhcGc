package pl.gencash;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class GenCash extends JavaPlugin implements Listener, CommandExecutor {
    private File file;
    private YamlConfiguration data;

    private static final class MenuHolder implements InventoryHolder {
        final String menu;
        MenuHolder(String menu) { this.menu = menu; }
        @Override public Inventory getInventory() { return null; }
    }

    @Override public void onEnable() {
        saveDefaultConfig();
        file = new File(getDataFolder(), "players.yml");
        data = YamlConfiguration.loadConfiguration(file);
        for (String c : List.of("portfel","kasa","przelej","podloz","spawn","setspawn","gencash")) {
            Objects.requireNonNull(getCommand(c), "Missing command " + c).setExecutor(this);
        }
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("GenCash Reborn 4.0.0 enabled.");
    }
    @Override public void onDisable() { saveData(); }

    private String path(UUID id, String key) { return id + "." + key; }
    private double get(UUID id, String key) { return data.getDouble(path(id,key), key.equals("wallet") ? getConfig().getDouble("economy.starting-balance",500) : 0); }
    private void set(UUID id, String key, double value) { data.set(path(id,key), Math.max(0,value)); saveData(); }
    private double wallet(UUID id) { return get(id,"wallet"); }
    private double bank(UUID id) { return get(id,"bank"); }
    private void saveData() { try { if (file != null) data.save(file); } catch (IOException e) { getLogger().severe("Save failed: "+e.getMessage()); } }
    private String money(double n) { return String.format(Locale.US,"%,.2f",n); }
    private boolean staff(Player p) { return p.hasPermission("gencash.admin") || p.hasPermission("gencash.staff.admin") || p.hasPermission("gencash.staff.headadmin"); }
    private ItemStack item(Material mat, String name, String... lore) {
        ItemStack it = new ItemStack(mat); ItemMeta m = it.getItemMeta();
        m.displayName(Component.text(name, NamedTextColor.GOLD));
        List<Component> lines = new ArrayList<>(); for (String s:lore) lines.add(Component.text(s, NamedTextColor.GRAY));
        m.lore(lines); it.setItemMeta(m); return it;
    }
    private Inventory menu(Player p, String key, String title, int size) {
        Inventory inv = Bukkit.createInventory(new MenuHolder(key),size,Component.text(title,NamedTextColor.GOLD));
        ItemStack glass=item(Material.BLACK_STAINED_GLASS_PANE," "); for(int i=0;i<size;i++) inv.setItem(i,glass);
        p.openInventory(inv); return inv;
    }
    private void walletMenu(Player p) {
        Inventory inv=menu(p,"wallet","✦ PORTFEL / GENcash ✦",54);
        inv.setItem(4,item(Material.GOLD_BLOCK,"TWOJE ŚRODKI","Portfel: "+money(wallet(p.getUniqueId()))+" vPLN","Bank: "+money(bank(p.getUniqueId()))+" vPLN","Kliknij Bank, aby zarządzać oszczędnościami"));
        inv.setItem(19,item(Material.EMERALD,"SKLEP","Kup ulepszenia i przedmioty za vPLN"));
        inv.setItem(21,item(Material.ANVIL,"ULEPSZENIA","Rozwijaj swoje możliwości"));
        inv.setItem(23,item(Material.ENDER_CHEST,"BANK","Slot 1: wpłać 100 vPLN","Slot 2: wypłać 100 vPLN"));
        inv.setItem(25,item(Material.NETHER_STAR,"NAGRODA DZIENNA","Odbierz 250 vPLN raz dziennie"));
        inv.setItem(40,item(Material.WRITABLE_BOOK,"HISTORIA / INFO","Saldo jest zapisywane na UUID gracza","Przelewy: /przelej <gracz> <kwota>"));
        inv.setItem(49,item(Material.PLAYER_HEAD,"TOPKA","Ranking najbogatszych graczy"));
    }
    private void bankMenu(Player p) {
        Inventory inv=menu(p,"bank","BANK / TWOJE OSZCZĘDNOŚCI",27);
        inv.setItem(11,item(Material.LIME_DYE,"WPŁAĆ 100 vPLN","Przenieś środki z portfela do banku"));
        inv.setItem(13,item(Material.ENDER_CHEST,"STAN BANKU",money(bank(p.getUniqueId()))+" vPLN"));
        inv.setItem(15,item(Material.RED_DYE,"WYPŁAĆ 100 vPLN","Przenieś środki z banku do portfela"));
        inv.setItem(22,item(Material.ARROW,"WRÓĆ","Powrót do portfela"));
    }
    private void shopMenu(Player p) {
        Inventory inv=menu(p,"shop","SKLEP / GENcash",27);
        inv.setItem(11,item(Material.IRON_HOE,"MOTYKA 3x3","Cena: 2 500 vPLN","Kliknij, aby kupić"));
        inv.setItem(13,item(Material.GOLDEN_HOE,"MOTYKA 5x5","Cena: 15 000 vPLN","Kliknij, aby kupić"));
        inv.setItem(15,item(Material.DIAMOND_HOE,"MOTYKA 7x7","Cena: 90 000 vPLN","Kliknij, aby kupić"));
        inv.setItem(22,item(Material.ARROW,"WRÓĆ","Powrót do portfela"));
    }
    private void topMenu(Player p) {
        Inventory inv=menu(p,"top","TOP GRACZY / vPLN",54);
        List<String> ids=new ArrayList<>(data.getKeys(false));
        ids.sort((a,b)->Double.compare(data.getDouble(b+".wallet"),data.getDouble(a+".wallet")));
        int slot=10, rank=1;
        for(String id:ids) {
            if(slot>=44) break;
            OfflinePlayer op=Bukkit.getOfflinePlayer(UUID.fromString(id));
            inv.setItem(slot,item(Material.PLAYER_HEAD,"#"+rank+" "+(op.getName()==null?"Gracz":op.getName()),money(data.getDouble(id+".wallet"))+" vPLN"));
            slot++; rank++; if(slot%9==8) slot+=2;
        }
        inv.setItem(49,item(Material.ARROW,"WRÓĆ","Powrót do portfela"));
    }
    private void daily(Player p) {
        String k=path(p.getUniqueId(),"daily");
        long today=java.time.LocalDate.now().toEpochDay();
        if(data.getLong(k,-1)==today){p.sendMessage(Component.text("Nagroda dzienna została już odebrana.",NamedTextColor.RED));return;}
        data.set(k,today); set(p.getUniqueId(),"wallet",wallet(p.getUniqueId())+250);
        p.sendMessage(Component.text("Odebrano 250 vPLN!",NamedTextColor.GREEN));
    }
    @Override public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        String cmd=c.getName().toLowerCase(Locale.ROOT);
        if(cmd.equals("portfel")) { if(s instanceof Player p) walletMenu(p); return true; }
        if(cmd.equals("kasa")) {
            if(a.length==1){ OfflinePlayer op=Bukkit.getOfflinePlayer(a[0]); s.sendMessage("Saldo "+a[0]+": "+money(get(op.getUniqueId(),"wallet"))+" vPLN"); }
            else if(s instanceof Player p) p.sendMessage("Portfel: "+money(wallet(p.getUniqueId()))+" vPLN | Bank: "+money(bank(p.getUniqueId()))+" vPLN");
            return true;
        }
        if(cmd.equals("przelej")) {
            if(!(s instanceof Player p)||a.length!=2){s.sendMessage("Użycie: /przelej <gracz> <kwota>");return true;}
            Player t=Bukkit.getPlayerExact(a[0]); double amount;
            try{amount=Double.parseDouble(a[1]);}catch(Exception ex){p.sendMessage("Nieprawidłowa kwota.");return true;}
            if(t==null||t.equals(p)||amount<=0||wallet(p.getUniqueId())<amount){p.sendMessage("Nie można wykonać przelewu.");return true;}
            set(p.getUniqueId(),"wallet",wallet(p.getUniqueId())-amount);set(t.getUniqueId(),"wallet",wallet(t.getUniqueId())+amount);
            p.sendMessage("Przelano "+money(amount)+" vPLN do "+t.getName()+".");t.sendMessage("Otrzymano "+money(amount)+" vPLN od "+p.getName()+".");return true;
        }
        if(cmd.equals("podloz")) {
            if(!(s instanceof Player p)||a.length!=1){s.sendMessage("Użycie: /podloz <kwota>");return true;}
            int n;try{n=Integer.parseInt(a[0]);}catch(Exception ex){p.sendMessage("Podaj liczbę bloków.");return true;}
            double cost=n*getConfig().getDouble("economy.podloz-price-per-block",1);
            if(n<1||n>64||(!staff(p)&&wallet(p.getUniqueId())<cost)){p.sendMessage("Limit 1-64 bloków lub za mało vPLN.");return true;}
            if(!staff(p))set(p.getUniqueId(),"wallet",wallet(p.getUniqueId())-cost);
            for(int i=0;i<n;i++){Location l=p.getLocation().getBlock().getLocation().add(0,-i-1,0);if(l.getBlock().getType()!=Material.AIR)break;l.getBlock().setType(Material.GLASS);}
            p.sendMessage("Utworzono podłoże.");return true;
        }
        if(cmd.equals("setspawn")) {
            if(!(s instanceof Player p)||!p.hasPermission("gencash.admin")){s.sendMessage("Brak uprawnień.");return true;}
            Location l=p.getLocation();getConfig().set("spawn.world",l.getWorld().getName());getConfig().set("spawn.x",l.getX());getConfig().set("spawn.y",l.getY());getConfig().set("spawn.z",l.getZ());getConfig().set("spawn.yaw",l.getYaw());getConfig().set("spawn.pitch",l.getPitch());saveConfig();p.sendMessage("Spawn ustawiony.");return true;
        }
        if(cmd.equals("spawn")) {
            if(!(s instanceof Player p))return true;
            String w=getConfig().getString("spawn.world");if(w==null||Bukkit.getWorld(w)==null){p.sendMessage("Spawn nie jest ustawiony. Admin: /setspawn");return true;}
            Location l=new Location(Bukkit.getWorld(w),getConfig().getDouble("spawn.x"),getConfig().getDouble("spawn.y"),getConfig().getDouble("spawn.z"),(float)getConfig().getDouble("spawn.yaw"),(float)getConfig().getDouble("spawn.pitch"));
            p.teleportAsync(l);p.sendMessage("Witaj w GenCash Reborn!");return true;
        }
        if(cmd.equals("gencash")) {
            if(!s.hasPermission("gencash.admin")){s.sendMessage("Brak uprawnień.");return true;}
            if(a.length==3&&(a[0].equalsIgnoreCase("setkasa")||a[0].equalsIgnoreCase("dodaj"))){
                OfflinePlayer t=Bukkit.getOfflinePlayer(a[1]);double n;try{n=Double.parseDouble(a[2]);}catch(Exception ex){s.sendMessage("Nieprawidłowa kwota.");return true;}
                set(t.getUniqueId(),"wallet",a[0].equalsIgnoreCase("dodaj")?wallet(t.getUniqueId())+n:n);s.sendMessage("Saldo zaktualizowane.");return true;
            }
            if(a.length==1&&a[0].equalsIgnoreCase("reload")){reloadConfig();s.sendMessage("Konfiguracja przeładowana.");return true;}
            s.sendMessage("/gencash setkasa <gracz> <kwota> | dodaj <gracz> <kwota> | reload");return true;
        }
        return false;
    }
    @EventHandler public void onClick(InventoryClickEvent e) {
        if(!(e.getView().getTopInventory().getHolder() instanceof MenuHolder h))return;
        e.setCancelled(true);if(!(e.getWhoClicked() instanceof Player p))return;
        int slot=e.getRawSlot();if(slot<0||slot>=e.getView().getTopInventory().getSize())return;
        switch(h.menu) {
            case "wallet" -> { if(slot==19)shopMenu(p);else if(slot==23)bankMenu(p);else if(slot==25){daily(p);walletMenu(p);}else if(slot==49)topMenu(p);else if(slot==21)p.sendMessage("Ulepszenia będą dostępne w kolejnej aktualizacji."); }
            case "bank" -> { if(slot==11&&wallet(p.getUniqueId())>=100){set(p.getUniqueId(),"wallet",wallet(p.getUniqueId())-100);set(p.getUniqueId(),"bank",bank(p.getUniqueId())+100);bankMenu(p);}else if(slot==15&&bank(p.getUniqueId())>=100){set(p.getUniqueId(),"bank",bank(p.getUniqueId())-100);set(p.getUniqueId(),"wallet",wallet(p.getUniqueId())+100);bankMenu(p);}else if(slot==22)walletMenu(p); }
            case "shop" -> { int price=slot==11?2500:slot==13?15000:slot==15?90000:0;Material mat=slot==11?Material.IRON_HOE:slot==13?Material.GOLDEN_HOE:Material.DIAMOND_HOE;
                if(price>0){if(staff(p)||wallet(p.getUniqueId())>=price){if(!staff(p))set(p.getUniqueId(),"wallet",wallet(p.getUniqueId())-price);p.getInventory().addItem(new ItemStack(mat));p.sendMessage("Kupiono motykę!");}else p.sendMessage("Za mało vPLN.");}
                if(slot==22)walletMenu(p);
            }
            case "top" -> {if(slot==49)walletMenu(p);}
        }
    }
}
