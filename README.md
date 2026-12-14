# JoularJX — Apuntes

## Qué es JoularJX

Es un agente de Java que se engancha al programa cuando lo arrancamos y nos dice **cuánta energía consume cada método**, sin tener que tocar el código para nada
## Por qué en Linux y no en Windows

Porque en Windows hace falta un driver + un programa intermedio (Scaphandre / WinPowerMonitor) para leer la energía de la CPU, y ese driver tiene un bug conocido con procesadores AMD Ryzen (issue abierto en su GitHub desde 2025 https://github.com/joular/WinPowerMonitor/issues/2 ). En Linux, el propio kernel expone la energía directamente vía RAPL, sin necesitar nada de eso.

## Estructura de carpetas del TFG

Así está organizado todo:

```
tfg/
├── joularjx-tool/                    → la herramienta JoularJX
│                                       Solo se ha cambiado UNA línea de su código (el arreglo del
│                                       fallo, ver "Fallo de JoularJX 3.1.0..."). El pom.xml no se toca.
│                                       Aquí vive el jar del agente: target/joularjx-3.1.0.jar
│
├── pruebas/                          → todo el código que medimos
│   ├── ejemplo-basico/               → la prueba de verificación del entorno
│   │   ├── com/tfg/pruebas/          → Ejemplo.java (+ .class al compilar)
│   │   ├── config.properties         → con filter-method-names=com.tfg.pruebas
│   │   └── joularjx-result/          → resultados de esta prueba (ignorado por Git)
│   │
│   ├── ejemplo-fin-hilo/             → comprueba qué pasa con el último segundo de un hilo
│   │   ├── com/tfg/hilo/             → SinPausa.java, ConPausa.java y DiezVueltas.java
│   │   ├── config.properties         → con filter-method-names=com.tfg.hilo
│   │   └── joularjx-result/          → resultados de esta prueba (ignorado por Git)
│   │
│   ├── ejemplo-fallo/                → ejemplo que reproduce el fallo de JoularJX 3.1.0
│   │   ├── com/tfg/fallo/            → Calculo.java y EjemploFallo.java (+ .class al compilar)
│   │   ├── config.properties         → con filter-method-names=com.tfg.fallo
│   │   ├── joularjx-3.1.0-original.jar → copia del jar de JoularJX SIN arreglar
│   │   └── joularjx-result/          → resultados de esta prueba (ignorado por Git)
│   │
│   └── jackson-gson-benchmark/       → el proyecto real del TFG
│       ├── pom.xml                   → dependencias (Jackson, Gson, JMH) + plugins
│       ├── config.properties         → con filter-method-names=com.tfg.jsonbench
│       ├── src/main/java/com/tfg/jsonbench/
│       │   ├── Persona.java          → objeto de datos común
│       │   ├── jackson/JacksonBenchmark.java
│       │   └── gson/GsonBenchmark.java
│       ├── target/                   → lo que genera Maven (ignorado por Git)
│       └── joularjx-result/          → resultados de los benchmarks (ignorado por Git)
│
├── resultados/                       → copia de las mediciones BUENAS, organizadas
│                                       y con nombres legibles
│
├── 00-PhDTFMTFG-LaTeX-Template-UAH-v4.2.4h/  → plantilla LaTeX de la UAH
└── README.md                         → este documento
```

Cada proyecto que se quiera medir vive en su propia carpeta dentro de `pruebas/`, y cada uno lleva **su propio `config.properties`** (con su filtro ajustado a su paquete). Así no hay que estar cambiando el filtro cada vez que se salta de un proyecto a otro.

## Requisitos

- Ubuntu/Debian (o derivado)
- Kernel 5.11 o superior (para que RAPL funcione bien en Ryzen)
- CPU Intel o AMD Ryzen (o más nuevo)

Comprobar el kernel con:

```bash
uname -r
```

## Ver las características del equipo (para la tabla del entorno de la memoria)

Comandos para sacar todos los datos del equipo y del software que van en la tabla del "Entorno experimental" (capítulo 3 de la memoria). No hace falta `sudo`. Si algún día se cambia algo (se actualiza Java, el kernel, etc.), volver a ejecutarlos y actualizar la tabla.

```bash
echo "== CPU"; LC_ALL=C lscpu | grep -E "Model name|^CPU\(s\)|Thread\(s\) per core|Core\(s\) per socket|max MHz|min MHz"
echo "== RAM"; free -h | head -2
echo "== Sistema"; grep PRETTY_NAME /etc/os-release
echo "== Kernel"; uname -r
echo "== Java"; java -version 2>&1
echo "== Maven"; mvn -version 2>&1 | head -1
echo "== Controlador de frecuencia"; cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_driver
echo "== RAPL (dominios)"; for f in /sys/class/powercap/*/name; do echo "$f: $(cat $f)"; done
echo "== Versiones del pom"; grep -A1 -E "<artifactId>(jackson-databind|gson|jmh-core)</artifactId>" ~/Escritorio/tfg/pruebas/jackson-gson-benchmark/pom.xml
```

El `LC_ALL=C` del primero es para que `lscpu` responda en inglés: en español no encuentra "Model name" y no sale el modelo de la CPU.

**Qué salió en este portátil (diciembre 2026):**

- CPU: AMD Ryzen 7 5800H (Zen 3), 8 núcleos y 16 hilos, de 0,4 a 4,46 GHz. Controlador de frecuencia `amd-pstate-epp`.
- RAM: 16 GB (el sistema muestra 15 GiB).
- Ubuntu 24.04.4 LTS, kernel 6.8.0-151-generic.
- Java: OpenJDK 25.0.4 LTS (Eclipse Temurin). Maven 3.8.7.
- JoularJX 3.1.0, JMH 1.37, Jackson 2.18.2, Gson 2.11.0.

**Los dominios RAPL:** salen dos líneas, así que hay **dos dominios**:

- `intel-rapl:0` → `package-0`: el procesador entero.
- `intel-rapl:0:0` → `core`: solo los núcleos (su consumo ya va incluido dentro de `package-0`).

No hay dominio de RAM (`dram`) ni de todo el sistema (`psys`), que es lo normal en AMD. Por eso JoularJX solo lee `package-0` (lo comprobamos en su código, `RaplLinux.java`: si no hay `psys`, lee `package-0` y, solo si existe, la RAM). Que se llame `intel-rapl` aunque el procesador sea AMD es normal: el kernel usa ese nombre para los dos.

### El perfil de energía (comprobar SIEMPRE antes de medir)

El portátil tiene tres perfiles de energía: ahorro de energía, equilibrado y rendimiento. Cambian cuánta potencia puede usar el procesador, así que si unas pruebas se hacen en un perfil y otras en otro, los julios no se pueden comparar. **Todas las mediciones se hacen en "Equilibrado" y con el portátil enchufado.**

Ojo: normalmente lo tenemos en "Ahorro de energía", así que hay que cambiarlo antes de cada tanda.

```bash
powerprofilesctl get                       # tiene que salir: balanced
cat /sys/firmware/acpi/platform_profile    # tiene que salir: balanced
cat /sys/class/power_supply/*/online       # tiene que salir un 1 (enchufado)
```

Si no sale `balanced`, se cambia con `powerprofilesctl set balanced` o desde el menú de arriba a la derecha → "Modo de energía" → "Equilibrado".

No confundir con el `powersave` que sale en `scaling_governor`: ese es un ajuste interno del controlador de la CPU que significa "el procesador decide su frecuencia solo", no "ahorro de energía". No hay que tocarlo.

## Paso 1: instalar lo básico

Java, Maven y git, todo de una:

```bash
sudo apt update && sudo apt upgrade -y
sudo apt install openjdk-25-jdk maven git acl -y
```

Comprobar que se instaló bien:

```bash
java -version
mvn -version
```

(Con Java 25 vamos sobrados, JoularJX solo pide 11+.)

## Paso 2: clonar y compilar JoularJX

```bash
cd ~/Escritorio
git clone https://github.com/joular/joularjx.git
cd joularjx
mvn clean install
```

Si al final sale `BUILD SUCCESS`, perfecto. El jar se genera en `target/joularjx-3.1.0.jar` (el número de versión puede variar, mirar dentro de `target/` con `ls target/` si no coincide).

## Paso 3: comprobar que RAPL funciona ANTES de meternos con Java

Esto ahorra media hora de frustración si algo va mal más adelante. Sin instalar nada de Java, solo mirando si el kernel lee energía real:

```bash
sudo cat /sys/class/powercap/intel-rapl:0/energy_uj
```

Esperar 2 segundos y volver a ejecutar el mismo comando. Si el número ha subido, RAPL funciona de verdad y podemos seguir tranquilos.

### Dar permiso de lectura para no usar sudo (permanente)

Desde 2020, el fichero `energy_uj` solo lo puede leer root (por el ataque Platypus: a partir de esos valores se podían deducir claves de cifrado). Por eso, sin hacer nada, hay que ejecutar todo con `sudo`, y eso tiene dos problemas: es mala práctica, y todo lo que escribe JoularJX queda a nombre de root.

Antes se usaba `setfacl`, pero se perdía al reiniciar. La solución buena (la que usamos ahora) es crear un grupo `powercap`, meter a nuestro usuario en él y añadir una regla de udev para que, cada vez que arranca el PC, el sistema dé permiso de lectura de `energy_uj` a ese grupo. Así:

- Funciona siempre, también después de reiniciar.
- No hace falta `sudo` para ejecutar JoularJX.
- El fichero NO queda abierto a cualquier usuario (solo a los del grupo), que es lo que se quería evitar con lo de Platypus.

Se hace una sola vez:

```bash
sudo groupadd powercap
sudo usermod -aG powercap $USER
echo 'SUBSYSTEM=="powercap", ACTION=="add", RUN+="/bin/chgrp powercap /sys%p/energy_uj", RUN+="/bin/chmod g+r /sys%p/energy_uj"' | sudo tee /etc/udev/rules.d/99-powercap.rules
```

Después **reiniciar el PC** (para que se aplique la regla y el usuario entre en el grupo).

Comprobar que ha funcionado:

```bash
groups                                            # tiene que salir powercap
ls -l /sys/class/powercap/intel-rapl:0/energy_uj  # tiene que salir: -r--r----- 1 root powercap ...
cat /sys/class/powercap/intel-rapl:0/energy_uj    # tiene que salir un número SIN pedir sudo
```

Si alguna vez hay que deshacerlo: borrar `/etc/udev/rules.d/99-powercap.rules` y reiniciar.

A partir de aquí, **ningún comando de java lleva `sudo`**.

## Paso 4: configurar el filtro (config.properties)

El fichero `config.properties` está en la raíz del repo (`joularjx/config.properties`). Dentro tiene una línea que dice `filter-method-names=Package`, que es un placeholder de ejemplo, no algo real. Hay que cambiarla por el nombre de nuestra clase o paquete real, si no, la carpeta de resultados filtrados (`app/`) sale vacía.

Para la prueba con `Test.java` (sin paquete):

```bash
sed -i 's/filter-method-names=Package/filter-method-names=Test/' config.properties
```

**Importante:** cuando montemos el proyecto de verdad (Jackson/Gson), cambiar `Test` por el paquete real del proyecto (por ejemplo `com.tfg.jsonbench`). Esto **solo se hace una vez** por proyecto, no hace falta repetirlo en cada ejecución.

## Paso 5: probar con un programa mínimo

Crear un `Test.java` cualquiera que tarde un poco en ejecutarse (para que dé tiempo a medir algo):

```bash
nano Test.java
```

Pegar codigo de ejemplo:

```java
public class Test {
    public static void main(String[] args) throws InterruptedException {
        long sum = 0;
        for (long i = 0; i < 5_000_000_000L; i++) {
            sum += i;
        }
        System.out.println("Resultado: " + sum);
    }
}
```

Guardar con `Ctrl+O`, Enter, `Ctrl+X`. Compilar y ejecutar con el agente enganchado:

```bash
javac Test.java
java -javaagent:target/joularjx-3.1.0.jar Test
```

Si todo va bien, sale:

```
Program consumed 37,16 joules
```

## Paso 6: ver los resultados

Cada ejecución crea una carpeta nueva con un timestamp dentro de `joularjx-result/`. Mirar cuál es la más reciente:

```bash
ls joularjx-result/
```

Y dentro de esa carpeta, lo que más nos interesa es esto:

```bash
cat joularjx-result/CARPETA_QUE_HAYA_SALIDO/app/total/methods/joularJX-*-filtered-methods-energy.csv
```

(Cambiar `CARPETA_QUE_HAYA_SALIDO` por el nombre real que haya salido en el `ls` de arriba.)

Debería salir:

```
Test.main,34.4440
```

Eso es: el método, y los julios que ha consumido

### Qué carpetas hay ahí dentro

- `app/total/methods/` → consumo total de NUESTRO código, ya filtrado. **En teoría esta es la que más vamos a usar.**
- `all/total/methods/` → consumo de TODO, incluido lo del JDK por debajo.
- `runtime/` → el consumo del último segundo, que se reescribe cada segundo mientras se ejecuta el programa (para verlo en directo). En nuestros proyectos ya no se genera.
- `evolution/` → un CSV por método con su consumo en cada segundo, con marca de tiempo.
- `calltrees/` → consumo por árbol de llamadas completo, no solo método suelto.

## El flujo que vamos a repetir siempre (guardar esto)

Cada vez que queramos medir algo nuevo, en el 90% de los casos solo hace falta esto:

```bash
# 0. Situarse en la carpeta del proyecto que se va a medir
cd ~/Escritorio/tfg/pruebas/EL_PROYECTO

# 1. Compilar el código (solo si se ha cambiado)
javac com/ruta/TuClase.java
# o si es un proyecto Maven completo:
mvn clean package

# 2. Ejecutar con el agente
#    - Clase suelta: el agente va en el comando
java -javaagent:$HOME/Escritorio/tfg/joularjx-tool/target/joularjx-3.1.0.jar com.paquete.TuClase
#    - Proyecto JMH: el agente ya va dentro del código (@Fork), así que solo:
java -jar target/benchmarks.jar

# 3. Mirar los resultados (carpeta más reciente)
cat joularjx-result/$(ls -t joularjx-result/ | head -1)/app/total/methods/joularJX-*-filtered-methods-energy.csv
```

Dos cosas que solo se hacen UNA VEZ por proyecto, no en cada ejecución:
- Copiar el `config.properties` a la carpeta del proyecto.
- Ajustar su `filter-method-names` al paquete de ese proyecto.

## Crear una clase de prueba con paquete (para probar el filtro tipo com.tfg.xxx)

Esto es útil para practicar el filtro `filter-method-names` tal y como se usará luego con Jackson/Gson (que sí van a tener paquete), en vez de una clase suelta como `Test.java`.

Esta prueba vive en `~/Escritorio/tfg/pruebas/ejemplo-basico/`. Todos los comandos de esta sección se ejecutan desde ahí.

**Paso 1: crear la carpeta del proyecto y la que refleja el paquete**

El paquete `com.tfg.pruebas` se traduce en la carpeta `com/tfg/pruebas/`. Ojo: son dos cosas distintas — la carpeta del proyecto (`ejemplo-basico/`) y, dentro de ella, el árbol de carpetas del paquete:

```bash
mkdir -p ~/Escritorio/tfg/pruebas/ejemplo-basico
cd ~/Escritorio/tfg/pruebas/ejemplo-basico
mkdir -p com/tfg/pruebas
nano com/tfg/pruebas/Ejemplo.java
```

**Paso 2: pegar esto**

```java
package com.tfg.pruebas;

public class Ejemplo {
    public static void main(String[] args) {
        long suma = 0;
        for (long i = 0; i < 3_000_000_000L; i++) {
            suma += i * 2;
        }
        System.out.println("Resultado: " + suma);
    }
}
```

Guardar (`Ctrl+O`, Enter, `Ctrl+X`).

**Paso 3: compilar desde la raíz del proyecto (desde `ejemplo-basico/`, NO desde dentro de com/tfg/pruebas)**

```bash
javac com/tfg/pruebas/Ejemplo.java
```

Comprobar que se generó el `.class` junto al `.java`:

```bash
ls com/tfg/pruebas/
```

**Paso 4: copiar el config.properties de joularjx a esta carpeta**

JoularJX busca el `config.properties` en el directorio desde donde se lanza `java`. Como el proyecto está fuera de `joularjx-tool/`, necesita aquí su propia copia:

```bash
cp ~/Escritorio/tfg/joularjx-tool/config.properties .
```

**Paso 5: ajustar el filtro al paquete (no solo a la clase)**

```bash
sed -i 's/^filter-method-names=.*/filter-method-names=com.tfg.pruebas/' config.properties
```

**Paso 6: verificar que quedó bien antes de ejecutar (para no fallar a la primera)**

```bash
grep filter-method-names config.properties
```

Debe salir exactamente: `filter-method-names=com.tfg.pruebas`

**Paso 7: ejecutar con el agente, usando el nombre completo con puntos (no la ruta con barras)**

```bash
java -javaagent:$HOME/Escritorio/tfg/joularjx-tool/target/joularjx-3.1.0.jar com.tfg.pruebas.Ejemplo
```

**Paso 8: mirar el resultado (carpeta más reciente, automático)**

```bash
cat joularjx-result/$(ls -t joularjx-result/ | head -1)/app/total/methods/joularJX-*-filtered-methods-energy.csv
```

Debería salir algo como:
```
com.tfg.pruebas.Ejemplo.main,0.0002
```

**Nota sobre los números pequeños:** el valor sale casi 0 (0,0001-0,0002 J) y casi toda la energía (unos 14 J) se la lleva `java.lang.ref.Reference.waitForReferencePendingList`, un hilo interno de Java. Antes pensábamos que era porque el bucle era demasiado corto para el muestreo, pero **la causa real es otra**: el hilo `main` termina antes de que JoularJX haga el reparto de ese segundo, y JoularJX le da ~0 a un hilo que ya ha terminado. Está explicado en "Por qué el ejemplo básico daba casi 0 J (el último segundo de un hilo se pierde)". Esta prueba sirve para confirmar que todo funciona de punta a punta (compilar → filtro → agente → CSV), no para medir.

## Referencia completa: todas las opciones de config.properties

Cómo cambiar cualquiera de estas: abrir el fichero con `nano config.properties` (o usar `sed -i 's/opcion=valor_viejo/opcion=valor_nuevo/' config.properties`), cambiar el valor a la derecha del `=`, guardar y ya está. Solo hace falta tocarlo al cambiar de proyecto o al querer experimentar con algo, no en cada ejecución.

```properties
# --- Filtrado (la que más vamos a tocar) ---
filter-method-names=Package
# Nombre del paquete o clase tal cual aparece en el código (ej: com.tfg.jsonbench).
# Si no coincide con nada, la carpeta app/ sale vacía.
# Se pueden poner varios separados por coma: filter-method-names=com.tfg.jsonbench,com.tfg.otra

# --- Datos en tiempo real (runtime) ---
save-runtime-data=true
# Escribe en un CSV el consumo del último segundo, y lo vuelve a escribir cada segundo. false = no genera estos ficheros.
# Sirve para ver el consumo en directo mientras se ejecuta el programa, no para analizarlo después.
# En nuestros proyectos: false (explicado más abajo).

overwrite-runtime-data=true
# true = un solo fichero que se sobrescribe cada segundo, así que al final solo queda el último segundo.
# false = un fichero nuevo por segundo (se llena de archivos rápido). Con save-runtime-data=false da igual.

# --- Logging ---
logger-level=INFO
# Valores: OFF, INFO, WARNING, SEVERE. Bajarlo si el terminal se llena de logs.

# --- Evolución del consumo por método ---
track-consumption-evolution=true
# Genera un CSV por método con su consumo en cada segundo (con marca de tiempo). Útil para gráficas de evolución
# y para separar el calentamiento de la medida.
# OJO: con el JoularJX 3.1.0 original falla en nuestros benchmarks. En nuestra copia está arreglado
# (ver "Fallo de JoularJX 3.1.0..." más abajo).

evolution-data-path=evolution
# Carpeta donde se guardan esos CSV de evolución.

# --- Limpieza de datos ---
hide-agent-consumption=true
# true = el hilo del agente no sale en los resultados, PERO su energía no se descuenta: se reparte entre los
# hilos del programa, así que infla un poco el consumo de nuestros métodos.
# false = el agente sale aparte en all/ y no entra en app/.
# En nuestros proyectos: false (explicado más abajo).

# --- Árboles de llamadas ---
enable-call-trees-consumption=true
# Genera un CSV con el consumo total por árbol de llamadas al final de la ejecución. Bueno para encontrar hotspots.
# OJO: con el JoularJX 3.1.0 original, en nuestros benchmarks este CSV no llega a escribirse si
# track-consumption-evolution=true (mismo fallo). En nuestra copia está arreglado (ver más abajo).

save-call-trees-runtime-data=true
# Como save-runtime-data pero para árboles de llamadas: con el overwrite a true, solo queda el último segundo.
# En nuestros proyectos: false.

overwrite-call-trees-runtime-data=true
# Como overwrite-runtime-data pero para árboles de llamadas.

# --- Precisión del muestreo ---
stack-monitoring-sample-rate=10
# Milisegundos entre cada lectura del stacktrace (rango 1-1000).
# Más bajo = más preciso pero más overhead del propio agente.
# Interesante para la sección de "limitaciones": comparar resultados con distintos valores.

# --- Servidores de aplicaciones ---
application-server=false
# Solo ponerlo a true si se corre sobre Spring Boot/Tomcat. Para JMH standalone (nuestro caso), false.

# --- Solo Windows (no aplica en nuestro setup Linux) ---
powermonitor-path=C:\\joularjx\\PowerMonitor.exe

# --- Máquinas virtuales (no aplica salvo que midamos dentro de una VM) ---
vm-monitoring=false
vm-power-path=/tmp/power.csv
vm-power-format=watts
# Formatos soportados: powerjoular (CSV de PowerJoular) o watts (fichero con un solo valor float).

# --- Joular Core (no la necesitamos) ---
# Joular Core es otra herramienta del mismo autor (es la librería que usa PowerJoular) que puede sustituir
# a los métodos de medición propios de JoularJX. OJO: no es una fuente distinta de RAPL: en Linux también
# lee RAPL por powercap (suma los dominios package), según su documentación (github.com/joular/joularcore).
# Aquí no aporta nada, porque JoularJX ya lee RAPL directamente. Por eso en la memoria no se dice
# "otra fuente distinta de RAPL", sino "el uso de Joular Core en lugar de los métodos propios de JoularJX".
joular-core=false
joular-core-ring-buffer=false
joular-core-path=/usr/bin/joularcore
joular-core-parameters=-c cpu -i
joular-core-ringbuffer-path=/dev/shm/joularcorering
```

**En resumen, para este caso (Linux, JMH standalone) cambiamos estas opciones respecto al fichero del repo:**
- `filter-method-names` → una vez por proyecto, obligatorio
- `hide-agent-consumption=false`, `save-runtime-data=false` y `save-call-trees-runtime-data=false` → explicado justo debajo
- `stack-monitoring-sample-rate` → opcional, solo si queremos estudiar precisión vs overhead
- El resto se queda como viene en el repo

### Por qué cambiamos esas tres opciones (comprobado en el código de JoularJX)

La documentación solo dice para qué sirve cada opción. Lo que pasa por dentro lo hemos mirado en el código del repo (carpeta `src/main/java/org/noureddine/joularjx/`).

**`hide-agent-consumption=false`**

- La documentación dice que con `true` el consumo del agente "no se reporta". Es verdad, pero eso solo significa que no aparece: su energía no se resta.
- Cómo funciona por dentro (`monitor/MonitoringHandler.java`):
  1. Cada segundo, JoularJX calcula la energía de todo el proceso de la JVM según el % de CPU que ha usado (`calculateProcessCpuEnergy`). El hilo del agente (se llama `JoularJX Agent Computation`) va dentro de ese proceso, así que lo que gasta está incluido.
  2. Esa energía se reparte entre los hilos que han salido en las fotos, según el tiempo de CPU de cada uno (`getThreadsCpuTimePercentage`). A cada hilo le toca: *su tiempo de CPU × energía del proceso / suma del tiempo de CPU de los hilos que salen en las fotos*.
  3. Con `true`, al hacer las fotos se salta el hilo del agente (`sample()`). Entonces el agente no está en esa suma, y los hilos del programa se reparten el 100 % de la energía, incluida la que gastó el agente.
- Ejemplo con números inventados: en un segundo el proceso gasta 10 J. El hilo de `serializar` ha usado 0,95 s de CPU y el del agente 0,05 s.
  - Con `true`: a `serializar` le tocan 0,95 × 10 / 0,95 = **10 J** (incluidos los 0,5 J del agente).
  - Con `false`: a `serializar` le tocan 0,95 × 10 / 1,00 = **9,5 J**, y al agente 0,5 J aparte.
  - Cuánto gasta el agente de verdad lo veremos en las mediciones.
- El total del proceso (el "Program consumed X joules" del log) sale igual en los dos casos. Solo cambia cómo se reparte.
- Con `false`, el agente sale en `all/` con el nombre del método de Java que esté ejecutando al hacer la foto, y en los árboles de llamadas de `all/` con toda su cadena, que pasa por `org.noureddine.joularjx`. En `app/` no entra, porque no es de nuestro paquete.
- Además así vemos una parte del sobrecoste de JoularJX: lo que gasta su propio hilo. Nos sirve para el objetivo del sobrecoste.

**`save-runtime-data=false` y `save-call-trees-runtime-data=false`**

- Con `overwrite-runtime-data=true` (lo que viene por defecto), JoularJX vuelve a escribir el fichero de `runtime/` cada segundo borrando lo anterior (`TRUNCATE_EXISTING` en `result/CsvResultWriter.java`). Al terminar, solo queda el último segundo. Con los árboles de llamadas pasa lo mismo.
- Comprobado en nuestros resultados: `app/runtime/methods/...-filtered-methods-power.csv` tiene una sola línea (`GsonBenchmark.deserializar,3.2670`) y sin marca de tiempo.
- Sirve para ver el consumo en directo mientras el programa se ejecuta, no para analizarlo después. El consumo segundo a segundo, con marcas de tiempo, ya lo da `track-consumption-evolution` (carpeta `evolution/`).
- Con `true`, el agente escribe esos ficheros cada segundo para nada, así que es trabajo que nos ahorramos.

**Cómo aplicarlo** (ya está hecho en los dos proyectos; esto es por si se vuelve a copiar el `config.properties` del repo):

```bash
cd ~/Escritorio/tfg/pruebas/jackson-gson-benchmark   # y lo mismo en ejemplo-basico
sed -i 's/^hide-agent-consumption=.*/hide-agent-consumption=false/; s/^save-runtime-data=.*/save-runtime-data=false/; s/^save-call-trees-runtime-data=.*/save-call-trees-runtime-data=false/' config.properties
grep -E "^(hide-agent-consumption|save-runtime-data|save-call-trees-runtime-data)=" config.properties
```

Tienen que salir las tres a `false`.

**Regla para no liarla con la memoria:** todos los `config.properties` de `pruebas/` (ejemplo-basico, ejemplo-fallo, ejemplo-fin-hilo y jackson-gson-benchmark) son iguales salvo `filter-method-names` (comprobado el 10/12/2026), y el 3.3.2 de la memoria lo dice así. Si para alguna prueba se cambia otra opción (por ejemplo, `stack-monitoring-sample-rate` para probar 1 o 100 ms), hay que contarlo en la memoria donde se describa esa prueba, o cambiar esa frase del 3.3.2. Para comprobar que siguen iguales:

```bash
cd ~/Escritorio/tfg/pruebas
for f in */config.properties; do echo "== $f"; diff <(grep -v '^#' ejemplo-basico/config.properties | grep -v '^\s*$') <(grep -v '^#' $f | grep -v '^\s*$'); done
```

Solo tiene que salir la línea de `filter-method-names` en cada una.

### Fallo de JoularJX 3.1.0 al escribir los ficheros del final (`evolution/` y `calltrees/`)

**Resumen rápido (leer esto primero):**

- **Qué fallaba:** en los benchmarks, JoularJX no guardaba la mayoría de los ficheros de evolución ni los totales por cadena de llamadas, y no avisaba de nada.
- **Por qué:** Java crea algunas clases él solo mientras se ejecuta el programa, y les pone un nombre con una barra (`.../0x...`). JoularJX crea un fichero con el nombre de cada método, y en Linux la barra separa carpetas, así que ese fichero no se puede crear. El error se ignora y JoularJX deja de guardar todo lo que venía detrás.
- **Por qué ahora no falla:** hemos cambiado una línea de JoularJX para que, al hacer el nombre del fichero, cambie la barra por `_`. El método se sigue midiendo igual; solo cambia el nombre de su fichero.
- **Qué no se veía afectado:** los julios por método (`app/total/methods`), que se guardan antes que todo lo demás. Las comparaciones de Jackson y Gson estaban bien.
- **Para qué lo queremos si los julios ya estaban bien:** ver "¿Para qué queremos `evolution/` y `calltrees/`?" justo debajo.
- **Dónde está cada cosa:** "Cómo nos dimos cuenta" justo debajo; "Qué es un método con barra (explicado fácil)" para entenderlo; "Por qué pasa" con el detalle del código; "Reproducir el fallo..." y "El arreglo..." con los comandos.

**Cómo nos dimos cuenta:**

1. Al decidir las opciones del `config.properties`, quisimos comprobar con datos reales qué ficheros genera JoularJX (por ejemplo, que `runtime/` solo guarda el último segundo). Para eso miramos la carpeta de una ejecución reciente (`10191-1796742410410`, Gson deserializar).
2. Ahí vimos que faltaban ficheros: `app/evolution/` vacía, `all/evolution/` a medias y nada en `total/calltrees/`. En el ejemplo básico, en cambio, salían todos.
3. Contamos los ficheros de todas las ejecuciones (comando en "Comprobar cualquier ejecución", más abajo): en las de agosto estaba todo; en las de noviembre y diciembre faltaba casi todo.
4. Revisando el código de JoularJX (`ShutdownHandler.java`, con ayuda de un asistente de IA) encontramos el orden en que guarda los ficheros y el `catch` que ignora los errores. En los resultados vimos que se cortaba justo en el primer método con barra.
5. Lo reprodujimos con un ejemplo hecho a propósito (`ejemplo-fallo`), que falla siempre, y comprobamos el arreglo primero en ese ejemplo y después en un benchmark de Gson.

**¿Para qué queremos `evolution/` y `calltrees/`?**

Los julios con los que comparamos Jackson y Gson salen de `app/total/methods`, y eso siempre estuvo bien. `evolution/` y `calltrees/` no hacen falta para la comparación básica, pero sirven para ir un poco más allá. **Decidido: los vamos a usar en el capítulo de resultados**, siempre que salgan gráficas o explicaciones con sentido:

- **`evolution/`:** el consumo de cada método segundo a segundo, con la hora. Sirve para hacer gráficas de cómo va el consumo durante la prueba y, si se quiere, para sumar solo los segundos de la medición, dejando fuera el arranque de la JVM y el calentamiento. Todavía no está decidido si lo haremos así o si dividimos el total entre todas las operaciones, calentamiento incluido (lo de "Cómo fijar el número de operaciones con JMH"). Se decide al escribir la integración de JMH y JoularJX en la memoria.
- **`calltrees/`:** el consumo por cadena de llamadas (quién llamó a quién hasta llegar al método). `all/total/methods` le da cada julio al último método de la cadena (`HashMap.getNode`, `String.hashCode`...), que dice dónde se gasta pero no para qué: `HashMap.getNode` puede venir de leer el texto del JSON o de rellenar los campos. Con `calltrees/` se puede sumar todo lo que cuelga, por ejemplo, de `readIntoField` (Gson rellenando campos por reflexión) y decir "el X % de la energía de Gson al deserializar se va en rellenar campos". Sirve para explicar por qué una librería gasta más que la otra.
- **`evolution/`, más usos:** comprobar que durante la medición el consumo de cada segundo es parecido (si lo es, la medición es estable).
- Además, que JoularJX pierda ficheros sin avisar es un resultado en sí mismo: el TFG evalúa la herramienta, y esto dice algo de lo fiable que es.

**Qué pasa:** en los resultados de los benchmarks faltan ficheros. En `app/evolution/` no hay nada, en `all/evolution/` solo hay una parte de los métodos, y en `all/total/calltrees/` y `app/total/calltrees/` no hay ningún CSV. En el ejemplo básico, en cambio, salen todos.

**Por qué pasa** (comprobado en el código y en nuestros resultados):

1. Al terminar el programa, JoularJX escribe los ficheros en este orden (`monitor/ShutdownHandler.java`): el total por método de `all/` y de `app/`; después un CSV de evolución por cada método de `all/`; después los de `app/`; y por último los totales por árbol de llamadas.
2. Cada fichero de evolución se llama como el método: `joularJX-PID-paquete.Clase.metodo-evolution.csv`.
3. Algunos métodos se ejecutan dentro de clases que la JVM crea sobre la marcha mientras el programa funciona (clases ocultas). Su nombre lleva una barra, por ejemplo `java.lang.invoke.LambdaForm$MH/0x000000003c099400.invokeExact_MT`. En nuestros benchmarks salen dentro de la reflexión que usan Gson y Jackson para leer y escribir los campos de los objetos.
4. JoularJX solo cambia `<` y `>` por `_` en el nombre del fichero (`sanitizeMethodName`), pero no la barra. En Linux la barra separa carpetas, así que intenta crear el fichero dentro de una carpeta `...LambdaForm$MH` que no existe, y falla.
5. Ese error lo recoge un `catch` que envuelve todo el bloque y no avisa de nada. En cuanto falla un fichero, JoularJX deja de escribir todos los que venían detrás: el resto de `all/evolution/`, toda `app/evolution/` y los totales de `calltrees/`.

**Prueba en nuestros resultados** (`jackson-gson-benchmark/joularjx-result/10191-1796742410410/`, Gson deserializar): en `all/evolution/` están exactamente los métodos que van antes de `LambdaForm$MH/0x000000003c099400.invokeExact_MT` en el orden en que JoularJX los recorre (el mismo en que salen en `all/total/methods`), y no está ninguno de los que van detrás. En el ejemplo básico no hay ningún método con barra y salen todos los ficheros.

**Lo que NO afecta:** los totales por método (`all/total/methods` y `app/total/methods`) se escriben antes, así que están bien. Los julios que usamos para comparar Jackson y Gson no cambian.

**Por qué a veces pasa y a veces no:** el fallo solo aparece si en esa ejecución JoularJX ha visto algún método con barra en el nombre.
- En el ejemplo básico (un bucle sencillo) no hay ninguno, así que siempre salen todos los ficheros.
- En los benchmarks de agosto tampoco salió ninguno (comprobado en `14700-1787756605247`), y por eso esas ejecuciones están completas. En los de noviembre y diciembre sí salen (`LambdaForm$MH/...`, unos 20-30 J en Gson deserializar). No sabemos seguro qué cambió entre unas y otras (puede ser cómo compiló el JIT esa vez o una actualización de Java), pero da igual: en cuanto aparece uno, falla.
- No es por usar lambdas: el código de dentro de una lambda Java lo guarda como un método normal de nuestra clase (nombre tipo `lambda$main$0`, sin barra). Lo que importa es que durante la medición se use mucho algo que funcione con clases ocultas; en nuestro caso, Gson rellenando campos por reflexión.
- En Windows pasaría lo mismo, porque la barra también separa carpetas.

**Qué hemos decidido:** arreglarlo en nuestra copia de JoularJX. Solo cambia el nombre de los ficheros que se escriben al final; la medición no se toca. Hay que contarlo en la memoria (dificultades) y comentárselo a la tutora. Se puede avisar al autor en el GitHub del proyecto.

La otra opción era poner `track-consumption-evolution=false`: así los totales de `calltrees/` sí se escriben, pero nos quedamos sin la evolución por segundos.

Comprobado en la versión 3.1.0, que es la última del repo (commit `c5e606d`, del 10/02/2026).

### Qué es la reflexión (explicado fácil)

- **Código normal:** cuando escribimos `persona.setNombre("Ana")`, ya sabemos que existe la clase `Persona` y que tiene ese método. El compilador lo comprueba antes de ejecutar nada.
- **El problema de Gson y Jackson:** se escribieron sin conocer nuestra clase `Persona`. Aun así, cuando hacemos `gson.fromJson(json, Persona.class)`, Gson tiene que crear una `Persona` y rellenar sus campos con lo que pone el JSON.
- **La solución es la reflexión:** mientras el programa se ejecuta, Gson le pregunta a Java "¿qué campos tiene esta clase?". Java le devuelve la lista (`nombre`, `edad`, `aficiones`...), y Gson, para cada clave del JSON, busca el campo con el mismo nombre y le pone el valor (`campo.set(persona, "Ana")`). Es decir, el programa consulta y modifica clases que no conocía, por su nombre, sin tenerlo escrito en el código.
- **Ejemplo de andar por casa:** el código normal es como ir a la cocina de tu casa, que ya sabes dónde está. La reflexión es como llegar a una casa que no conoces, pedir el plano y buscar la cocina en el plano.
- **Gson** lee y escribe los atributos directamente (incluidos los privados) y **Jackson** usa por defecto los métodos get y set (está en el capítulo 2 de la memoria). Las dos lo hacen con reflexión.
- **Se usa en los dos sentidos:** al serializar (objeto → JSON) para leer el valor de cada campo, y al deserializar (JSON → objeto) para ponérselo.
- **Ojo, la clase sí la recibe:** cuando llamamos a `gson.fromJson(json, Persona.class)` le pasamos la clase como un dato más. Lo que Gson no tiene es código escrito para `Persona`: su código es el mismo para cualquier clase, y lo que hace con la reflexión es preguntarle a esa clase qué campos tiene.

Ejemplo en código (simplificado, no es el código real de Gson). Fijarse en que no aparece ni `Persona` ni `nombre` en ningún sitio, y aun así funciona con `Persona` y con cualquier otra clase:

```java
// Serializar (objeto → JSON): leer cada campo
for (Field campo : objeto.getClass().getDeclaredFields()) {   // "¿qué campos tiene esta clase?"
    campo.setAccessible(true);                                // aunque sean privados
    json.append(campo.getName()).append(": ").append(campo.get(objeto)); // nombre y valor
}

// Deserializar (JSON → objeto): rellenar cada campo
for (cada clave del JSON, por ejemplo "nombre" con valor "Ana") {
    Field campo = clase.getDeclaredField(clave);              // busca el campo que se llama igual
    campo.setAccessible(true);
    campo.set(objeto, valor);                                 // le pone el valor
}
```

Comparado con el código normal (`persona.setNombre("Ana")`), la diferencia es que ahí la clase y el campo están escritos en el código; con reflexión, el nombre del campo es un texto que se descubre mientras el programa se ejecuta.

**Cómo sabe Gson qué claves tiene el JSON al deserializar** (así funciona `ReflectiveTypeAdapterFactory` de Gson, simplificado):

1. **Una vez por clase**, con reflexión, prepara un diccionario de campos: `"nombre"` → campo `nombre`, `"edad"` → campo `edad`, `"aficiones"` → campo `aficiones`. Lo guarda para no repetirlo.
2. **Lee el texto del JSON de izquierda a derecha**, sin convertirlo antes en un diccionario: ve la `{`, lee una clave (`"nombre"`), la busca en el diccionario de campos, lee el valor (`"Ana"`) y, con reflexión, se lo pone al campo. Repite hasta la `}`. Si una clave no existe en la clase, se la salta.
3. Al serializar recorre ese mismo diccionario de campos: para cada uno escribe su nombre, saca su valor con reflexión y lo escribe.

Esto se ve en nuestros resultados de Gson deserializar (`all/total/methods`), cada método con su paso:
- `JsonReader.doPeek`, `nextNonWhitespace`, `hasNext`, `nextName`, `peek`... → leer el texto del JSON.
- `HashMap.getNode` y `String.hashCode` → buscar cada clave en el diccionario de campos (para buscar en un diccionario hay que calcular el "hash" de la clave).
- `ReflectiveTypeAdapterFactory$2.readIntoField` → leer el valor y ponérselo al campo.
- `LambdaForm$MH/0x...` e `Invokers$Holder` → las piezas internas de la reflexión de Java al poner el valor (las de la barra).

Con `calltrees/` se podrá sumar cuánto se va en cada paso, que es lo que queremos contar en el capítulo de resultados.

- **Lo que tiene que ver con el fallo:** desde Java 18 (JEP 416), la reflexión funciona por dentro con "manejadores de métodos" (method handles), que son como atajos para llamar a un método o tocar un campo. Para que esos atajos vayan rápido, Java crea clases auxiliares ocultas (`LambdaForm$MH/0x...`), y esas son las que llevan la barra en el nombre.

### Qué es un "método con barra" (explicado fácil)

1. **Cómo llama JoularJX a cada método:** con su nombre completo, `paquete.Clase.metodo`. Por ejemplo, `com.tfg.fallo.EjemploFallo.calcularNormal`. Con ese nombre hace también el nombre del fichero de evolución.
2. **Las clases normales:** son las que alguien escribe en un `.java` (las nuestras, las de Gson, las de Jackson...). Su nombre nunca lleva barra.
3. **Las clases ocultas:** Java también crea clases él solo mientras el programa se ejecuta, que nadie ha escrito en ningún `.java`. Para que no se confundan con las normales, les pone un nombre con una barra y un número, por ejemplo `Calculo/0x0000000062049c00`. El número solo sirve para que cada una tenga un nombre distinto. Esto viene de Java 15 (JEP 371, https://openjdk.org/jeps/371), y la propia documentación de Java avisa de que el nombre lleva una barra y de que los programas que no lo tengan en cuenta pueden fallar.
4. **De dónde salen en nuestro banco de pruebas:** de la reflexión. Gson y Jackson no conocen nuestra clase `Persona` de antemano, así que, para rellenar sus campos con lo que leen del JSON, la miran mientras el programa se ejecuta ("qué campos tiene") y los rellenan uno a uno. Eso es la reflexión. Desde Java 18 (JEP 416, https://openjdk.org/jeps/416), Java la hace por dentro con unos "manejadores de métodos" (method handles), y para ellos crea clases ocultas auxiliares, que se llaman `java.lang.invoke.LambdaForm$MH/0x...`. `LambdaForm` es solo el nombre que Java da a esas piezas internas: no son de Gson ni de Jackson ni nuestras.
5. **Qué tiene que ver con JoularJX:** para cada foto (cada 10 ms) el hilo se para en el siguiente punto de control, y la foto apunta el método en el que está. Esos métodos auxiliares también tienen puntos de control (por ejemplo, al terminar), y Gson los llama millones de veces mientras rellena campos, así que a veces la parada cae dentro de uno de ellos y el método que está arriba de la pila es uno de esos `LambdaForm$MH/0x...`. JoularJX lo apunta como un método más y, al terminar, intenta guardar un fichero con ese nombre. La barra se interpreta como carpeta, el fichero no se puede crear y, como el error se ignora, deja de guardar todo lo que venía detrás.

Ejemplo de andar por casa: es como guardar un documento por cada persona con su nombre. Si alguien se llama "AC/DC", el ordenador entiende que "AC" es una carpeta y "DC" el documento de dentro, y como la carpeta "AC" no existe, no lo puede guardar.

Qué está comprobado y qué no:
- **Comprobado en nuestro equipo:** que faltan los ficheros, que los métodos que fallan llevan barra, que un fichero con barra no se puede crear (`touch`), y que con el arreglo salen todos (ejemplo `ejemplo-fallo` antes y después).
- **Sacado de la documentación oficial de Java:** que las clases ocultas llevan barra en el nombre (JEP 371), que el propio Java las usa para las lambdas y los LambdaForm (JEP 371) y que la reflexión funciona con method handles desde Java 18 (JEP 416).
- **Un detalle por si preguntan:** el JEP 371 dice que los métodos de clases ocultas no se muestran en las trazas de pila "por defecto". Eso se refiere sobre todo a las trazas de los errores (excepciones). En las muestras que toma JoularJX (`Thread.getAllStackTraces()`) sí aparecen: lo hemos visto en nuestros resultados y en `ejemplo-fallo`.
- **Muy probable, pero no demostrado directamente:** que los `LambdaForm$MH` de nuestro banco de pruebas salen de la reflexión de Gson y Jackson. Aparecen justo junto a `ReflectiveTypeAdapterFactory$2.readIntoField`, que es donde Gson rellena los campos.
- **No lo sabemos:** por qué en agosto no salían.

### Reproducir el fallo con un ejemplo propio (`pruebas/ejemplo-fallo/`)

Para comprobar que no es casualidad, hicimos un ejemplo desde cero que provoca el fallo siempre:

- `com/tfg/fallo/Calculo.java`: un cálculo sencillo (un bucle).
- `com/tfg/fallo/EjemploFallo.java`: durante 10 s repite el mismo cálculo en una clase normal (`calcularNormal`) y en una clase oculta creada a propósito con `defineHiddenClass` a partir de `Calculo.class`. La JVM le pone a la clase oculta un nombre con barra, por ejemplo `com.tfg.fallo.Calculo/0x000000001b049c00`. Java usa este tipo de clases por dentro (lambdas, reflexión), que es de donde salían en el banco de pruebas.
- `config.properties`: el del ejemplo básico, con `filter-method-names=com.tfg.fallo`.
- `joularjx-3.1.0-original.jar`: copia del jar de JoularJX SIN arreglar, para poder comparar.

Cómo se montó y se ejecutó (el jar original hay que copiarlo ANTES de arreglar JoularJX):

```bash
mkdir -p ~/Escritorio/tfg/pruebas/ejemplo-fallo/com/tfg/fallo
cd ~/Escritorio/tfg/pruebas/ejemplo-fallo
cp ~/Escritorio/tfg/joularjx-tool/target/joularjx-3.1.0.jar joularjx-3.1.0-original.jar
# crear Calculo.java y EjemploFallo.java dentro de com/tfg/fallo/
cp ../ejemplo-basico/config.properties .
sed -i 's/^filter-method-names=.*/filter-method-names=com.tfg.fallo/' config.properties
javac com/tfg/fallo/*.java
java -javaagent:$HOME/Escritorio/tfg/pruebas/ejemplo-fallo/joularjx-3.1.0-original.jar com.tfg.fallo.EjemploFallo
r=$(ls -td joularjx-result/*/ | head -1); echo $r
find $r -type f | sort
cat $r/app/total/methods/*.csv
```

Lo que salió con el jar original (ejecución `43326-1796830102656`):
- Solo los dos CSV de `total/methods`. Nada en `evolution/` ni en `calltrees/`.
- En `app/total/methods`: `Calculo/0x000000001b049c00.calcular` con 110,10 J y `calcularNormal` con 111,46 J. Hacen el mismo cálculo y salen casi iguales, así que JoularJX mide bien ese método: lo que falla es guardar sus ficheros.
- El log dice igualmente `Energy consumption of methods and filtered methods written to files`. El error no se avisa en ningún sitio.

### El arreglo (una línea) y cómo comprobarlo

**Qué cambia exactamente** (`monitor/ShutdownHandler.java`, línea 115):

- Antes: `return methodName.replaceAll("[<>]", "_");`
- Después: `return methodName.replaceAll("[<>/]", "_");`

Cómo se lee:
- `replaceAll(A, B)` busca en el texto todo lo que encaje con `A` y lo cambia por `B`.
- `[<>]` significa "cualquiera de los caracteres que hay entre los corchetes", es decir, `<` o `>`. Por eso `<init>` (el nombre que Java da a los constructores) se guardaba como `_init_`.
- Hemos metido la barra dentro de los corchetes: `[<>/]`. Ahora también la cambia por `_`, y `LambdaForm$MH/0x...` se guarda como `LambdaForm$MH_0x...`.
- Esta función solo se usa para poner nombre a los ficheros de evolución al terminar, así que la medición no cambia. Es un carácter, pero es lo que hace que JoularJX guarde todos los ficheros.

Comandos:

```bash
cd ~/Escritorio/tfg/joularjx-tool
sed -i 's#"\[<>\]"#"[<>/]"#' src/main/java/org/noureddine/joularjx/monitor/ShutdownHandler.java
grep -n "replaceAll" src/main/java/org/noureddine/joularjx/monitor/ShutdownHandler.java
mvn clean install
```

- El `grep` tiene que mostrar `return methodName.replaceAll("[<>/]", "_");`. Es decir, al construir el nombre del fichero cambia `<`, `>` y `/` por `_`. Antes solo cambiaba `<` y `>`.
- `mvn clean install` tiene que acabar en `BUILD SUCCESS`. Sustituye `target/joularjx-3.1.0.jar`, que es el que usa el `@Fork` del banco de pruebas, así que los benchmarks ya usan la versión arreglada.

Comprobarlo con el mismo ejemplo:

```bash
cd ~/Escritorio/tfg/pruebas/ejemplo-fallo
java -javaagent:$HOME/Escritorio/tfg/joularjx-tool/target/joularjx-3.1.0.jar com.tfg.fallo.EjemploFallo
find $(ls -td joularjx-result/*/ | head -1) -type f | sort
```

Ahora tienen que salir ficheros en `all/evolution/` y `app/evolution/` (uno de ellos `...Calculo_0x....calcular-evolution.csv`, con `_` en vez de la barra) y un CSV en `all/total/calltrees/` y otro en `app/total/calltrees/`.

Comprobado: al recompilar pasaron los 41 tests del propio JoularJX (`Tests run: 41, Failures: 0, Errors: 0`) y en la ejecución `44992-1796830774025` salieron los 12 ficheros, incluido `joularJX-44992-com.tfg.fallo.Calculo_0x0000000062049c00.calcular-evolution.csv`. Los `WARNING: ... sun.misc.Unsafe` que salen al principio de `mvn` son de Maven con Java 25, no de JoularJX, y no afectan.

Comprobado también con el banco de pruebas de verdad (`java -jar target/benchmarks.jar GsonBenchmark.deserializar`, ejecución `45996-1796831150606`): 35 métodos y 35 ficheros en `all/evolution`, 3 en `app/evolution` y los 2 totales de cadenas de llamadas. En esa ejecución salieron dos métodos con barra (`LambdaForm$MH/0x0000000037099400.invokeExact_MT` con 25,98 J y `LambdaForm$MH/0x0000000037099800.invokeExact_MT` con 9,32 J), y sus ficheros se guardaron como `joularJX-45996-java.lang.invoke.LambdaForm$MH_0x0000000037099400.invokeExact_MT-evolution.csv` y el equivalente del otro. Es decir, el arreglo funciona justo con lo que antes fallaba.

### Comprobar cualquier ejecución (¿se guardó todo?)

Cuenta, para cada ejecución, los métodos y los ficheros que se han guardado:

```bash
cd ~/Escritorio/tfg/pruebas/jackson-gson-benchmark/joularjx-result
for d in */; do
  echo "$d → métodos en all/total: $(cat ${d}all/total/methods/*.csv 2>/dev/null | wc -l) | ficheros en all/evolution: $(ls ${d}all/evolution 2>/dev/null | wc -l) | en app/evolution: $(ls ${d}app/evolution 2>/dev/null | wc -l) | totales de calltrees: $(ls ${d}all/total/calltrees ${d}app/total/calltrees 2>/dev/null | grep -c '\.csv')"
done
```

Si se guardó todo: los dos primeros números son iguales, `app/evolution` no está a 0 y hay 2 totales de calltrees (los totales de calltrees son lo último que se escribe, así que si están, se escribió todo).

Para ver si en una ejecución salió algún método con barra:

```bash
grep "/" CARPETA/all/total/methods/*.csv
```

Para volver a la versión sin arreglar, o se usa `joularjx-3.1.0-original.jar` en el `-javaagent`, o se deshace el cambio y se recompila:

```bash
cd ~/Escritorio/tfg/joularjx-tool
sed -i 's#"\[<>/\]"#"[<>]"#' src/main/java/org/noureddine/joularjx/monitor/ShutdownHandler.java
mvn clean install
```

### Cómo explicarlo (memoria y defensa)

Versión corta, para contarlo de palabra:

> Al revisar los resultados vimos que faltaban ficheros de evolución y de cadenas de llamadas. Revisando el código de JoularJX (con ayuda de un asistente de IA) encontramos la causa, y la comprobamos con un programa mínimo hecho a propósito. Java crea algunas clases mientras se ejecuta el programa, y su nombre lleva una barra. JoularJX guarda un fichero por método con el nombre del método, y en Linux la barra se interpreta como una carpeta, así que el fichero no se puede crear. El error se ignora sin avisar y se dejan de guardar todos los ficheros que venían detrás. Lo arreglamos cambiando la barra por un guion bajo. Los totales por método no se ven afectados, porque se guardan antes.

Si preguntan si afecta a los resultados: no, los julios por método (`app/total/methods`) se guardan antes que todo lo demás.


## Montar el proyecto de Jackson + Gson (dependencias con Maven)

### Qué son estas piezas y por qué

- **Jackson** y **Gson** son las dos librerías que vamos a comparar en el TFG. Las dos hacen lo mismo (convertir objetos Java a JSON y viceversa) pero con arquitecturas internas distintas, por eso interesa medir cuál gasta más energía.
- **JMH (Java Microbenchmark Harness)** NO es una librería de JSON. Es la herramienta que ejecuta el código en bucle de forma controlada y fiable, para que las mediciones sean representativas (con un `main` suelto los números salen como ruido, ver la nota de los números pequeños más arriba).

Estas tres cosas NO se "instalan" como programas sueltos. Se declaran como dependencias en un fichero `pom.xml` y Maven las descarga solo desde Maven Central. El `pom.xml` es el fichero de configuración de Maven: es donde se dice "este proyecto usa Jackson versión X, Gson versión Y, JMH versión Z", y Maven se encarga de bajarlas y meterlas en el classpath. Es lo mismo que hace el propio JoularJX (por eso en el Paso 2 hicimos `mvn clean install`).

### Por qué UN solo proyecto y no dos separados

Aunque comparemos dos librerías, montamos **un único proyecto Maven** con las dos dentro (no un proyecto para Jackson y otro para Gson). Motivos:

- **Mismas condiciones de medición:** las dos corren con el mismo `pom.xml`, mismo `config.properties`, mismo JMH. Si fueran dos proyectos, algo se podría desincronizar (una versión distinta, otra config) y la comparación dejaría de ser justa.
- **No duplicar el pom.xml:** con uno solo, si cambiamos algo (ej. versión de JMH) se cambia una vez, no en dos sitios.
- **JMH está pensado así:** varias clases `@Benchmark` en el mismo proyecto se comparan entre sí en la misma ejecución, y JMH saca ya una tabla comparativa él solo.
- **Más simple para JoularJX:** un solo `filter-method-names=com.tfg.jsonbench` capta las dos clases a la vez, porque están bajo el mismo paquete padre.

### Nota sobre la versión de Java

En la máquina hay Java 25, que es LTS (versión con soporte largo, como la 17 y la 21) pero muy reciente. JoularJX solo pide 11+, así que vale. Si aparece algún fallo raro de compatibilidad con Maven o las librerías, lo primero a probar es cambiar a un JDK LTS más asentado (17 o 21). El `pom.xml` está fijado a compilar con nivel 17 (`maven.compiler.source/target=17`) para ir sobre seguro.

### Paso 1: crear la carpeta del proyecto (una sola, unificada)

```bash
mkdir -p ~/Escritorio/tfg/pruebas/jackson-gson-benchmark
cd ~/Escritorio/tfg/pruebas/jackson-gson-benchmark
```

### Paso 2: crear el pom.xml

```bash
nano pom.xml
```

Pegar esto:

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0">
    <modelVersion>4.0.0</modelVersion>

    <groupId>com.tfg</groupId>
    <artifactId>jsonbench</artifactId>
    <version>1.0</version>
    <packaging>jar</packaging>

    <properties>
        <maven.compiler.source>17</maven.compiler.source>
        <maven.compiler.target>17</maven.compiler.target>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>

    <dependencies>
        <!-- Jackson -->
        <dependency>
            <groupId>com.fasterxml.jackson.core</groupId>
            <artifactId>jackson-databind</artifactId>
            <version>2.18.2</version>
        </dependency>

        <!-- Gson -->
        <dependency>
            <groupId>com.google.code.gson</groupId>
            <artifactId>gson</artifactId>
            <version>2.11.0</version>
        </dependency>

        <!-- JMH -->
        <dependency>
            <groupId>org.openjdk.jmh</groupId>
            <artifactId>jmh-core</artifactId>
            <version>1.37</version>
        </dependency>
        <dependency>
            <groupId>org.openjdk.jmh</groupId>
            <artifactId>jmh-generator-annprocess</artifactId>
            <version>1.37</version>
        </dependency>
    </dependencies>
</project>
```

Guardar (`Ctrl+O`, Enter, `Ctrl+X`).

### Paso 3: descargar las dependencias (esto es el "instalar")

```bash
mvn compile
```

Si sale `BUILD SUCCESS`, ya están Jackson, Gson y JMH descargados y listos, sin haber escrito ni una clase todavía. Es normal que avise `No sources to compile` (aún no hay ningún `.java`, no es un error). Maven las guarda en `~/.m2/repository/` para siempre, disponibles para cualquier proyecto.

### Paso 4: comprobar qué se descargó (opcional)

```bash
mvn dependency:tree
```

Debería listar Jackson, Gson y JMH con sus dependencias internas colgando (jackson-core, jackson-annotations, commons-math3 que usa JMH, etc.).

### Paso 5: copiar el config.properties al proyecto

```bash
cp ~/Escritorio/tfg/joularjx-tool/config.properties .
```

El filtro se ajustará a `com.tfg.jsonbench` en la siguiente sección, cuando ya tengamos las clases escritas.

### Cómo se organiza el código

Un solo proyecto, pero con un subpaquete por librería para tenerlo ordenado:

```
jackson-gson-benchmark/
├── pom.xml
├── config.properties
└── src/main/java/com/tfg/jsonbench/
    ├── jackson/
    │   └── JacksonBenchmark.java    → package com.tfg.jsonbench.jackson;
    └── gson/
        └── GsonBenchmark.java       → package com.tfg.jsonbench.gson;
```

Como los dos subpaquetes cuelgan de `com.tfg.jsonbench`, con poner `filter-method-names=com.tfg.jsonbench` en el config, JoularJX filtra los dos a la vez. Los ficheros `.java` concretos se crean en la siguiente sección.

### Sobre NetBeans / IDEs

No hace falta ningún IDE para nada de esto. Se puede escribir el código en NetBeans, VSCode o lo que sea (por comodidad, autocompletado, etc.), pero **para medir con JoularJX siempre vamos por terminal**, no por el botón "Run" del IDE. Razón: para inyectar el agente hay que añadir el flag `-javaagent:...` a la JVM, y aunque los IDEs permiten poner "VM Options" personalizadas, es un lío extra (rutas raras, el config.properties no siempre se coge de donde esperas) frente a un simple `mvn package` + `java -javaagent:... ClaseMain` en terminal, que es 100% reproducible.

## Dejar preparadas las clases de benchmark (Jackson y Gson con JMH)

### El "fork" de JMH y por qué importa para JoularJX

Cuando ejecutamos un benchmark con JMH, JMH **no mide en el mismo proceso Java desde el que lo lanzamos**. Por defecto arranca un **proceso Java nuevo y separado** (un "fork") y hace las mediciones ahí dentro, a propósito: un proceso limpio y aislado da resultados más fiables.

El problema: el agente JoularJX se engancha con `-javaagent:...` a UN proceso. Si lo enganchamos al proceso principal (el que lanza JMH), el agente no llega al proceso hijo, que es donde JMH mide de verdad. Resultado: JoularJX no captura nada útil.

La solución es decirle a JMH que, al crear el proceso hijo, lo arranque ya con el agente enganchado. Eso se hace con la anotación `@Fork` en cada clase de benchmark:

```java
@Fork(value = 1, jvmArgs = {"-javaagent:/home/carlos/Escritorio/tfg/joularjx-tool/target/joularjx-3.1.0.jar"})
```

Así el `-javaagent` viaja al proceso donde JMH mide de verdad, y JoularJX sí captura el consumo. Este es el único truco fino de todo el montaje.

### Las DOS formas de enganchar el agente (importante para no liarse)

Hay dos maneras de enganchar JoularJX, según el tipo de proyecto. Es el MISMO agente, pero enganchado distinto porque el proceso arranca distinto:

**Forma A — por línea de comandos (para clases sueltas, tipo `Ejemplo.java`)**

El agente se escribe a mano en el comando cada vez que se ejecuta:

```bash
java -javaagent:$HOME/Escritorio/tfg/joularjx-tool/target/joularjx-3.1.0.jar com.tfg.pruebas.Ejemplo
```

Esto sirve cuando el programa es normal (arranca, hace algo, termina). El agente se engancha directo al proceso que arranca.

**Forma B — con la anotación `@Fork` (para proyectos JMH, tipo Jackson/Gson)**

Aquí el agente NO se pone en el comando. El comando es simplemente:

```bash
java -jar target/benchmarks.jar
```

Y el agente va metido DENTRO del código, en la anotación `@Fork` de cada clase de benchmark. Motivo: JMH se va a un proceso hijo a medir (el famoso fork), y si pusiéramos el `-javaagent` en el comando, se engancharía al proceso padre, no al hijo donde se mide de verdad. El `@Fork` es lo que mete el agente en el proceso hijo correcto.

**Regla para saber cuál usar:** ¿es un programa suelto (un `main` normal)? → Forma A (comando). ¿Es un benchmark con JMH? → Forma B (`@Fork` dentro del código).

### ¿Qué clases llevan `@Fork` y cuáles no?

El `@Fork` va en la cabecera (encima del `public class`) de **toda clase que tenga métodos `@Benchmark`**. No en cualquier clase.

- **SÍ lleva `@Fork`:** `JacksonBenchmark`, `GsonBenchmark`, y cualquier clase futura de benchmark que se cree con JMH.
- **NO lleva `@Fork`:** clases normales que no miden nada. Por ejemplo `Persona.java` (es solo el objeto de datos, no un benchmark) no lo lleva. Tampoco la clase suelta `Ejemplo.java` (a esa se le engancha el agente por comando, Forma A).

O sea: `@Fork` = "esta clase mide energía con JMH". Si una clase solo guarda datos o hace utilidades, no lo lleva.

### Cuidado con la ruta escrita a pelo en el @Fork

El `@Fork` tiene la ruta al jar del agente escrita completa y fija:

```java
@Fork(value = 1, jvmArgs = {"-javaagent:/home/carlos/Escritorio/tfg/joularjx-tool/target/joularjx-3.1.0.jar"})
```

Si algún día se mueve la carpeta del TFG a otro sitio, o se abre en otro ordenador, esa ruta dejará de existir y fallará. Por eso, si en el futuro algo peta con el agente en los benchmarks, lo PRIMERO que hay que revisar es que esa ruta del `@Fork` siga apuntando al jar real (comprobar con `ls` esa ruta exacta).

### Paso 1: crear los subpaquetes

```bash
cd ~/Escritorio/tfg/pruebas/jackson-gson-benchmark
mkdir -p src/main/java/com/tfg/jsonbench/jackson
mkdir -p src/main/java/com/tfg/jsonbench/gson
```

### Paso 2: crear una clase de datos común (el objeto que vamos a serializar)

```bash
nano src/main/java/com/tfg/jsonbench/Persona.java
```

```java
package com.tfg.jsonbench;

import java.util.List;

public class Persona {
    public String nombre;
    public int edad;
    public String email;
    public List<String> hobbies;

    public Persona() {}

    public Persona(String nombre, int edad, String email, List<String> hobbies) {
        this.nombre = nombre;
        this.edad = edad;
        this.email = email;
        this.hobbies = hobbies;
    }
}
```

### Paso 3: el benchmark de Jackson

```bash
nano src/main/java/com/tfg/jsonbench/jackson/JacksonBenchmark.java
```

```java
package com.tfg.jsonbench.jackson;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tfg.jsonbench.Persona;
import org.openjdk.jmh.annotations.*;

import java.util.List;
import java.util.concurrent.TimeUnit;

@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@State(Scope.Thread)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 10, time = 1)
@Fork(value = 1, jvmArgs = {"-javaagent:/home/carlos/Escritorio/tfg/joularjx-tool/target/joularjx-3.1.0.jar"})
public class JacksonBenchmark {

    private ObjectMapper mapper;
    private Persona persona;
    private String json;

    @Setup
    public void preparar() throws Exception {
        mapper = new ObjectMapper();
        persona = new Persona("Carlos", 23, "carlos@tfg.com",
                List.of("leer", "correr", "programar"));
        json = mapper.writeValueAsString(persona);
    }

    @Benchmark
    public String serializar() throws Exception {
        return mapper.writeValueAsString(persona);
    }

    @Benchmark
    public Persona deserializar() throws Exception {
        return mapper.readValue(json, Persona.class);
    }
}
```

### Paso 4: el benchmark de Gson (mismo objeto, misma estructura)

```bash
nano src/main/java/com/tfg/jsonbench/gson/GsonBenchmark.java
```

```java
package com.tfg.jsonbench.gson;

import com.google.gson.Gson;
import com.tfg.jsonbench.Persona;
import org.openjdk.jmh.annotations.*;

import java.util.List;
import java.util.concurrent.TimeUnit;

@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@State(Scope.Thread)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 10, time = 1)
@Fork(value = 1, jvmArgs = {"-javaagent:/home/carlos/Escritorio/tfg/joularjx-tool/target/joularjx-3.1.0.jar"})
public class GsonBenchmark {

    private Gson gson;
    private Persona persona;
    private String json;

    @Setup
    public void preparar() {
        gson = new Gson();
        persona = new Persona("Carlos", 23, "carlos@tfg.com",
                List.of("leer", "correr", "programar"));
        json = gson.toJson(persona);
    }

    @Benchmark
    public String serializar() {
        return gson.toJson(persona);
    }

    @Benchmark
    public Persona deserializar() {
        return gson.fromJson(json, Persona.class);
    }
}
```

**Ojo:** en el `@Fork` de las dos clases hay que poner la ruta real al jar del agente.  `/home/carlos/Escritorio/tfg/joularjx-tool/target/joularjx-3.1.0.jar` (de momento asi que es como tengo organizado todo por carpetas, a malas lo puedo comprobanr con ls)

### Paso 5: añadir los plugins al pom.xml

Hacen falta DOS plugins en el `pom.xml`:

1. **`maven-compiler-plugin`** con el procesador de anotaciones de JMH. JMH genera al compilar un índice de todos los `@Benchmark` (un fichero `META-INF/BenchmarkList`). A partir de Java moderno (Java 22+, y desde luego con el 25 que tenemos), el compilador ya NO ejecuta procesadores de anotaciones por defecto, así que hay que activarlo a mano. **Sin esto, al lanzar el jar sale el error `Unable to find the resource: /META-INF/BenchmarkList`** (JMH arranca pero no encuentra ningún benchmark).
2. **`maven-shade-plugin`** para empaquetar todo en un único jar ejecutable (un "uber-jar" que incluye nuestro código + JMH + las librerías dentro). Sin él, `mvn package` genera un jar normal que no sabe arrancar JMH.

Editar el `pom.xml` y añadir este bloque **justo después de** `</dependencies>` (antes de `</project>`). Importante el orden: el compiler primero, el shade después.

```xml
    <build>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
                <version>3.13.0</version>
                <configuration>
                    <annotationProcessorPaths>
                        <path>
                            <groupId>org.openjdk.jmh</groupId>
                            <artifactId>jmh-generator-annprocess</artifactId>
                            <version>1.37</version>
                        </path>
                    </annotationProcessorPaths>
                </configuration>
            </plugin>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-shade-plugin</artifactId>
                <version>3.5.1</version>
                <executions>
                    <execution>
                        <phase>package</phase>
                        <goals><goal>shade</goal></goals>
                        <configuration>
                            <finalName>benchmarks</finalName>
                            <transformers>
                                <transformer implementation="org.apache.maven.plugins.shade.resource.ManifestResourceTransformer">
                                    <mainClass>org.openjdk.jmh.Main</mainClass>
                                </transformer>
                            </transformers>
                        </configuration>
                    </execution>
                </executions>
            </plugin>
        </plugins>
    </build>
```

(Para ver como queda el `pom.xml` entero con todo junto, está montado completo al final de este readme, en el apartado "pom.xml completo de referencia".)

### Paso 6: ajustar el filtro de JoularJX al paquete

```bash
sed -i 's/^filter-method-names=.*/filter-method-names=com.tfg.jsonbench/' config.properties
grep filter-method-names config.properties
```

Debe salir: `filter-method-names=com.tfg.jsonbench` (capta los dos subpaquetes, jackson y gson, a la vez).

### Paso 7: compilar y empaquetar

```bash
mvn clean package
```

Si sale `BUILD SUCCESS`, se genera `target/benchmarks.jar`.

### Paso 8: lanzar los benchmarks

El agente JoularJX ya va inyectado vía el `@Fork` de las clases, así que NO hace falta pasarlo por línea de comandos. Se lanza el jar directamente:

```bash
java -jar target/benchmarks.jar
```

Esto tarda un par de minutos. Por consola se ven muchas iteraciones (`Warmup Iteration 1, 2...` e `Iteration 1, 2...`): es JMH ejecutando cada operación en bucle, primero calentando motores (warmup) y luego midiendo 10 veces para sacar una media fiable. Es normal que salgan tantas. Al final JMH saca una tabla comparando Jackson vs Gson.

### Paso 9: entender los DOS tipos de resultado

Aquí hay que tener clara una cosa que despista mucho: salen **dos resultados distintos que miden cosas diferentes**.

**a) La tabla final de JMH = TIEMPO (velocidad), no energía.** Es la tabla que aparece al final en la consola:

```
Benchmark                                    Mode  Cnt  Score   Error  Units
c.t.j.gson.GsonBenchmark.deserializar        avgt   10  0,484 ± 0,017  us/op
c.t.j.gson.GsonBenchmark.serializar          avgt   10  0,492 ± 0,009  us/op
c.t.j.jackson.JacksonBenchmark.deserializar  avgt   10  0,453 ± 0,003  us/op
c.t.j.jackson.JacksonBenchmark.serializar    avgt   10  0,236 ± 0,003  us/op
```

`us/op` = microsegundos por operación. Cuanto MÁS BAJO, más rápido. Esto mide velocidad, no consumo. No es el objetivo del TFG, pero sí sirve como dato complementario (ver más abajo "Para qué sirve JMH y cómo comparar bien Jackson y Gson").

**b) Los CSV de JoularJX = ENERGÍA (julios).** Esto es lo que de verdad importa para el TFG, y va aparte, en ficheros CSV. Cada benchmark genera su propia carpeta dentro de `joularjx-result/` (así que salen 4 carpetas: gson-serializar, gson-deserializar, jackson-serializar, jackson-deserializar).

### La jerarquía de carpetas de JoularJX (cuál mirar y por qué)

Dentro de cada carpeta de resultado hay MUCHAS subcarpetas. La regla de oro: para el TFG siempre se usa **`app/total/methods/`**. El resto son variantes que no hacen falta (o son para análisis avanzado). Nivel por nivel:

- **`app/` vs `all/`**
  - `app/` → **solo NUESTRO código** (lo que filtramos con `com.tfg.jsonbench`). **Esta es la buena.**
  - `all/` → absolutamente todo, incluido el JDK, JMH y las librerías por debajo. Ensucia la comparación, no la queremos.
- **`total/` vs `runtime/`**
  - `total/` → el consumo **final acumulado** de cada método (un número por método). **Esta es la buena.**
  - `runtime/` → el consumo **del último segundo** (se reescribe cada segundo). Sirve para verlo en directo, no para analizarlo después. En nuestros proyectos ya no se genera (`save-runtime-data=false`). El consumo segundo a segundo con marcas de tiempo está en `evolution/`.
- **`methods/` vs `calltrees/`**
  - `methods/` → consumo por método individual. **Esta es la buena.**
  - `calltrees/` → consumo por árbol de llamadas (A llamó a B llamó a C). Útil para hotspots profundos, pero no para la comparación básica.

En resumen: `app/total/methods/` = "el consumo total de cada uno de mis métodos". Es exactamente lo que compara Jackson vs Gson.

### Paso 10: sacar los julios de las 4 mediciones de golpe

Como cada benchmark está en una carpeta distinta (con nombres tipo `14879-1787756656320`, donde el número de delante es el PID del proceso, no hace falta usarlo), este comando saca directamente solo las 4 líneas que importan, ya limpias:

```bash
cd ~/Escritorio/tfg/pruebas/jackson-gson-benchmark
grep -rh "Benchmark\.\(serializar\|deserializar\)," joularjx-result/*/app/total/methods/joularJX-*-filtered-methods-energy.csv
```

Debería salir algo como:

```
com.tfg.jsonbench.jackson.JacksonBenchmark.serializar,495.5177
com.tfg.jsonbench.jackson.JacksonBenchmark.deserializar,517.3687
com.tfg.jsonbench.gson.GsonBenchmark.serializar,526.7525
com.tfg.jsonbench.gson.GsonBenchmark.deserializar,485.9583
```

Formato de cada línea: `paquete.Clase.metodo,julios`.

### Cómo leer cada CSV (por qué salen 3 líneas y cuál mirar)

Dentro de cada CSV aparecen 3 métodos, pero solo UNO cuenta:

- `...Benchmark.serializar` (o `deserializar`) → **ESTE es el bueno**, el método real. El de los ~500 julios.
- `...jmh_generated...jmhStub` → código que genera JMH para orquestar el bucle. Ruido, ignorar (gasta ~0-3 julios).
- `...preparar` → es el método `@Setup` (crear el objeto persona). No es lo que medimos, ignorar.

Regla simple: en cada CSV, quedarse con la línea cuyo método sea `serializar` o `deserializar` "a secas" (sin `jmh_generated` ni `preparar`). El comando `grep` del Paso 10 ya filtra justo esas.

### Cuidado: el "Program consumed X joules" del log NO es el dato

Durante la ejecución sale por consola `Program consumed 528,89 joules` (o similar) varias veces. Ese número es el consumo de **TODO el proceso** (arranque de la JVM, warmup, JMH, todo junto). El CSV filtrado (`app/`) es el que aísla solo el consumo de NUESTRO método, que es el que sirve para comparar de forma justa. No confundir uno con otro.

### MUY IMPORTANTE: una sola ejecución no vale

Estos números (~500 julios) son de UNA sola ejecución. Hay variabilidad real entre corridas (estado de la CPU, temperatura, RAPL, etc.). Cuando las diferencias son de ~30 julios sobre 500, podrían estar dentro del margen de ruido. Para la memoria hay que **repetir la medición varias veces (5-10 corridas), sacar la media y la desviación**, y solo entonces sacar conclusiones. Una sola ejecución sirve para verificar que el montaje funciona, no como resultado definitivo.

### Resumen fácil: JVM, JIT, JMH, @Benchmark y @Fork

**1. JVM y JIT.** La JVM es lo que ejecuta el código Java. Por debajo lleva el JIT, su optimizador interno: al principio ejecuta el código de forma más básica y, cuando ve que algo se repite mucho, lo optimiza a código máquina para que vaya más rápido. Por eso hay que "calentar" (warmup) antes de medir, como llevar el motor a temperatura antes de cronometrar en serio.

Más en detalle, un método pasa por varias fases:

- **Interpretado:** al compilar con `javac` no sale código máquina, sale *bytecode* (los `.class`), que son instrucciones de la JVM, no del procesador. Al arrancar, la JVM las va leyendo y ejecutando una a una (las "interpreta"). Va lento, pero en todo momento sabe por qué método y línea va.
- **La JVM cuenta:** mientras interpreta, lleva la cuenta de cuántas veces se llama cada método y cuántas vueltas dan sus bucles.
- **Compilado rápido:** cuando un método pasa de cierto número de llamadas, el JIT lo traduce a instrucciones del procesador con pocas optimizaciones, para que vaya más rápido cuanto antes.
- **Compilado optimizado:** si se sigue usando mucho, el JIT lo vuelve a compilar a fondo. Aquí es donde hace las optimizaciones fuertes, como el **inlining** (pegar dentro los métodos pequeños que llama, explicado más abajo en "El problema que sale de todo esto").

Eso es el **calentamiento**: el tiempo que tarda el código en pasar por estas fases hasta quedar en su versión optimizada. Por eso JMH ejecuta primero las iteraciones de warmup sin contarlas: para medir solo cuando el código ya está en la última fase. Ojo, JoularJX sí cuenta la energía del calentamiento (ver más abajo lo de `batchSize`). Y otra consecuencia: el inlining no existe todavía al principio, solo aparece cuando el código llega a la fase optimizada.

**La tabla de notas del JIT.** Al compilar un método, el JIT genera dos cosas:

1. El código máquina: instrucciones del procesador guardadas en memoria, cada una en una dirección (por ejemplo, la que está en `0x7f3a...5058`). Esas instrucciones no llevan el nombre del método ni la línea, son solo operaciones (sumar, copiar, saltar...).
2. Una tabla aparte con notas, pero **solo para algunas direcciones**: las de los puntos de control y las de las llamadas a otros métodos. Cada nota dice algo como: "si el hilo está parado en `0x7f3a...5058`, está en `serializar`, línea 12; y si aquí hay código pegado por inlining, era de `escribirNombre`, metido dentro de `serializar`". También apunta dónde están guardados los objetos en ese momento, para que el recolector de basura pueda trabajar.

Las llamadas también llevan nota porque, cuando un hilo se para dentro de un método, la JVM tiene que saber desde dónde lo llamaron para poder montar la pila entera (`serializar` → `escribirNombre` → ...).

Si la JVM parara un hilo en una dirección sin nota, solo sabría "el hilo está en la instrucción de la dirección `...5058`", pero no a qué método ni línea corresponde. Por eso las fotos de JoularJX solo pueden hacerse en los puntos de control (explicado en "Cómo se hace la foto por dentro").

**2. JMH y `@Benchmark`.** JMH es la herramienta que repite el código muchas veces de forma controlada. Hace falta porque una función como `serializar()` tarda microsegundos: lanzada una sola vez no da datos fiables ni tiempo suficiente para que JoularJX la vea. `@Benchmark` es la etiqueta que se pone encima de la función que queremos que JMH repita y mida (`serializar()` y `deserializar()`).

**3. El `@Fork` y la "JVM 2".** Al lanzar `benchmarks.jar` arranca una JVM 1 que hace de coordinadora. Con `@Fork`, JMH abre una JVM 2 nueva y limpia donde se ejecutan de verdad las pruebas, sin arrastrar lo que cargó la JVM 1. Como el código que queremos medir corre en la JVM 2, es ahí donde hay que meter el agente de JoularJX, y por eso va en `jvmArgs` dentro del `@Fork` (`-javaagent:...`). No es JMH quien se engancha, es JoularJX el que tiene que meterse en esa JVM 2.

**4. Comparar bien (los "litros a los 100").** Si un coche gasta 10 L en 100 km (10 L/100 km) y otro 20 L en 500 km (4 L/100 km), el segundo es más eficiente aunque haya gastado más litros en total, porque ha hecho mucho más trabajo. Con Jackson y Gson pasa igual: los julios totales solos engañan si una librería ha hecho más operaciones que la otra. Lo que importa es comparar con **el mismo número de operaciones**, o calcular **julios por operación** (julios totales ÷ operaciones).

**Más rápido no es lo mismo que más eficiente:**

- Con el mismo número de operaciones, lo que dice quién es **más eficiente** son los **julios** (o julios por operación). Eso lo da JoularJX.
- Lo que dice quién es **más rápido** es el **tiempo** (`us/op`). Eso lo da la tabla de JMH.
- Normalmente van juntos, porque cuanto más tiempo está trabajando la CPU, más energía consume. Pero no siempre: una librería podría ser más rápida haciendo trabajar más fuerte al procesador (más vatios) y acabar consumiendo igual o más.
- Esto es justo uno de los objetivos del TFG: comprobar la **coherencia entre el consumo de JoularJX y los tiempos de JMH**. Si la más rápida también consume menos, cuadra. Si la más rápida consume más, es un resultado interesante que habrá que explicar.

**Qué es una "operación":** una llamada a la función. Cada vez que se ejecuta `serializar()` es una operación. Si se llama 15 millones de veces, son 15 millones de operaciones. No tiene nada que ver con lo que hace el JIT por dentro.

**En una frase:** se arranca `benchmarks.jar` en una JVM 1 coordinadora, las pruebas reales van a una JVM 2 limpia mediante `@Fork` con el agente de JoularJX dentro, JMH calienta y repite las funciones marcadas con `@Benchmark`, y al final se compara la eficiencia en igualdad de operaciones (o en julios por operación), no solo por julios totales.

### Para qué sirve JMH y cómo comparar bien Jackson y Gson (leer antes de montar las pruebas de verdad)

**Qué hace cada herramienta:**

- **JoularJX** mide: da los julios de cada función (el CSV de `app/total/methods/`).
- **JMH** es la máquina que repite el código: ejecuta `serializar()` / `deserializar()` muchísimas veces y bien hecho (calienta antes, evita que la JVM se salte el código, ejecuta las dos librerías en las mismas condiciones).

**Por qué hace falta JMH:** serializar un JSON tarda microsegundos y JoularJX solo mira qué se ejecuta cada 10 ms. Si se ejecuta una vez, JoularJX no llega a verlo. JMH lo repite durante segundos y así JoularJX sí puede asignarle energía. (Ojo: el ~0,0002 J del bucle suelto de las primeras pruebas no fue por esto, sino porque el hilo terminaba antes del reparto; ver "Por qué el ejemplo básico daba casi 0 J".)

**Ojo: el número del CSV es la SUMA de todas las repeticiones.** Los 495 J de Jackson serializar no son lo que gasta una serialización, son la suma de todas las que hizo JMH. No se genera un CSV por repetición: sale una carpeta por cada prueba (las 4 de siempre) con un único número por función.

**El problema que hay que evitar:** por defecto JMH ejecuta cada prueba **durante un tiempo fijo** (unos segundos), no un número fijo de veces. Como una librería puede ser más rápida que la otra, en ese mismo tiempo hace más repeticiones y acumula más julios aunque cada una gaste menos. Es como comparar dos coches por lo que gastan en una hora sin mirar cuántos km ha hecho cada uno. Por eso los resultados de agosto (495 J vs 527 J, etc.) **no son del todo comparables**.

**Dos formas de compararlo bien:**

1. **(La más sencilla, la que vamos a usar)** Configurar JMH para que Jackson y Gson se repitan **exactamente el mismo número de veces**. Así los julios de JoularJX se comparan directamente: el que gaste menos es el más eficiente.
2. Si por lo que sea se repiten un número distinto de veces, hay que dividir: **julios ÷ número de repeticiones = julios por operación** (lo que gasta una sola serialización). El problema es que la tabla de JMH no da el número total de repeticiones (ver abajo), así que solo se podría estimar de forma aproximada. Por eso es mejor la opción 1. A esto se refiere la "comparación normalizada por operación" del anteproyecto.

**Ojo: la tabla de JMH NO da julios ni el número total de operaciones.** JMH solo mide tiempo. En modo `avgt` da cuánto tarda una operación (`us/op`) y en modo `thrpt` cuántas hace por segundo (`ops/s`). Además, JoularJX también cuenta la energía del calentamiento (warmup), cuyas operaciones no salen en la tabla. Por eso el número de operaciones no se saca de la tabla: hay que fijarlo nosotros.

**Cómo fijar el número de operaciones con JMH (opción 1):** en cada clase de benchmark, usar el modo `SingleShotTime` con `batchSize`, que hace que cada iteración llame a la función exactamente ese número de veces:

```java
@BenchmarkMode(Mode.SingleShotTime)
@Warmup(iterations = 5, batchSize = 1000000)
@Measurement(iterations = 10, batchSize = 1000000)
@Fork(value = 1, jvmArgs = {"-javaagent:/home/carlos/Escritorio/tfg/joularjx-tool/target/joularjx-3.1.0.jar"})
```

Con esto cada librería hace exactamente **(5 + 10) × 1.000.000 = 15.000.000 operaciones** (calentamiento incluido, que JoularJX también cuenta). Entonces:

- **Julios:** el CSV de JoularJX.
- **Operaciones:** 15.000.000 (lo hemos fijado nosotros, no hace falta mirar la tabla).
- **Julios por operación:** julios ÷ 15.000.000. Ejemplo: 495 J ÷ 15.000.000 ≈ 33 microjulios por serialización.

Detalles:
- No poner un número bajo: una serialización tarda ~0,24 µs, así que con 15 millones la prueba dura unos segundos, lo justo para que JoularJX tome muestras de sobra. Con 100.000 duraría milisegundos y volvería a salir casi 0.
- Si se ponen varios forks (`value` > 1), multiplicar también por el número de forks.
- La tabla de JMH queda como dato extra de **velocidad** (cuál es más rápida), no para calcular la eficiencia energética.

**Cómo se organiza una prueba con `batchSize` (cajas una dentro de otra):**

1. **Fork:** la JVM 2 limpia. Con `value = 1` solo hay una.
2. **Iteraciones:** dentro del fork, 5 de calentamiento (no cuentan en la tabla de JMH, pero JoularJX sí las mide) y 10 de medición.
3. **Batch:** dentro de cada iteración, JMH llama a la función 1.000.000 de veces seguidas.

Total: 15 iteraciones × 1.000.000 = 15 millones de llamadas. Duración aproximada con los tiempos de agosto: Jackson serializar (0,24 µs por llamada) unos 3,6 s; Gson serializar (0,49 µs) unos 7,4 s, más uno o dos segundos de arranque de la JVM. Si parece poco, subir el `batchSize` (por ejemplo a 5.000.000) para que dure más y JoularJX tome más fotos.

### Cómo reparte JoularJX la energía (fotos cada 10 ms y reparto cada segundo)

Pasan dos cosas a ritmos distintos:

- **Cada 10 ms (la foto):** JoularJX mira cada hilo y apunta **qué función se está ejecutando** en ese momento. Solo eso, en la foto no mide energía.
- **Cada 1 segundo (el reparto):**
  1. Lee cuánta energía ha gastado el procesador en ese segundo (RAPL). Ejemplo: 20 J.
  2. Mira qué % de CPU ha usado nuestro programa y se queda con esa parte. Si ha usado el 50 %, le tocan 10 J.
  3. Reparte esos 10 J entre las funciones según las fotos de ese segundo (unas 100). Si `serializar` salió en 90 fotos, se lleva el 90 %: 9 J.
  4. Empieza a contar fotos de cero para el siguiente segundo.
- **Al final:** suma lo de todos los segundos. Eso es el número del CSV (los ~495 J).

Consecuencias:

- JoularJX **nunca ve una serialización suelta** (0,24 µs es muchísimo menos que 10 ms). Lo que ve es que, como JMH llama a `serializar()` sin parar, en cada foto aparece `serializar`.
- JoularJX **no cuenta operaciones, cuenta tiempo**: lo que más pesa en los julios es cuánto tiempo ha estado ejecutándose la función (y lo fuerte que trabajaba el procesador mientras tanto).
- **Cuanto más dura la prueba**, más fotos y más repartos, así que el resultado es más fiable. Una prueba de medio segundo no sirve.

### Por qué el ejemplo básico daba casi 0 J (el último segundo de un hilo se pierde)

**Lo que pasaba:** en `ejemplo-basico` (bucle de 3.000 millones de sumas, dura ~1 s), `Ejemplo.main` salía con 0,0001 J y un hilo interno de Java (`Reference.waitForReferencePendingList`) con unos 14 J (ejecución `10053-1796742394415`).

**Por qué** (en `monitor/MonitoringHandler.java`, `getThreadsCpuTimePercentage`):
1. Cada segundo, JoularJX reparte la energía del proceso entre los hilos según el tiempo de CPU que ha usado cada uno en ese segundo.
2. Para saber ese tiempo, le pregunta a Java por cada hilo. Si el hilo **ya ha terminado**, Java devuelve -1 (no se puede consultar).
3. En ese caso JoularJX pone "el tiempo anterior + 1" (sale en el log: `Thread CPU time negative, taking previous time + 1`). El comentario del código dice "1 milisegundo", pero el tiempo va en nanosegundos, así que es 1 nanosegundo: prácticamente nada.
4. Resultado: a ese hilo le toca ~0 de la energía de ese segundo, y su parte se la llevan los demás hilos.
5. En el ejemplo básico, el bucle duraba ~1 s, así que `main` terminaba antes del primer reparto y perdía toda su energía.

**Comprobado** con JoularJX en mi entorno de pruebas (modo máquina virtual): el mismo bucle sin pausa al final → `main` se queda sin la energía del segundo en el que termina; añadiendo una pausa de 2,5 s después del bucle (el hilo sigue vivo en el reparto) → `main` recibe la energía de todos los segundos en los que trabajó.

**Por qué importa para los benchmarks:** pasa lo mismo en el último segundo de cualquier medición, cuando termina el hilo de JMH que ejecuta el benchmark. Se ve en el log: por ejemplo, en la ejecución `45996` sale `Thread CPU time negative ... for thread: 39`, y el hilo 39 llevaba 14,2 s de CPU (es el del benchmark). Así que `app/` pierde como mucho ~1 s de trabajo del benchmark. Para que pese poco, las pruebas tienen que durar bastante más de 1 s (es otro motivo para usar JMH con pruebas largas), y en `evolution/` se puede ver ese último segundo. Esto va a limitaciones y al protocolo de medida.

### Comprobarlo nosotros: `pruebas/ejemplo-fin-hilo/` (HECHO el 10/12/2026)

**Resultado (confirma la explicación)** — `resultados/ejemplo-fin-hilo/resumen.csv`:

| Prueba | Energía de `main` | Su último segundo | Total del programa |
|---|---|---|---|
| A. `SinPausa` (bucle ~1 s, termina enseguida) | **0,00 J** | 0,00 J | 19,11 J |
| B. `ConPausa` (mismo bucle, espera 3 s) | **17,23 J** | 17,23 J | 21,16 J |
| C. `DiezVueltas` (bucle 10 veces, ~7 s) | 174,48 J | **0,00 J** | 203,37 J |

- A y B hacen el mismo trabajo: la única diferencia es que en B el hilo sigue vivo en el reparto, y por eso recibe sus 17 J. En A, esa energía se la lleva `java.lang.Thread.dumpThreads` (el propio hilo de JoularJX, 19,02 J).
- En C, `main` recibe unos 29 J cada segundo menos en el último, que sale a 0. Esa energía también acaba en `dumpThreads` (28,89 J).
- En los logs de A y C sale `Thread CPU time negative, taking previous time + 1 ... for thread: 3` (el hilo 3 es `main`). En A pone `: 1`, es decir, el tiempo anterior era 0: `main` terminó antes del primer reparto.
- Ninguna de estas pruebas tiene métodos con barra (no usan reflexión).

**La línea del agente segundo a segundo** (`all/evolution/...dumpThreads...`), que gracias al arreglo de la barra ya se guarda:

- Prueba C: 0,25-0,48 J en cada segundo normal y **26,90 J en el último** (la energía que perdió `main`).
- Gson deserializar (`45996`): 0,3-0,6 J en cada segundo normal (1,20 J en el primero, al arrancar) y **16,53 J en el último**. El programa entero gastó 498 J en unos 16 s (unos 31 J por segundo).

O sea: en los segundos normales, la línea del agente sí es lo que gasta su propio hilo (~0,4 J/s, alrededor del 1-1,5 % de lo que gasta el programa), y en el último segundo se le suma la energía huérfana del hilo que termina. En la ejecución de Gson, ese último segundo perdido son ~16,5 J de 498 J (~3 %). Por eso `hide-agent-consumption=false` sigue siendo lo correcto: con `true`, esos ~0,4 J/s del agente irían a parar a nuestros métodos.

**Explicado fácil: ¿`true` o `false`? (la cena)**

Mientras corre un benchmark hay dos hilos que gastan: el nuestro (el que serializa o deserializa) y el de JoularJX (el que hace las fotos). Cada segundo, JoularJX reparte la energía entre los dos. Con un segundo normal de la ejecución de Gson, en el que el programa gastó unos 31 J:

| | Nuestro método (`deserializar`) | JoularJX |
|---|---|---|
| Con `true` | **31 J** (los suyos + los 0,4 del agente) | no aparece |
| Con `false` | **30,6 J** (solo los suyos) | 0,4 J |

- Con `true`, la parte de JoularJX se esconde y nos la suman a nosotros. Es como ir a cenar con un amigo y que su parte de la cuenta te la apunten a ti sin decírtelo. Con `false`, cada uno paga lo suyo.
- **Para qué sirve `false`:** (1) nuestros julios salen más exactos, sin la parte de JoularJX; (2) se puede ver cuánto gasta JoularJX (~0,4 J/s, el 1-1,5 % del programa), que sirve para el objetivo del sobrecoste.
- **Lo del último segundo es otra cosa** y pasa igual con `true` que con `false`: cuando nuestro hilo termina, su último segundo se lo lleva otro hilo (alguien se va antes de que llegue la cuenta y su parte la paga otro). Con `false`, ese "otro" suele ser JoularJX; por eso su línea tiene 0,4 J cada segundo y de repente 16,5 J en el último. Esos 16,5 J no los ha gastado JoularJX: son de nuestro método. Con `true` se los lleva otro hilo interno de Java, y nuestro método los pierde igual.
- **Resumen:** `false` es mejor. Para saber cuánto gasta JoularJX se miran sus segundos normales, no su total.

**Cuánto le cae a JoularJX en el último segundo (y cuánto es del hilo que terminó)**

No se puede saber exactamente, porque en ese segundo los dos van sumados en la misma línea. Pero se puede estimar muy bien: el trabajo del agente es siempre el mismo (100 fotos por segundo), así que en el último segundo gasta lo mismo que en los demás. Entonces:

- lo que gasta el agente en el último segundo ≈ la media de sus segundos normales;
- lo que era del hilo que terminó ≈ lo del último segundo − esa media.

Se calcula así (cambiar `RUTA` por la carpeta de la ejecución, por ejemplo `~/Escritorio/tfg/resultados/jackson-gson-benchmark/2026-12-09_gson-deserializar_despues-arreglo`; el primer segundo no se usa para la media porque incluye el arranque). El `LC_ALL=C` hace falta porque el sistema está en español: sin él, `awk` espera coma decimal, lee `16.5295` como `16` y todo sale mal (la media da 0,00):

```bash
f=$(ls RUTA/all/evolution/*dumpThreads*)
sort "$f" | LC_ALL=C awk -F, '{v[NR]=$2} END {for(i=2;i<NR;i++) s+=v[i]; m=s/(NR-2); printf "Agente en los segundos normales (media): %.2f J\nAgente en el último segundo: %.2f J\nDe ellos, del hilo que terminó: unos %.2f J\n", m, v[NR], v[NR]-m}'
```

Con nuestros resultados:
- Gson deserializar (`45996`): media del agente 0,41 J; último segundo 16,53 J → unos **16,12 J eran del benchmark**.
- Prueba C (`DiezVueltas`): media del agente 0,30 J; último segundo 26,90 J → unos **26,60 J eran de `main`**.

Para saber qué hilo terminó, en la salida de la terminal sale `Thread CPU time negative ... for thread: N` (en los benchmarks, el hilo del benchmark; en los ejemplos, el 3, que es `main`).

**Consecuencia importante:** lo que sale en `dumpThreads` (la línea del agente en `all/`) **no es solo lo que gasta JoularJX**: también recoge la energía que pierden los hilos al terminar. Así que no se puede usar tal cual como "consumo del agente" para el objetivo del sobrecoste. Está matizado en el 3.3.2 y el 3.3.3 de la memoria.

**Ejemplo básico repetido con la configuración actual** (`hide-agent-consumption=false`), el 10/12/2026, guardado en `resultados/ejemplo-basico/2026-12-10_verificacion/`: `Ejemplo.main` 0,0000 J, `dumpThreads` 20,40 J, total 20,5 J. Es lo mismo que la prueba A. Estos son los números que usa el 3.3.3 de la memoria (los de la ejecución del 8/12, 0,0001 J y 14 J en `waitForReferencePendingList`, eran con la configuración antigua, `hide-agent-consumption=true`).

**Qué era la prueba:**

Un experimento mínimo para comprobar una sola cosa: qué hace JoularJX con la energía del segundo en el que termina un hilo. No usa Maven ni `pom.xml` (igual que el ejemplo básico, se compila con `javac`). Son tres clases que hacen exactamente el mismo cálculo que `Ejemplo.java`; solo cambia cuánto tiempo sigue vivo el hilo:

- `SinPausa` (prueba A): el bucle de siempre (~1 s) y el hilo termina enseguida. Es como el ejemplo básico.
- `ConPausa` (prueba B): el mismo bucle y luego `Thread.sleep(3000)`: el hilo sigue vivo 3 s más, sin trabajar.
- `DiezVueltas` (prueba C): el mismo bucle repetido 10 veces (~10 s) y el hilo termina enseguida.

**Qué debería salir:**
- A: `main` casi a 0 J, casi toda la energía en otro hilo y el aviso `Thread CPU time negative` en la salida.
- B: `main` con su energía de verdad (mismo trabajo que A; solo cambia que sigue vivo en el reparto).
- C: `main` con energía en casi todos los segundos, pero el último a 0 o sin aparecer.

**Paso 1. Crear las tres clases y el config:**

```bash
mkdir -p ~/Escritorio/tfg/pruebas/ejemplo-fin-hilo/com/tfg/hilo
cd ~/Escritorio/tfg/pruebas/ejemplo-fin-hilo

cat > com/tfg/hilo/SinPausa.java <<'EOF'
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
EOF

cat > com/tfg/hilo/ConPausa.java <<'EOF'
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
EOF

cat > com/tfg/hilo/DiezVueltas.java <<'EOF'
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
EOF

cp ../ejemplo-basico/config.properties .
sed -i 's/^filter-method-names=.*/filter-method-names=com.tfg.hilo/' config.properties
grep ^filter-method-names config.properties     # tiene que salir com.tfg.hilo
javac com/tfg/hilo/*.java
```

**Paso 2. Ejecutar las tres y guardar cada una en `resultados/`** (cada carpeta lleva los CSV, la salida de la terminal en `salida.txt` y un `notas.txt` que dice qué prueba es):

```bash
JX=$HOME/Escritorio/tfg/joularjx-tool/target/joularjx-3.1.0.jar
DEST=~/Escritorio/tfg/resultados/ejemplo-fin-hilo
mkdir -p $DEST

java -javaagent:$JX com.tfg.hilo.SinPausa 2>&1 | tee salida.txt
cp -r "$(ls -td joularjx-result/*/ | head -1)" $DEST/A_sin-pausa
mv salida.txt $DEST/A_sin-pausa/
echo "SinPausa: bucle de ~1 s, el hilo termina enseguida" > $DEST/A_sin-pausa/notas.txt

