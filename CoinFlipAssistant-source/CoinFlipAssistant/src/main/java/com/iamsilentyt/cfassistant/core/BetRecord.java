package com.iamsilentyt.cfassistant.core;

public class BetRecord {
    public long time;
    public boolean win;
    public double amount;
    public String opponent = "";
    public String server = "";

    public BetRecord() {}

    public BetRecord(long time, boolean win, double amount, String opponent, String server) {
        this.time = time; this.win = win; this.amount = amount;
        this.opponent = opponent == null ? "" : opponent;
        this.server = server == null ? "" : server;
    }

    public double profit() { return win ? amount : -amount; }
}
