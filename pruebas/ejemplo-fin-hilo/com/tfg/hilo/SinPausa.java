package com.tfg.hilo;

// A) El mismo bucle que el ejemplo básico (~1 s). El hilo termina en cuanto acaba.
public class SinPausa {
    public static void main(String[] args) {
        long suma = 0;
        for (long i = 0; i < 3_000_000_000L; i++) {
            suma += i * 2;
        }
        System.out.println("Resultado: " + suma);
    }
}
