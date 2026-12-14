package com.tfg.hilo;

// B) El mismo bucle, pero el hilo espera 3 segundos antes de terminar.
public class ConPausa {
    public static void main(String[] args) throws InterruptedException {
        long suma = 0;
        for (long i = 0; i < 3_000_000_000L; i++) {
            suma += i * 2;
        }
        System.out.println("Resultado: " + suma);
        Thread.sleep(3000); // así el hilo sigue vivo cuando JoularJX hace el reparto
    }
}