java -javaagent:$JX com.tfg.hilo.ConPausa 2>&1 | tee salida.txt
cp -r "$(ls -td joularjx-result/*/ | head -1)" $DEST/B_con-pausa
mv salida.txt $DEST/B_con-pausa/
echo "ConPausa: mismo bucle, el hilo espera 3 s antes de terminar" > $DEST/B_con-pausa/notas.txt

java -javaagent:$JX com.tfg.hilo.DiezVueltas 2>&1 | tee salida.txt
cp -r "$(ls -td joularjx-result/*/ | head -1)" $DEST/C_diez-vueltas
mv salida.txt $DEST/C_diez-vueltas/
echo "DiezVueltas: el bucle 10 veces (~10 s), el hilo termina enseguida" > $DEST/C_diez-vueltas/notas.txt
```

**Paso 3. Ver las tres de un vistazo:**

```bash
for d in $DEST/*/; do
  echo "=================== $(cat $d/notas.txt)"
  cat $d/all/total/methods/*.csv
  echo "-- main segundo a segundo:"; sort $d/app/evolution/*main*
  grep -h "negative" $d/salida.txt
done
```

**Paso 4. Resumen en CSV** (como el `resumen.csv` de `jackson-gson-benchmark/2026-08-24_run1`): una línea por prueba con los julios de `main`, el total del programa y lo que le tocó a `main` en su último segundo. La coma decimal del log ("241,05") se cambia por punto para que no rompa el CSV.

```bash
echo "prueba,energia_main_J,energia_programa_J,ultimo_segundo_main_J" > $DEST/resumen.csv
for d in $DEST/*/; do
  nombre=$(basename $d)
  main=$(grep -h "\.main," $d/app/total/methods/*.csv | cut -d, -f2)
  total=$(grep -o "consumed [0-9.,]*" $d/salida.txt | cut -d' ' -f2 | tr ',' '.')
  ultimo=$(sort $d/app/evolution/*main* | tail -1 | cut -d, -f2)
  echo "$nombre,$main,$total,$ultimo" >> $DEST/resumen.csv
done
cat $DEST/resumen.csv
```

Con eso se hace la tabla para la memoria (seguramente en el capítulo de resultados, en la parte que evalúa JoularJX) y se confirma lo que dice el 3.3.3.

### Cómo se hace la foto por dentro (puntos de control o safepoints)

En el apartado anterior parece que la foto se hace justo a los 10 ms, pero no es exactamente así. La JVM no puede mirar un hilo en cualquier momento: tiene que esperar a que llegue a un **punto de control** (en inglés, *safepoint*).

**Qué son los puntos de control:**

- Los pone la JVM sola, siempre y por defecto, cuando compila el código: **al salir de un método** y **en la vuelta de los bucles**. No se ponen a mano ni son aleatorios.
- En cada uno, el hilo solo pregunta: "¿alguien ha pedido una foto desde la última vez?". Casi siempre la respuesta es no, y sigue como si nada.
- `getAllStackTraces()` **no** está en esos sitios. Es la llamada que hace el hilo de JoularJX cada 10 ms para pedir la foto. Los puntos de control solo sirven para que los hilos se enteren de que alguien la ha pedido.

**La foto paso a paso:**

1. Pasan 10 ms. El hilo de JoularJX llama a `Thread.getAllStackTraces()` y la JVM levanta una "bandera" de todos a parar.
2. Cada hilo sigue con lo suyo hasta su siguiente punto de control, que normalmente está a microsegundos. No tiene que terminar el método entero, solo llegar al siguiente control.
3. Al llegar, ve la bandera y se para ahí.
4. Los que llegan antes esperan a los demás, como en una `CyclicBarrier`. Así, cuando llega el último, están todos parados a la vez.
5. Con todos quietos, la JVM lee la pila de cada hilo. Eso es la foto.
6. La JVM baja la bandera y todos siguen desde donde estaban, a su ritmo, hasta la siguiente petición (10 ms después), en la que se repite lo mismo.

Ejemplo: si un hilo pasa por un punto de control a los 5 ms, todavía nadie ha pedido foto, así que sigue. Si pasa por otro a los 10,002 ms, la foto ya se ha pedido, así que se para ahí hasta que se haga. Dicho de otra forma: a los 10 ms justos el hilo estaba a mitad de camino, todavía antes de llegar a ese punto de control, así que siguió trabajando; a los 10,002 ms llegó al control, vio que había una foto pedida y se paró ahí. La foto se hace en ese sitio, no donde estaba a los 10 ms.

**Qué datos coge la foto y para qué sirven:**

- La foto es la **pila de llamadas** de cada hilo: la lista de métodos abiertos en ese momento (el que se está ejecutando, el que lo llamó, el que llamó a ese...). Es la misma "foto cada 10 ms" del apartado anterior ("Cómo reparte JoularJX la energía"): allí se decía que la foto apunta qué función se está ejecutando, y lo hace mirando esta pila. Solo se miran los hilos que están trabajando; los que están esperando o bloqueados se ignoran.
- Para la carpeta `all/`, JoularJX se queda con el método de arriba de la pila (el que se estaba ejecutando) y le suma una foto.
- Para la carpeta `app/`, recorre la pila de arriba abajo hasta encontrar el primer método de nuestro paquete (el del `filter-method-names`) y le suma la foto a ese. Por eso en `app/` el consumo de `serializar` incluye también lo que gastan los métodos de Jackson, Gson o Java que llama por dentro.
- Esas fotos son las que se cuentan en el reparto de cada segundo (paso 3 del apartado anterior): si `serializar` sale en 90 de las 100 fotos de un hilo, se lleva el 90 % de la energía de ese hilo.

**Por qué solo se puede hacer la foto en los puntos de control:**

- **El hilo tiene que estar quieto.** La pila cambia todo el rato (se abre un método, se cierra otro...). Si la JVM la leyera con el hilo en marcha, sería como hacer una foto a alguien que se mueve: saldría borrosa.
- **Solo en los controles se sabe en qué método está.** Al principio la JVM ejecuta el código "leyéndolo" (interpretándolo), y ahí siempre sabe por dónde va. Pero cuando el JIT lo compila a instrucciones del procesador (lo de "Resumen fácil: JVM, JIT..."), esas instrucciones ya no dicen a qué método pertenecen, igual que un `.exe` no dice en qué línea del código fuente está.
- Para poder parar ahí, el JIT, al compilar, apunta en una tabla aparte una **nota solo para cada punto de control**: "si el hilo está en esta dirección de memoria, está en `serializar`, línea 12, y la pila es esta". Si la JVM parara el hilo en cualquier otro sitio, vería "está en la instrucción que hay en la dirección 4537", pero sin nota no sabría de qué método es.
- No apunta una nota para cada instrucción porque la tabla sería enorme y porque el JIT, al optimizar, mezcla y reordena instrucciones de varios métodos, así que muchas veces una instrucción suelta ni siquiera pertenece a un único método. Por eso la nota se pone solo en los sitios donde se sabe que puede tocar parar: los puntos de control.

**Lo que cuesta parar a todos (sobrecoste de las fotos):**

- Cuando se pide la foto, los hilos que llegan antes a su punto de control se quedan quietos esperando a los demás. Esas esperas son de microsegundos, pero pasan 100 veces por segundo, así que el programa tarda un poco más en terminar que si nadie le hiciera fotos.
- Además, el hilo de JoularJX también usa CPU para pedir las fotos y para hacer los cálculos del reparto cada segundo.
- Todo esto **sí entra en el consumo medido**: JoularJX calcula la energía del programa según el % de CPU que usa el proceso de la JVM, y su propio hilo va dentro de ese proceso. Con `hide-agent-consumption=true` su hilo no sale en el listado, pero su consumo se acaba repartiendo entre los hilos del programa (está explicado en el capítulo 2 de la memoria). Por eso lo tenemos en `false`: así lo que gasta el propio hilo del agente sale aparte en `all/` (ver "Por qué cambiamos esas tres opciones"). Lo que no se separa así es lo que se retrasa el programa al pararse para las fotos, que sigue cayendo en nuestros métodos.
- JoularJX no dice cuánto es este sobrecoste. Para estimarlo hay que medirlo nosotros, comparando la misma prueba con y sin el agente:
  - **Tiempo:** lanzar el mismo benchmark de JMH con el `-javaagent` en el `@Fork` y sin él. La diferencia en `us/op` es lo que retrasa JoularJX.
  - **Energía:** como sin el agente no hay CSV de JoularJX, medir la energía de toda la ejecución con otra cosa, en las dos versiones. Por ejemplo, con `perf stat -e power/energy-pkg/ java -jar target/benchmarks.jar` o leyendo el `energy_uj` de `/sys/class/powercap` antes y después. La diferencia entre las dos es el consumo que añade JoularJX.
  - Se puede repetir con distintos valores de `stack-monitoring-sample-rate` (por ejemplo 1, 10 y 100 ms) para ver cómo cambia el sobrecoste según el número de fotos.

### El problema que sale de todo esto: sesgo de safepoint e inlining

**Sesgo de safepoint:**

La foto **siempre se hace**, ningún hilo se queda sin foto. La cuestión es **a qué método se le apunta**: al que esté arriba de la pila en el punto de control donde se ha parado el hilo.

- **Caso normal (no hay problema):** un método sin bucles, por ejemplo uno que solo asigna valores. Si la foto se pide a mitad de ese método, el hilo sigue hasta el control de salida de ese mismo método y se para ahí. Como sigue dentro del método (está justo saliendo), arriba de la pila está él y la foto es suya. Correcto.
- **Caso problemático:** cuando el código que se estaba ejecutando es de un método, pero el siguiente control pertenece a **otro** método. Entonces el hilo se para en ese control, arriba de la pila está el otro método, y la foto se le apunta a él. El método que de verdad estaba trabajando se queda sin esa foto.

No es que una foto se lleve todo de golpe: es que, una por una, las fotos que le tocaban a un método se apuntan a otro. A esto se le llama **sesgo de safepoint** (*safepoint bias*).

En código normal casi no pasa, porque cada método tiene su propio control de salida. El caso problemático aparece sobre todo con el inlining.

**Inlining (el copia-pega del JIT):**

Cuando el JIT ve un método pequeño que se llama millones de veces, en vez de llamarlo copia su código directamente dentro del método que lo llama, para ahorrarse las llamadas y que vaya más rápido.

Lo que desaparece son las llamadas, como si en vez de llamar a `escribirNombre(c)` se hubiera escrito su código a mano en ese sitio. Para acordarme: es pasar de un código "con llamadas a otros métodos" a un código "todo seguido" dentro del bucle (parecido a la idea de pasar de recursivo a iterativo, aunque técnicamente no es eso, porque aquí no hay recursión).

No es para ahorrar código (de hecho lo aumenta, porque copia), sino para ahorrar **tiempo**: quitar las llamadas hace que vaya más rápido.

**Ejemplo con código:**

```java
// Sin inlining: tres controles por vuelta
void serializar(Persona p) {
    for (Campo c : campos) {
        escribirNombre(c);   // control al salir de escribirNombre
        escribirValor(c);    // control al salir de escribirValor
    }                        // control en la vuelta del bucle
}
```

Si la foto se pide mientras se ejecuta `escribirNombre`, el hilo llega enseguida al control de "salir de `escribirNombre`", se para ahí y arriba de la pila está `escribirNombre`. La foto es para ella. Correcto.

```java
// Con inlining: el JIT pega el código de los dos métodos dentro del bucle
void serializar(Persona p) {
    for (Campo c : campos) {
        // código de escribirNombre pegado aquí (ya no se llama)
        // código de escribirValor pegado aquí (ya no se llama)
    }                        // único control: la vuelta del bucle
}
```

Como ya no se llama a esos métodos, tampoco se "sale" de ellos, así que sus controles desaparecen. Solo queda el de la vuelta del bucle, que es de `serializar`. Ahora, si la foto se pide mientras se ejecuta el código de `escribirNombre`, el hilo sigue hasta la vuelta del bucle, se para ahí y arriba de la pila está `serializar`. La foto se la lleva `serializar`.

**Paso a paso de una vuelta del bucle (dónde se para el hilo):**

Supongamos que cada vuelta dura 100 nanosegundos: del 0 al 60 se ejecuta el código de `escribirNombre`, del 60 al 90 el de `escribirValor` y del 90 al 100 lo propio del bucle de `serializar`. La foto se pide en el nanosegundo 20, cuando el hilo está haciendo el trabajo de `escribirNombre`.

- **Sin inlining:** en el 60 está el control de "salir de `escribirNombre`". El hilo llega ahí, se para, y en ese momento todavía está dentro de `escribirNombre` (justo saliendo), así que arriba de la pila está ella. La foto se apunta a `escribirNombre`. Correcto.
- **Con inlining:** en el 60 ya no hay control, porque no hay llamada de la que salir. El hilo sigue con el código de `escribirValor` (que tampoco tiene control) y no se para hasta el 100, el control de la vuelta del bucle. Para entonces el código de `escribirNombre` y de `escribirValor` de esta vuelta ya ha terminado, y lo único que hay en la pila es `serializar`. La foto se apunta a `serializar`, aunque quien estaba trabajando cuando se pidió era `escribirNombre`.

Es decir, la foto apunta **dónde se ha parado** el hilo, no lo que estaba haciendo un momento antes. Con inlining, siempre se para en el mismo sitio (el final de la vuelta), que es de `serializar`, así que ese se lleva las fotos de los otros dos.

**El ejemplo de las tortillas:** alguien hace tortillas una detrás de otra (`serializar`). Cada tortilla es una vuelta del bucle, y dentro de cada una hay que cortar la cebolla (`escribirNombre`) y freír (`escribirValor`). Cada poco le preguntan "¿qué haces?", pero solo puede contestar cuando termina una tarea.

- **Sin inlining:** cortar y freír son tareas separadas, así que contesta al acabar cada una: "acabo de cortar la cebolla", "acabo de freír". Se apunta bien en qué se le va el tiempo.
- **Con inlining:** lo ha juntado todo en una sola tarea, "hacer una tortilla", y solo contesta al terminar cada tortilla: "estoy haciendo tortillas". Nunca dice "cortar" ni "freír", aunque es en lo que se le va casi todo el tiempo. Eso sí, el tiempo total haciendo tortillas sigue bien contado.

**Ejemplo con números (100 fotos en un segundo):** supongamos que, del tiempo real, `escribirNombre` ocupa el 60 %, `escribirValor` el 30 % y el propio bucle de `serializar` el 10 %.

| Método | Sin inlining (`all/`) | Con inlining (`all/`) | `app/` (en los dos casos) |
|---|---|---|---|
| `escribirNombre` | 60 fotos | ~0 fotos | — |
| `escribirValor` | 30 fotos | ~0 fotos | — |
| `serializar` | 10 fotos | ~100 fotos | 100 fotos |

- **En `all/`** cuenta el método de arriba de la pila. Con inlining, todas las fotos caen en la vuelta del bucle, donde arriba está `serializar`, así que se las lleva todas y los otros dos salen casi a cero, aunque en realidad hacían el 90 % del trabajo. Además, en ese momento `escribirNombre` ya ni está en la pila (su código de esa vuelta ya ha terminado).
- **Por qué cero y no "algo":** las 100 fotos sí se hacen. Lo que pasa es que en cada una JoularJX apunta un nombre en una lista, y con inlining en las 100 apunta "`serializar`". Al final cuenta cuántas veces sale cada nombre: `serializar` 100, `escribirNombre` 0. No hay ninguna foto con su nombre, así que no se le reparte energía.
- **Por qué "casi" cero y no cero exacto:** en el ejemplo, con el inlining ya hecho, sería cero exacto. En una medición real sale "casi" porque hay fotos de antes de que exista el inlining:
  - **El calentamiento:** al principio el código todavía está interpretado o en el compilado rápido, sin inlining. Ahí `escribirNombre` sí tiene su control de salida y sí sale en las fotos. Y JoularJX mide también el calentamiento (lo del `batchSize`), así que esas fotos cuentan en el total.
  - **No siempre se pega en todos los sitios:** el JIT decide llamada por llamada. Si en algún sitio no lo pega (por ejemplo, porque el método que llama ya es muy grande), en ese sitio sigue habiendo llamada y control.
  - **Si le queda algún control dentro** (ver "Matices" justo debajo), las fotos que caigan ahí sí van a su nombre.

  Así que en las iteraciones de medición puede salir a cero, pero sumando todo suele quedar un poco por encima.
- **En `app/`** se busca el primer método de nuestro paquete en la pila, que es `serializar` en los dos casos. Por eso sale 100 con o sin inlining: el total no cambia, solo cambia cómo se reparte por dentro.

**Matices:**

- **El hilo no espera a que termine `serializar` entero:** solo hasta el final de **esa vuelta** del bucle, que dura nanosegundos. La vuelta del bucle no es la salida del método (`serializar` tiene además su propio control de salida al terminar).
- **El método pegado no se vuelve invisible del todo:** si dentro de su código quedara algún control (por ejemplo, un bucle propio), la nota del JIT diría que ese trozo era de `escribirNombre` y la foto sí iría a ella. El problema es cuando el método es tan pequeño que no le queda ningún control dentro, que es justo lo que pasa con los métodos cortos que más se pegan.

**Cuándo hace el JIT el inlining:**

- **Tamaño:** solo con métodos pequeños (getters, setters, métodos de pocas líneas). Los métodos grandes no se pegan aunque se llamen mucho, por dos motivos:
  - **Sale a cuenta solo si el método es pequeño.** Hacer una llamada tiene un coste fijo (saltar al método, preparar los datos, volver), digamos 5 instrucciones. Un método pequeño de 5 instrucciones cuesta 5 de la llamada + 5 de trabajo = 10; pegándolo se queda en 5, la mitad. Un método grande de 1000 instrucciones cuesta 1005; pegándolo se queda en 1000, apenas un 0,5 % menos. No compensa. Es como ir a otra habitación: para coger un boli, el paseo cuesta más que la tarea y compensa tenerlo a mano; para hacer la comida, el paseo da igual.
  - **El código crecería demasiado.** Si un método se llama desde 50 sitios, pegarlo son 50 copias. Con uno pequeño no pasa nada, pero con uno grande el código compilado se hincha y va peor.
- **Frecuencia:** cuantas más veces se llama un método, más fácil es que se pegue. Es una de las optimizaciones de la fase de "compilado optimizado" (ver "Resumen fácil: JVM, JIT...").

**Relación con nuestras pruebas (ojo: no es parte del experimento):**

El inlining es algo que la JVM hace sola, siempre, a cualquier programa Java que se ejecute mucho, para que vaya más rápido. No lo activamos ni sacamos nada de él. La relación con lo nuestro es solo esta:

- Quien hace que los métodos se llamen millones de veces es JMH con sus repeticiones (las iteraciones y el `batchSize`), no el `@Fork` (el fork solo crea la JVM limpia). La cadena es: JMH repite `serializar` millones de veces → el JIT ve que `serializar` y los métodos pequeños que llama se usan muchísimo → durante el **calentamiento** los compila en la versión optimizada → en esa versión hace el inlining. Así que **en las iteraciones de medición el código ya va con inlining**.
- El `batchSize` no está para provocar el inlining: está para fijar el número de operaciones (lo de los corredores, más abajo). El inlining es un efecto secundario de repetir mucho, y pasaría igual con el tiempo fijo de JMH por defecto.
- A nosotros solo nos importa por el efecto secundario: tuerce el desglose por métodos de `all/` (la tabla de 100 fotos de arriba).

Medir con inlining no es malo, al contrario: es lo realista, porque una aplicación de verdad que serializa JSON todo el día también va con inlining. Solo hay que saber que el desglose interno sale torcido.

**Dónde afecta a nuestras mediciones:**

- **`app/` (el total de `serializar` y `deserializar`):** casi nada. Todo lo de dentro ya se sumaba a `serializar`, así que da igual a qué método interno vaya cada foto. La comparación principal entre Jackson y Gson no se ve afectada por esto.
- **`all/` y `calltrees/` (el desglose de métodos internos de Jackson y Gson):** aquí sí. Los métodos pequeños que el JIT ha pegado dentro de otros pueden salir con mucho menos consumo del real, o con ninguno. Hay que tenerlo en cuenta al usar el desglose para explicar por qué una librería consume más que la otra, y va en la sección de limitaciones de la memoria.
- **No confundir con lo de los corredores (siguiente apartado).** Son dos problemas distintos: el sesgo de safepoint afecta a **cómo se reparte** la energía entre los métodos de dentro; lo de los corredores (tiempo fijo u operaciones fijas) afecta a **si los totales de Jackson y Gson se pueden comparar**. Con `batchSize` se arregla lo segundo, pero no lo primero.

**Profiler (de dónde viene todo esto):**

Un profiler es una herramienta que hace fotos de la pila cada pocos milisegundos para ver en qué métodos pasa más tiempo un programa (por ejemplo VisualVM o JProfiler). JoularJX no usa ninguno de estos: las fotos las hace su propio código, integrado en el agente (el método `sample()` de `MonitoringHandler.java`, que llama a `Thread.getAllStackTraces()` cada 10 ms). Pero como lo hace con la misma técnica, en el fondo es un profiler que en vez de repartir tiempo reparte energía, y por eso tiene los mismos problemas. La palabra solo importa porque los estudios sobre este tema hablan de "profilers de Java".

En 2010, Mytkowicz et al. ("Evaluating the Accuracy of Java Profilers", PLDI 2010) probaron cuatro profilers de Java con los mismos programas y vieron que muchas veces no coincidían en cuál era el método más costoso. Si dos no coinciden, al menos uno se equivoca, y una de las causas era justo que solo hacían la foto en los puntos de control. Hay profilers más modernos que hacen la foto sin esperar al control, pero JoularJX no es uno de ellos: usa `Thread.getAllStackTraces()`, que sí espera (comprobado en `MonitoringHandler.java`).

### Tiempo fijo u operaciones fijas (el ejemplo de los corredores)

Dos corredores, uno rápido y uno lento:

- **"Corred 1 hora"** (tiempo fijo, lo que hace JMH por defecto y lo que pasó en agosto): los dos corren 1 hora y gastan una energía parecida, pero el rápido ha hecho 15 km y el lento 8. Mirando solo la energía parecen iguales y no se ve quién es más eficiente.
- **"Corred 10 km"** (operaciones fijas, con `batchSize`): el rápido termina en 40 minutos y el lento en 75. El lento ha estado más tiempo corriendo, así que gasta más. Ahora sí se ve la diferencia.

Jackson y Gson son los corredores, los km son las serializaciones y los julios son la energía. Con operaciones fijas, la librería más eficiente termina antes, JoularJX la ve menos segundos y le asigna menos julios.

### ¿Sirven los resultados de agosto (run1)?

- **Para comparar Jackson y Gson: no.** Se hicieron sin tocar `batchSize`, o sea con tiempo fijo. Por eso las cuatro pruebas salen parecidas (entre 486 y 527 J): reflejan sobre todo que duraron lo mismo, no cuál gasta menos. Además, según la tabla de JMH, Jackson serializar es aproximadamente el doble de rápido que Gson, así que en el mismo tiempo hizo el doble de serializaciones y aun así gastó menos julios en total.
- **Para demostrar que el montaje funciona: sí.** JoularJX se engancha bien a JMH, filtra nuestras funciones y genera los CSV.

Las mediciones buenas serán las que se hagan fijando las operaciones con `batchSize`.

**Qué resultados poner en la memoria:**

- **Principal:** el consumo de cada librería (serializar y deserializar), comparado en igualdad de repeticiones → dice **quién gasta menos**.
- **Con distintos tamaños de JSON** (pequeño / mediano / grande): igual que un coche puede gastar menos en ciudad y otro en carretera, una librería puede ganar con JSON pequeños y la otra con grandes.
- **Varias ejecuciones de cada prueba** (run1, run2...) con media y desviación → dice si JoularJX es fiable (objetivo de variabilidad).
- **Desglose por funciones internas de cada librería** (carpeta `all/`, o `calltrees/`) → dice **por qué** una gasta más que la otra. Aquí sí interesa `all/`, aunque para la comparación básica se use `app/`.
- **Limitaciones** que se observen (variación entre ejecuciones, consumo del propio agente...).

### Ideas para ampliar (para el análisis del TFG)

- Repetir cada medición varias veces (5-10) y promediar, para tener resultados estadísticamente sólidos (esto es lo más importante).
- Añadir objetos de distintos tamaños de payload (pequeño / mediano / grande), como pide el anteproyecto.
- Añadir un objeto "complejo" (anidado, con listas de listas) además del simple.
- Probar distintos valores de `stack-monitoring-sample-rate` para ver el trade-off precisión vs overhead (sección de limitaciones).
- Explorar los datos adicionales (`evolution/` para la evolución en el tiempo, `calltrees/` para hotspots) como material complementario. Con el JoularJX 3.1.0 original no se escriben en nuestros benchmarks; hace falta el arreglo (ver "Fallo de JoularJX 3.1.0...").

## Guardar las mediciones buenas en resultados/

### Por qué hace falta (el tema del .gitignore)

El `.gitignore` es la lista de cosas que Git NO sube a GitHub. En este proyecto tiene `joularjx-result/`, lo cual está bien puesto (no queremos subir cada resultado de cada prueba suelta), pero tiene una consecuencia importante: **las mediciones solo existen en el portátil**. Si se pierde el disco, se pierden los datos.

La carpeta `resultados/` **no** está ignorada, así que lo que se meta ahí sí viaja a GitHub. De ahí la rutina: cuando una tanda de mediciones sea buena (de las que van a la memoria), se copia a `resultados/` y queda a salvo y versionada.

### Solo para resultados antiguos: recuperar la propiedad de los ficheros

Desde que se dan los permisos con el grupo `powercap` (ver Paso 3), ya no se ejecuta con `sudo` y los resultados nuevos salen a nuestro nombre, así que esto **ya no hace falta**.

Solo sirve para las carpetas de resultados que se generaron antes, ejecutando con `sudo`, que quedaron a nombre de root. Si al moverlas o copiarlas sale `Permiso denegado`, se arregla así (una vez):

```bash
sudo chown -R $USER:$USER ~/Escritorio/tfg/pruebas
```

### Copiar la tanda con nombres legibles

Las carpetas que genera JoularJX se llaman tipo `14879-1787756656320` (PID + timestamp), que no dice nada. Al copiarlas se les pone un nombre que se entienda.

```bash
cd ~/Escritorio/tfg
mkdir -p resultados/jackson-gson-benchmark/2026-08-24_run1

cp -r pruebas/jackson-gson-benchmark/joularjx-result/CARPETA_1 \
      resultados/jackson-gson-benchmark/2026-08-24_run1/gson-deserializar
cp -r pruebas/jackson-gson-benchmark/joularjx-result/CARPETA_2 \
      resultados/jackson-gson-benchmark/2026-08-24_run1/gson-serializar
cp -r pruebas/jackson-gson-benchmark/joularjx-result/CARPETA_3 \
      resultados/jackson-gson-benchmark/2026-08-24_run1/jackson-deserializar
cp -r pruebas/jackson-gson-benchmark/joularjx-result/CARPETA_4 \
      resultados/jackson-gson-benchmark/2026-08-24_run1/jackson-serializar
```

Notas:
- `cp -r` copia la carpeta entera con todo lo de dentro (no solo el CSV). Merece la pena: dentro va también `calltrees/` y `evolution/` (y `runtime/` en las tandas antiguas), que hoy no usamos pero que pueden hacer falta en el análisis. Pesan poco.
- Lo de `run1` es a propósito: como hay que repetir las mediciones varias veces para promediar, luego habrá `run2`, `run3`... y así no se mezclan.
- Para saber qué carpeta es cuál, o se mira el log de la ejecución (JoularJX imprime `Results will be stored in joularjx-result/XXXX/` antes de cada benchmark), o se mira dentro del CSV qué método aparece.

### Generar un resumen con las cifras clave

Esto rebusca dentro de las cuatro carpetas las líneas que importan (las de julios de cada método) y las junta en un solo fichero, para no tener que abrir cuatro CSV distintos:

```bash
cd ~/Escritorio/tfg
grep -rh "Benchmark\.\(serializar\|deserializar\)," \
  resultados/jackson-gson-benchmark/2026-08-24_run1/*/app/total/methods/joularJX-*-filtered-methods-energy.csv \
  > resultados/jackson-gson-benchmark/2026-08-24_run1/resumen.csv

cat resultados/jackson-gson-benchmark/2026-08-24_run1/resumen.csv
```

El `>` significa "guarda la salida en este fichero" en vez de imprimirla por pantalla.

### Cómo está organizado `resultados/` (desde el 10/12/2026)

Una carpeta por prueba (igual que en `pruebas/`), y dentro una carpeta por ejecución con fecha y nombre que diga qué es. Cada ejecución lleva un `notas.txt` de una línea (qué comando y qué demuestra) y, en las nuevas, `salida.txt` con lo que salió por la terminal.

```
resultados/
├── ejemplo-basico/
│   └── 2026-12-10_verificacion/                       → la del 3.3.3 (main 0 J, 20 J al agente)
├── ejemplo-fallo/
│   ├── 2026-12-09_jar-original/                       → solo 2 CSV (el fallo)
│   └── 2026-12-09_jar-arreglado/                      → los 12 ficheros
├── ejemplo-fin-hilo/
│   ├── A_sin-pausa/  B_con-pausa/  C_diez-vueltas/
│   └── resumen.csv                                    → la tabla del 3.3.3
└── jackson-gson-benchmark/
    ├── 2026-08-24_run1/                               → primera tanda (config antigua)
    │   ├── gson-serializar/  gson-deserializar/
    │   ├── jackson-serializar/  jackson-deserializar/
    │   └── resumen.csv                                → las 4 cifras de julios, juntas
    ├── 2026-12-08_gson-deserializar_antes-arreglo/    → la tabla del fallo ("25 de 42")
    └── 2026-12-09_gson-deserializar_despues-arreglo/  → la tabla del fallo ("35 de 35")
```

Las tandas definitivas de Jackson y Gson irán en `jackson-gson-benchmark/` como `2026-XX-XX_run2/`, `run3/`, etc. El jar original de JoularJX (`pruebas/ejemplo-fallo/*.jar`) no se sube a Git (está en el `.gitignore`).

## Siguiente paso pendiente

El montaje completo funciona de punta a punta. Lo que queda es el trabajo de análisis del TFG: repetir las mediciones varias veces (run2, run3...) para promediar, ampliar los casos de prueba (tamaños de payload, objeto complejo), ir guardando cada tanda en `resultados/`, y redactar el análisis comparativo (consumo por operación, hotspots, limitaciones).

## pom.xml completo de referencia

Este es el `pom.xml` entero, con las dependencias (Paso 2 de la sección de Maven) y los dos plugins (Paso 5) ya montados juntos. Si en algún momento hay dudas de dónde va cada cosa, este es el fichero final tal cual debe quedar:

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0">
    <modelVersion>4.0.0</modelVersion>

    <groupId>com.tfg</groupId>
    <artifactId>jsonbench</artifactId>
    <version>1.0</version>
    <packaging>jar</packaging>

    <properties>
        <maven.compiler.source>17</maven.compiler.source>
        <maven.compiler.target>17</maven.compiler.target>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>

    <dependencies>
        <!-- Jackson -->
        <dependency>
            <groupId>com.fasterxml.jackson.core</groupId>
            <artifactId>jackson-databind</artifactId>
            <version>2.18.2</version>
        </dependency>

        <!-- Gson -->
        <dependency>
            <groupId>com.google.code.gson</groupId>
            <artifactId>gson</artifactId>
            <version>2.11.0</version>
        </dependency>

        <!-- JMH -->
        <dependency>
            <groupId>org.openjdk.jmh</groupId>
            <artifactId>jmh-core</artifactId>
            <version>1.37</version>
        </dependency>
        <dependency>
            <groupId>org.openjdk.jmh</groupId>
            <artifactId>jmh-generator-annprocess</artifactId>
            <version>1.37</version>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
                <version>3.13.0</version>
                <configuration>
                    <annotationProcessorPaths>
                        <path>
                            <groupId>org.openjdk.jmh</groupId>
                            <artifactId>jmh-generator-annprocess</artifactId>
                            <version>1.37</version>
                        </path>
                    </annotationProcessorPaths>
                </configuration>
            </plugin>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-shade-plugin</artifactId>
                <version>3.5.1</version>
                <executions>
                    <execution>
                        <phase>package</phase>
                        <goals><goal>shade</goal></goals>
                        <configuration>
                            <finalName>benchmarks</finalName>
                            <transformers>
                                <transformer implementation="org.apache.maven.plugins.shade.resource.ManifestResourceTransformer">
                                    <mainClass>org.openjdk.jmh.Main</mainClass>
                                </transformer>
                            </transformers>
                        </configuration>
                    </execution>
                </executions>
            </plugin>
        </plugins>
    </build>
</project>
```
