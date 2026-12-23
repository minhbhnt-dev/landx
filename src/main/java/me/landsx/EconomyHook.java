package me.landsx;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;

public class EconomyHook {
    private final LandsX plugin;
    private Economy eco;

    public EconomyHook(LandsX plugin) { this.plugin = plugin; }

    private Economy eco() {
        if (eco == null) {
            if (plugin.getServer().getPluginManager().getPlugin("Vault") == null) return null;
            RegisteredServiceProvider<Economy> rsp = plugin.getServer().getServicesManager().getRegistration(Economy.class);
            if (rsp != null) eco = rsp.getProvider();
        }
        return eco;
    }

    public boolean available() { return eco() != null; }

    public double balance(OfflinePlayer p) {
        Economy e = eco();
        return e == null ? 0 : e.getBalance(p);
    }

    public boolean withdraw(OfflinePlayer p, double amount) {
        if (amount <= 0) return true;
        Economy e = eco();
        return e != null && e.has(p, amount) && e.withdrawPlayer(p, amount).transactionSuccess();
    }

    public void deposit(OfflinePlayer p, double amount) {
        Economy e = eco();
        if (e != null && amount > 0) e.depositPlayer(p, amount);
    }

    public String fmt(double amount) {
        Economy e = eco();
        return e == null ? String.valueOf((long) amount) : e.format(amount);
    }
}
