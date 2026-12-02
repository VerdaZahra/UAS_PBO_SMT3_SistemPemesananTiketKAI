package com.kai.model;

public class KeretaLuxury extends Kereta {

    private String layananSleeper;
    private boolean aksesLounge;

    public KeretaLuxury() {
        super();
    }

    public KeretaLuxury(String namaKereta, String stasiunAsal, String stasiunTujuan,
                        String waktuBerangkat, String waktuTiba, String durasi, double hargaDasar,
                        String layananSleeper, boolean aksesLounge) {
        super(namaKereta, stasiunAsal, stasiunTujuan, waktuBerangkat, waktuTiba, durasi, hargaDasar);
        this.layananSleeper = layananSleeper;
        this.aksesLounge = aksesLounge;
    }

    public String getLayananSleeper() {
        return layananSleeper;
    }

    public void setLayananSleeper(String layananSleeper) {
        this.layananSleeper = layananSleeper;
    }

    public boolean isAksesLounge() {
        return aksesLounge;
    }

    public void setAksesLounge(boolean aksesLounge) {
        this.aksesLounge = aksesLounge;
    }

    @Override
    public double hitungHargaTotal() {
        return getHargaDasar() * 1.5;
    }

    @Override
    public String getJenisKereta() {
        return "Luxury";
    }

    @Override
    public String getInfoFasilitas() {
        return layananSleeper + (aksesLounge ? ", Akses Lounge" : ", Tanpa Akses Lounge");
    }
}