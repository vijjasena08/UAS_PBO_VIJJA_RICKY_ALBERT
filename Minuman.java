package main.java.model;

public class Minuman extends Menu {
    private String suhu; // contoh: Dingin, Panas

    public Minuman(int id, String n, double h, int j, String s) {
        super(id, n, h, j);
        this.suhu = s;
    }

    public Minuman(String n, double h, int j, String s) {
        this(0, n, h, j, s);
    }

    public void setSuhu(String s) { this.suhu = s; }
    public String getSuhu() { return suhu; }

    @Override
    public String getKategori() {
        return "Minuman";
    }

    @Override
    public String getKeterangan() {
        return "Suhu: " + suhu;
    }

    @Override
    public Menu salin(int jumlah) {
        return new Minuman(getId(), getNama(), getHarga(), jumlah, suhu);
    }
}
