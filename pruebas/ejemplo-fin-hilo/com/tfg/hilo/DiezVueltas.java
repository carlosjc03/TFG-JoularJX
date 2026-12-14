package com.tfg.hilo;

// C) El mismo bucle 10 veces seguidas (~10 s). El hilo termina en cuanto acaba.
public class DiezVueltas {
    public static void main(String[] args) {
        long suma = 0;
        for (int vuelta = 0; vuelta < 10; vuelta++) {
            for (long i = 0; i < 3_000_000_000L; i++) {
                suma += i * 2;
            }
        }
        System.out.println("Resultado: " + suma);
    }
}
