package main.java.model;

public class Pembayaran {
    private String metode;      // contoh: QRIS MANDIRI, TUNAI, DEBIT
    private double jumlahBayar;
    private double kembalian;

    public Pembayaran(String m, double jb) {
        this.metode = m;
        this.jumlahBayar = jb;
        this.kembalian = 0;
    }

    public Pembayaran() {
        this("", 0);
    }

    public void setMetode(String m) { this.metode = m; }
    public void setJumlahBayar(double jb) { this.jumlahBayar = jb; }
    public void setKembalian(double k) { this.kembalian = k; }

    public String getMetode() { return metode; }
    public double getJumlahBayar() { return jumlahBayar; }
    public double getKembalian() { return kembalian; }

    public double hitungKembalian(double total) {
        kembalian = jumlahBayar - total;
        if (kembalian < 0) kembalian = 0;
        return kembalian;
    }

    @Override
    public String toString() {
        return metode + " Rp " + Rupiah.format(jumlahBayar);
    }
}
