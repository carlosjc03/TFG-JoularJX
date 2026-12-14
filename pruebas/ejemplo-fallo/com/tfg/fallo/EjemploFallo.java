package com.tfg.fallo;

import java.io.InputStream;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Reproduce el fallo de JoularJX 3.1.0 con los métodos de clases ocultas.
 *
 * Durante 10 segundos repite el mismo cálculo en dos sitios: en una clase
 * normal (calcularNormal) y en una clase oculta, que es un tipo de clase que
 * la JVM crea mientras el programa se ejecuta y cuyo nombre lleva una barra.
 * Java usa este tipo de clases por dentro, por ejemplo, para las lambdas y
 * para la reflexión, que es de donde salían en el banco de pruebas.
 */
public class EjemploFallo {

    public static void main(String[] args) throws Throwable {
        // 1. Leer los bytes de Calculo.class, que se compila como una clase normal
        byte[] bytes;
        try (InputStream in = EjemploFallo.class.getResourceAsStream("Calculo.class")) {
            bytes = in.readAllBytes();
        }

        // 2. Cargar esos bytes como clase oculta. La JVM le pone un nombre con barra
        MethodHandles.Lookup lookup = MethodHandles.lookup().defineHiddenClass(bytes, true);
        Class<?> oculta = lookup.lookupClass();
        System.out.println("Nombre de la clase oculta: " + oculta.getName());

        MethodHandle calcularOculto = lookup.findStatic(oculta, "calcular",
                MethodType.methodType(long.class, long.class));

        // 3. Repetir los dos cálculos durante 10 segundos
        long fin = System.currentTimeMillis() + 10_000;
        long resultado = 0;
        while (System.currentTimeMillis() < fin) {
            resultado += calcularNormal(2_000_000);
            resultado += (long) calcularOculto.invokeExact(2_000_000L);
        }

        // Se imprime el resultado para que la JVM no se salte los cálculos
        System.out.println("Resultado: " + resultado);
    }

    /** El mismo cálculo que Calculo.calcular, pero en una clase normal. */
    static long calcularNormal(long n) {
        long s = 0;
        for (long i = 0; i < n; i++) {
            s += (i * i) % 7;
        }
        return s;
    }
}
