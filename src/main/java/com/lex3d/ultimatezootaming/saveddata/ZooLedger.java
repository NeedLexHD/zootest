package com.lex3d.ultimatezootaming.saveddata;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Comptabilite du zoo : recettes et depenses de la journee en cours. */
public class ZooLedger extends SavedData {

    private static final String NAME = "ultimatezootame_ledger";

    private int tickets, sales, salaries, visitorsToday, day;
    private long totalEarned;          // cumul historique (pour les jalons)
    private boolean open = true;       // zoo ouvert (jour) ou ferme (nuit)
    private final boolean[] milestones = new boolean[5];

    public static ZooLedger get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                ZooLedger::load, ZooLedger::new, NAME);
    }

    public void addTickets(int amount) { tickets += amount; totalEarned += amount; visitorsToday++; setDirty(); }

    public void addSales(int amount) { sales += amount; totalEarned += amount; setDirty(); }

    public void addSalaries(int amount) { salaries += amount; setDirty(); }

    public int getTickets() { return tickets; }
    public int getSales() { return sales; }
    public int getSalaries() { return salaries; }
    public int getVisitorsToday() { return visitorsToday; }
    public long getTotalEarned() { return totalEarned; }
    public int getDay() { return day; }
    public boolean isOpen() { return open; }

    public void setOpen(boolean open) { this.open = open; setDirty(); }

    /** Nouveau jour : remet les compteurs a zero. */
    public void newDay() {
        day++;
        tickets = 0;
        sales = 0;
        salaries = 0;
        visitorsToday = 0;
        setDirty();
    }

    /** Marque un jalon comme atteint. Retourne true si c'est la premiere fois. */
    public boolean reachMilestone(int index) {
        if (index < 0 || index >= milestones.length || milestones[index]) return false;
        milestones[index] = true;
        setDirty();
        return true;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("Tickets", tickets);
        tag.putInt("Sales", sales);
        tag.putInt("Salaries", salaries);
        tag.putInt("VisitorsToday", visitorsToday);
        tag.putInt("Day", day);
        tag.putLong("TotalEarned", totalEarned);
        tag.putBoolean("Open", open);
        for (int i = 0; i < milestones.length; i++) tag.putBoolean("M" + i, milestones[i]);
        return tag;
    }

    public static ZooLedger load(CompoundTag tag) {
        ZooLedger l = new ZooLedger();
        l.tickets = tag.getInt("Tickets");
        l.sales = tag.getInt("Sales");
        l.salaries = tag.getInt("Salaries");
        l.visitorsToday = tag.getInt("VisitorsToday");
        l.day = tag.getInt("Day");
        l.totalEarned = tag.getLong("TotalEarned");
        l.open = tag.getBoolean("Open");
        for (int i = 0; i < l.milestones.length; i++) l.milestones[i] = tag.getBoolean("M" + i);
        return l;
    }
}
