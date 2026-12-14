package com.tfg.fallo;

/**
 * Cálculo sencillo que se carga como clase oculta desde EjemploFallo.
 * No se usa nunca directamente como clase normal.
 */
public class Calculo {

    public static long calcular(long n) {
        long s = 0;
        for (long i = 0; i < n; i++) {
            s += (i * i) % 7;
        }
        return s;
    }
}
