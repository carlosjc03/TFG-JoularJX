# Cambios de redacción: capítulos 1 y 2

Cada bloque es un párrafo entero: primero cómo estaba y después cómo queda. Los cambios ya están aplicados en tus archivos.

---

## Capítulo 1 (introduccion.tex)

### 1. 1.2 – herramientas genéricas

**Antes**

```latex
La cantidad de energía que consume un programa no es fácil de medir. Existen varias formas de conocer el consumo del equipo en su conjunto, como usar medidores físicos que se conectan a la corriente, o programas que leen los sensores internos del ordenador (como HWiNFO o HWMonitor) y estiman los vatios que usa el equipo en tiempo real. El problema de estas herramientas es que miden el consumo de todo el equipo, por lo que no es posible saber exactamente cuál es el de una aplicación o programa en concreto que se está ejecutando. Además, un programa está formado internamente por muchas partes que se encargan de realizar tareas distintas (como leer un fichero o procesar datos), y cada una de ellas necesita una cantidad de energía diferente.
```

**Después**

```latex
La cantidad de energía que consume un programa no es fácil de medir. Existen varias formas de conocer el consumo del equipo en su conjunto, como usar medidores físicos que se conectan a la corriente, o programas que leen los sensores internos del ordenador (como HWiNFO o HWMonitor) y estiman los vatios que usa el equipo en tiempo real. El problema de estas herramientas es que solo ofrecen ese consumo global, por lo que no es posible saber exactamente cuál es el de una aplicación o programa en concreto que se está ejecutando. Además, un programa está formado internamente por muchas partes que se encargan de realizar tareas distintas (como leer un fichero o procesar datos), y cada una de ellas necesita una cantidad de energía diferente.
```

### 2. 1.2 – JoularJX repetido · 1.2 – idea repetida · 1.2 – «métodos» con otro sentido

**Antes**

```latex
Por tanto, para mejorar la eficiencia energética de un software, no basta con saber cuánto consume el equipo a nivel global, sino que habría que poder medir cada programa por separado y conocer qué partes son las que más consumen, para así optimizarlas. Los métodos anteriores no son suficientes para ello, y es aquí donde aparecen herramientas más específicas para este problema, como JoularJX. JoularJX es un agente Java de código abierto desarrollado por el investigador Adel Noureddine en la Université de Pau et des Pays de l'Adour \cite{joularjx2022, joularjxrepo}, el cual permite medir, de forma aproximada, cuánta energía consume cada método de un programa por separado, y así identificar cuáles son los que más consumen para poder optimizarlos \cite{joularjx3}.
```

**Después**

```latex
Por tanto, para mejorar la eficiencia energética de un software, no basta con saber cuánto consume el equipo a nivel global, sino que habría que poder medir cada programa por separado y conocer qué partes son las que más consumen, para así optimizarlas. Estas formas de medir no son suficientes para ello, y es aquí donde aparecen herramientas más específicas para este problema, como JoularJX, un agente Java de código abierto desarrollado por el investigador Adel Noureddine en la Université de Pau et des Pays de l'Adour \cite{joularjx2022, joularjxrepo}, el cual permite medir, de forma aproximada, cuánta energía consume cada método de un programa por separado \cite{joularjx3}.
```

### 3. 1.2 – «De hecho»

**Antes**

```latex
De hecho, que JoularJX esté diseñado específicamente para Java es un detalle importante, ya que es uno de los lenguajes más utilizados a nivel global (sobre todo en servidores y aplicaciones empresariales que están en uso durante todo el día), por lo que cualquier mejora en su consumo, por pequeña que sea, se multiplica por miles de equipos, lo que a gran escala supone un ahorro considerable.
```

**Después**

```latex
Que JoularJX esté diseñado específicamente para Java es un detalle importante, ya que es uno de los lenguajes más utilizados a nivel global (sobre todo en servidores y aplicaciones empresariales que están en uso durante todo el día), por lo que cualquier mejora en su consumo, por pequeña que sea, se multiplica por miles de equipos, lo que a gran escala supone un ahorro considerable.
```

### 4. 1.2 – «formato» repetido

**Antes**

```latex
Además de estudiar JoularJX en sí, se aplicará a un caso real, comparando el consumo energético de \textbf{Jackson} \cite{jackson} y \textbf{Gson} \cite{gson}, dos de las librerías de Java más conocidas para procesar datos en formato JSON, que es el formato más habitual para intercambiar datos entre aplicaciones. Las dos hacen lo mismo, pero están programadas de forma muy distinta, lo que permitirá comparar su consumo y ver las diferencias entre ambas.
```

**Después**

```latex
Además de estudiar JoularJX en sí, se aplicará a un caso real, comparando el consumo energético de \textbf{Jackson} \cite{jackson} y \textbf{Gson} \cite{gson}, dos de las librerías de Java más conocidas para procesar datos en formato JSON, que es el más habitual para intercambiar datos entre aplicaciones. Las dos hacen lo mismo, pero están programadas de forma muy distinta, lo que permitirá comparar su consumo y ver las diferencias entre ambas.
```

### 5. Objetivos – bullet 5

**Antes**

```latex
\begin{itemize} \item \textbf{Entender cómo mide JoularJX la energía que utiliza cada método} de un programa Java, viendo cómo funciona como agente, cómo detecta qué parte del programa se está ejecutando en cada momento y de dónde obtiene los datos de energía. \item \textbf{Instalar y configurar JoularJX en un entorno GNU/Linux}, documentando el proceso paso a paso y comprobando que el sistema puede acceder a los datos de consumo del procesador. \item \textbf{Preparar un banco de pruebas con Jackson y Gson} para medir su consumo en operaciones equivalentes de lectura y escritura de datos JSON. \item \textbf{Ejecutar las mediciones y comparar ambas librerías}, analizando el consumo total, el de cada método y qué partes consumen más energía. \item \textbf{Evaluar el comportamiento de JoularJX}, analizando la estabilidad de sus mediciones al repetir una misma prueba, el sobrecoste que introduce (comparando ejecuciones con y sin la propia herramienta) y la coherencia entre el consumo por método y los tiempos medidos con JMH, ya que no existe una referencia con la que comprobar directamente el consumo que asigna a cada método. \end{itemize}
```

**Después**

```latex
\begin{itemize} \item \textbf{Entender cómo mide JoularJX la energía que utiliza cada método} de un programa Java, viendo cómo funciona como agente, cómo detecta qué parte del programa se está ejecutando en cada momento y de dónde obtiene los datos de energía. \item \textbf{Instalar y configurar JoularJX en un entorno GNU/Linux}, documentando el proceso paso a paso y comprobando que el sistema puede acceder a los datos de consumo del procesador. \item \textbf{Preparar un banco de pruebas con Jackson y Gson} para medir su consumo en operaciones equivalentes de lectura y escritura de datos JSON. \item \textbf{Ejecutar las mediciones y comparar ambas librerías}, analizando el consumo total, el de cada método y qué partes consumen más energía. \item \textbf{Evaluar el comportamiento de JoularJX}, estudiando la estabilidad de sus mediciones al repetir una misma prueba, el sobrecoste que introduce (comparando ejecuciones con y sin la propia herramienta) y la coherencia entre el consumo por método y los tiempos medidos con JMH, ya que no existe una referencia con la que comprobar directamente el consumo que asigna a cada método. \end{itemize}
```

---

## Capítulo 2 (estudioTeorico.tex)

### 6. 2.1 – «no solo… sino también»

**Antes**

```latex
En este capítulo se presenta la base teórica sobre la que se apoya este trabajo. El repaso de lo que ya se ha investigado sobre el consumo energético del software es un aspecto clave, no solo para poder partir de enfoques y herramientas que ya han sido utilizados por otros investigadores (evitando así empezar desde cero), sino también para justificar por qué se ha elegido JoularJX e interpretar correctamente sus mediciones.
```

**Después**

```latex
En este capítulo se presenta la base teórica sobre la que se apoya este trabajo. Repasar lo que ya se ha investigado sobre el consumo energético del software permite partir de enfoques y herramientas que otros investigadores ya han utilizado, en lugar de empezar desde cero, y también justificar por qué se ha elegido JoularJX e interpretar correctamente sus mediciones.
```

### 7. 2.2.1 – «ya… anteriormente»

**Antes**

```latex
Como ya se ha comentado anteriormente, la ingeniería del software sostenible, o \emph{green software}, es la disciplina que considera el consumo energético del software como un criterio de calidad más durante el desarrollo de una aplicación. El interés en este ámbito sigue creciendo, ya que el sector de las tecnologías de la información es uno de los que más electricidad consume a nivel mundial. De hecho, solo los centros de datos suponen en torno al 1,3\% del consumo eléctrico global, una cifra que se acerca al 4\% si se suman las redes de telecomunicaciones. A esto se añade su impacto en la huella de carbono, puesto que en 2022 este sector fue responsable de alrededor del 1,7\% de las emisiones mundiales de CO\textsubscript{2} \cite{css2024it}.
```

**Después**

```latex
Como ya se ha comentado, la ingeniería del software sostenible, o \emph{green software}, es la disciplina que considera el consumo energético del software como un criterio de calidad más durante el desarrollo de una aplicación. El interés en este ámbito sigue creciendo, ya que el sector de las tecnologías de la información es uno de los que más electricidad consume a nivel mundial. De hecho, solo los centros de datos suponen en torno al 1,3\% del consumo eléctrico global, una cifra que se acerca al 4\% si se suman las redes de telecomunicaciones. A esto se añade su impacto en la huella de carbono, puesto que en 2022 este sector fue responsable de alrededor del 1,7\% de las emisiones mundiales de CO\textsubscript{2} \cite{css2024it}.
```

### 8. 2.2.1 – «no solo se limitaron» · 2.2.1 – «muestra» repetido y gerundio

**Antes**

```latex
Una de las ideas clave del green software es que un mismo problema puede resolverse de formas diferentes, y cada una de ellas implica un consumo de energía distinto. Esto se puede ver, por ejemplo, a la hora de elegir un lenguaje de programación, ya que en el estudio de Pereira et al. se comparó el consumo de 27 lenguajes ejecutando las mismas tareas y se encontraron grandes diferencias: tomando el lenguaje C como referencia, Java necesitaba alrededor del doble de energía, mientras que Python llegaba a consumir unas 75 veces más \cite{pereira2017}. Estas diferencias no solo se limitaron a la energía, ya que Python resultó también unas 70 veces más lento que C, lo que muestra que el consumo y el tiempo de ejecución suelen estar muy relacionados. En la Figura~\ref{fig:consumo-lenguajes} se muestran estas diferencias de consumo en algunos de los lenguajes más conocidos, demostrando así que la tecnología que se elige para desarrollar un programa tiene un impacto directo en el consumo de recursos.
```

**Después**

```latex
Una de las ideas clave del green software es que un mismo problema puede resolverse de formas diferentes, y cada una de ellas implica un consumo de energía distinto. Esto se puede ver, por ejemplo, a la hora de elegir un lenguaje de programación, ya que en el estudio de Pereira et al. se comparó el consumo de 27 lenguajes ejecutando las mismas tareas y se encontraron grandes diferencias: tomando el lenguaje C como referencia, Java necesitaba alrededor del doble de energía, mientras que Python llegaba a consumir unas 75 veces más \cite{pereira2017}. Estas diferencias no se limitaron a la energía, ya que Python resultó también unas 70 veces más lento que C, lo que muestra que el consumo y el tiempo de ejecución suelen estar muy relacionados. En la Figura~\ref{fig:consumo-lenguajes} se recogen estas diferencias de consumo en algunos de los lenguajes más conocidos, y en ella se aprecia que la tecnología que se elige para desarrollar un programa tiene un impacto directo en el consumo de recursos.
```

### 9. 2.2.2 – «baja»

**Antes**

```latex
Para medir el consumo energético existen numerosas herramientas, que pueden clasificarse según el grado de detalle que ofrecen. Las más sencillas simplemente miden el consumo total de un equipo y muestran el valor real de la energía utilizada, mientras que otras llegan a estimar el consumo de un programa concreto o incluso de cada uno de sus métodos, como es el caso de JoularJX. Estas últimas no pueden medirlo directamente, ya que el hardware solo ofrece el consumo total, así que lo calculan repartiendo esa energía en función del uso que cada proceso hace del procesador \cite{joularjx2022, joularjxrepo}. El problema es que, cuanto más baja una herramienta a este nivel de detalle, más útil resulta para mejorar el código, pero menos exactos son sus resultados, y de ahí la importancia de comprobar hasta qué punto son fiables.
```

**Después**

```latex
Para medir el consumo energético existen numerosas herramientas, que pueden clasificarse según el grado de detalle que ofrecen. Las más sencillas simplemente miden el consumo total de un equipo y muestran el valor real de la energía utilizada, mientras que otras llegan a estimar el consumo de un programa concreto o incluso de cada uno de sus métodos, como es el caso de JoularJX. Estas últimas no pueden medirlo directamente, ya que el hardware solo ofrece el consumo total, así que lo calculan repartiendo esa energía en función del uso que cada proceso hace del procesador \cite{joularjx2022, joularjxrepo}. El problema es que, cuanto mayor es el nivel de detalle de una herramienta, más útil resulta para mejorar el código, pero menos exactos son sus resultados, y de ahí la importancia de comprobar hasta qué punto son fiables.
```

### 10. 2.2.2 – repetición con el párrafo anterior · 2.2.2 – enlace tras el cambio anterior · 2.2.2 – «sí que» (1)

**Antes**

```latex
Algunas solo muestran el consumo total del sistema, como \texttt{perf} en Linux, que lee directamente los contadores de energía del procesador (explicados en la Sección~\ref{subsec:rapl}), pero otras, como PowerJoular \cite{joularjx2022}, Scaphandre \cite{scaphandre} o PowerAPI \cite{fieni2024powerapi}, sí que distinguen cuánta energía consume cada programa en ejecución. Sin embargo, ninguna de ellas permite saber qué partes específicas del código son las responsables de ese consumo.
```

**Después**

```latex
Entre las que miden el consumo de todo el sistema se encuentra \texttt{perf} en Linux, que lee directamente los contadores de energía del procesador (explicados en la Sección~\ref{subsec:rapl}), mientras que otras, como PowerJoular \cite{joularjx2022}, Scaphandre \cite{scaphandre} o PowerAPI \cite{fieni2024powerapi}, sí distinguen cuánta energía consume cada programa en ejecución. Sin embargo, ninguna de ellas permite saber qué partes específicas del código son las responsables de ese consumo.
```

### 11. 2.2.2 – «sí que» (2) · 2.2.2 – «poco ideal»

**Antes**

```latex
En el caso de Java, sí que existen algunas herramientas que llegan a medir el consumo de cada método por separado, aunque cuentan con una serie de limitaciones a tener en cuenta. jRAPL \cite{liu2015jrapl} es una librería que permite medir la energía de un fragmento de código, pero para ello obliga a modificar el propio programa, escribiendo a mano instrucciones que marquen dónde empieza y dónde acaba la parte que se quiere medir, y además lleva años sin actualizarse. Jalen \cite{noureddine2012jalen}, desarrollada por el mismo autor que JoularJX, mide la energía de cada método sin que el programador tenga que tocar el código, aunque en su primera versión lo conseguía modificando el programa por dentro de forma automática al ejecutarlo, lo que añadía un consumo adicional que acababa alterando la propia medición. Más adelante surgió una nueva versión que utilizaba muestreo, la misma técnica que usa actualmente JoularJX, herramienta que acabó convirtiéndose en su sucesora \cite{joularjxrepo}. Por último, JEPO \cite{kumar2019jepo} es un plugin para el IDE Eclipse, el cual surgió de un trabajo de investigación, que también mide por método, aunque para ello inserta código en cada uno de ellos para medir su consumo, lo que lo hace poco ideal para programas con muchas líneas de código.
```

**Después**

```latex
En el caso de Java, sí existen algunas herramientas que llegan a medir el consumo de cada método por separado, aunque cuentan con una serie de limitaciones a tener en cuenta. jRAPL \cite{liu2015jrapl} es una librería que permite medir la energía de un fragmento de código, pero para ello obliga a modificar el propio programa, escribiendo a mano instrucciones que marquen dónde empieza y dónde acaba la parte que se quiere medir, y además lleva años sin actualizarse. Jalen \cite{noureddine2012jalen}, desarrollada por el mismo autor que JoularJX, mide la energía de cada método sin que el programador tenga que tocar el código, aunque en su primera versión lo conseguía modificando el programa por dentro de forma automática al ejecutarlo, lo que añadía un consumo adicional que acababa alterando la propia medición. Más adelante surgió una nueva versión que utilizaba muestreo, la misma técnica que usa actualmente JoularJX, herramienta que acabó convirtiéndose en su sucesora \cite{joularjxrepo}. Por último, JEPO \cite{kumar2019jepo} es un plugin para el IDE Eclipse, el cual surgió de un trabajo de investigación, que también mide por método, aunque para ello inserta código en cada uno de ellos para medir su consumo, lo que lo hace poco adecuado para programas con muchas líneas de código.
```

### 12. 2.2.2 – tabla

**Antes**

```latex
En la Tabla~\ref{tab:herramientas} que aparece a continuación, se resumen las principales características de estas herramientas. JoularJX es la única que mide a nivel de método sin necesidad de modificar el código y que, además, sigue en desarrollo activo y funciona en varios sistemas operativos.
```

**Después**

```latex
En la Tabla~\ref{tab:herramientas} se resumen las principales características de estas herramientas. JoularJX es la única que mide a nivel de método sin necesidad de modificar el código y que, además, sigue en desarrollo activo y funciona en varios sistemas operativos.
```

### 13. 2.3.1 – «Además» en dos párrafos seguidos

**Antes**

```latex
Además, el procesador se divide en varias zonas, llamadas dominios, cada una con su propio contador. Lo normal es que haya un dominio para el procesador entero, otro para los núcleos y, en algunos casos, otro para la memoria RAM, pero como no todos los procesadores son iguales, hay que comprobar cuáles están disponibles en el equipo que se vaya a utilizar, ya que en función de ellos los valores que se miden podrían ser diferentes.
```

**Después**

```latex
RAPL divide el procesador en varias zonas, llamadas dominios, cada una con su propio contador. Lo normal es que haya un dominio para el procesador entero, otro para los núcleos y, en algunos casos, otro para la memoria RAM, pero como no todos los procesadores son iguales, hay que comprobar cuáles están disponibles en el equipo que se vaya a utilizar, ya que en función de ellos los valores que se miden podrían ser diferentes.
```

### 14. 2.3.1 – «datos» repetido

**Antes**

```latex
En GNU/Linux, el sistema operativo es el que se encarga de dar acceso a estos contadores a través del subsistema \emph{powercap}, que los muestra como ficheros dentro de la carpeta \texttt{/sys/class/powercap}. Cada dominio tiene su propio fichero (\texttt{energy\_uj}), el cual contiene la energía (medida en microjulios) que se ha consumido hasta ese momento y al que cualquier programa puede acceder para conocer esos datos. Es de dichos ficheros de donde JoularJX obtiene los datos de consumo en Linux, aunque desde 2020 solo se pueden leer con permisos de administrador, porque se descubrió que a partir de esos valores se podían deducir otros datos del equipo, como claves de cifrado \cite{lipp2021platypus}. Por ello, para que estas herramientas puedan leerlos sin ejecutarse como administrador, hay que dar permiso de lectura sobre estos ficheros, como se explica en el Capítulo~\ref{cha:desarrollo}.
```

**Después**

```latex
En GNU/Linux, el sistema operativo es el que se encarga de dar acceso a estos contadores a través del subsistema \emph{powercap}, que los muestra como ficheros dentro de la carpeta \texttt{/sys/class/powercap}. Cada dominio tiene su propio fichero (\texttt{energy\_uj}), el cual contiene la energía (medida en microjulios) que se ha consumido hasta ese momento y al que cualquier programa puede acceder. Es de dichos ficheros de donde JoularJX obtiene los datos de consumo en Linux, aunque desde 2020 solo se pueden leer con permisos de administrador, porque se descubrió que a partir de esos valores se podían deducir otros datos del equipo, como claves de cifrado \cite{lipp2021platypus}. Por ello, para que estas herramientas puedan leerlos sin ejecutarse como administrador, hay que dar permiso de lectura sobre estos ficheros, como se explica en el Capítulo~\ref{cha:desarrollo}.
```

### 15. 2.3.2.1 – «simplemente basta»

**Antes**

```latex
Para ello, Java cuenta con la API \texttt{java.lang.instrument}, que permite a la JVM cargar un agente junto al programa añadiendo la opción \texttt{-javaagent} al arrancarlo. Como JoularJX es uno de estos agentes, no hay que modificar ni recompilar el programa que se quiere analizar, y simplemente basta con ejecutarlo para que JoularJX se inicie y empiece a medir.
```

**Después**

```latex
Para ello, Java cuenta con la API \texttt{java.lang.instrument}, que permite a la JVM cargar un agente junto al programa añadiendo la opción \texttt{-javaagent} al arrancarlo. Como JoularJX es uno de estos agentes, no hay que modificar ni recompilar el programa que se quiere analizar, y basta con ejecutarlo para que JoularJX se inicie y empiece a medir.
```

### 16. 2.3.2.2 – «Además de eso»

**Antes**

```latex
Una vez en ejecución, lo primero que necesita JoularJX es saber cuánta energía está consumiendo el procesador, y la manera en la que lo consigue depende del sistema operativo. En GNU/Linux lee directamente los contadores RAPL explicados anteriormente, usando por lo general el del procesador y, si el equipo también lo tiene, el de la memoria RAM. En Windows, sin embargo, el sistema no ofrece de serie ninguna forma de leer estos contadores, por lo que es necesario instalar un driver RAPL para acceder a ellos, desarrollado por Hubblo, los autores de Scaphandre. Además de eso, hay que instalar un programa llamado Power Monitor for Windows, que hace de intermediario, leyendo los datos a través del driver y pasándoselos a JoularJX en tiempo real \cite{winpowermonitor, joularjxrepo}. En macOS se utiliza \texttt{powermetrics}, una herramienta que ya viene con el sistema, y en dispositivos como la Raspberry Pi, que no tienen estos contadores, JoularJX no puede medir el consumo directamente, así que lo calcula mediante unos modelos que sus creadores prepararon para cada uno de ellos \cite{joularjx2022, joularjxrepo}.
```

**Después**

```latex
Una vez en ejecución, lo primero que necesita JoularJX es saber cuánta energía está consumiendo el procesador, y la manera en la que lo consigue depende del sistema operativo. En GNU/Linux lee directamente los contadores RAPL explicados anteriormente, usando por lo general el del procesador y, si el equipo también lo tiene, el de la memoria RAM. En Windows, sin embargo, el sistema no ofrece de serie ninguna forma de leer estos contadores, por lo que es necesario instalar un driver RAPL para acceder a ellos, desarrollado por Hubblo, los autores de Scaphandre. También hay que instalar un programa llamado Power Monitor for Windows, que hace de intermediario, leyendo los datos a través del driver y pasándoselos a JoularJX en tiempo real \cite{winpowermonitor, joularjxrepo}. En macOS se utiliza \texttt{powermetrics}, una herramienta que ya viene con el sistema, y en dispositivos como la Raspberry Pi, que no tienen estos contadores, JoularJX no puede medir el consumo directamente, así que lo calcula mediante unos modelos que sus creadores prepararon para cada uno de ellos \cite{joularjx2022, joularjxrepo}.
```

### 17. 2.3.3 – «se usa» e «intercambiar»

**Antes**

```latex
JSON (\emph{JavaScript Object Notation}) es un formato de texto que se usa para guardar e intercambiar datos estructurados \cite{rfc8259}. Aunque surgió a partir de JavaScript, hoy en día se usa en casi cualquier lenguaje y es la forma más común de intercambiar información entre programas, sobre todo en las aplicaciones web. Un documento JSON está formado por pares de clave y valor, donde cada valor puede ser un texto, un número, una lista u otro objeto. Por ejemplo, los datos de una persona podrían representarse de la siguiente manera:
```

**Después**

```latex
JSON (\emph{JavaScript Object Notation}) es un formato de texto para guardar e intercambiar datos estructurados \cite{rfc8259}. Aunque surgió a partir de JavaScript, hoy en día está presente en casi cualquier lenguaje y es la forma más común de comunicar programas entre sí, sobre todo en las aplicaciones web. Un documento JSON está formado por pares de clave y valor, donde cada valor puede ser un texto, un número, una lista u otro objeto. Por ejemplo, los datos de una persona podrían representarse de la siguiente manera:
```

### 18. 2.3.3 – dos «además»

**Antes**

```latex
Gson \cite{gson} es la alternativa desarrollada por Google, que cumple la misma función que Jackson pero con un enfoque más sencillo. Se trata de una única librería, que no depende de ninguna otra y está pensada para ser fácil de usar. En cuanto a su funcionamiento, ignora los métodos \emph{get} y \emph{set} y lee los atributos directamente del objeto, incluidos los privados, y además siempre trabaja con caracteres, por lo que, cuando los datos llegan en forma de bytes, primero tiene que convertirlos. Además, a diferencia de Jackson, Gson ya no recibe funcionalidades nuevas, sino que solo se corrigen sus errores.
```

**Después**

```latex
Gson \cite{gson} es la alternativa desarrollada por Google, que cumple la misma función que Jackson pero con un enfoque más sencillo. Se trata de una única librería, que no depende de ninguna otra y está pensada para ser fácil de usar. En cuanto a su funcionamiento, ignora los métodos \emph{get} y \emph{set} y lee los atributos directamente del objeto, incluidos los privados, y siempre trabaja con caracteres, por lo que, cuando los datos llegan en forma de bytes, primero tiene que convertirlos. Además, a diferencia de Jackson, Gson ya no recibe funcionalidades nuevas, sino que solo se corrigen sus errores.
```

### 19. 2.3.3 – «cumplen la misma función» repetido · 2.3.3 – «diferencia» repetido

**Antes**

```latex
Debido a que Jackson y Gson cumplen la misma función y se utilizan prácticamente de la misma manera, compararlas permite ver cómo influye su funcionamiento interno en el consumo, algo para lo que no se han encontrado estudios previos. De este modo, si al medir su consumo aparece alguna diferencia, esa diferencia vendrá de cómo está hecha cada una, ya que el código que se utiliza es el mismo en ambos casos.
```

**Después**

```latex
Como ambas librerías se utilizan prácticamente de la misma manera, compararlas permite ver cómo influye su funcionamiento interno en el consumo, algo para lo que no se han encontrado estudios previos. De este modo, si al medir su consumo aparece alguna diferencia, esta vendrá de cómo está hecha cada una, ya que el código que se utiliza es el mismo en ambos casos.
```

### 20. 2.3.4 – «como por ejemplo»

**Antes**

```latex
Para solucionar todo esto se utiliza JMH, que se encarga de controlar estos factores. Antes de empezar a medir, ejecuta el código muchas veces sin tenerlo en cuenta para darle tiempo a la JVM a optimizarlo, lo que se conoce como iteraciones de calentamiento, y solo después toma las mediciones reales. Además, recoge los resultados de cada método para que la JVM no los descarte y repite esas mediciones en varios procesos independientes para que una ejecución no influya en las demás, de manera que en vez de dar un único valor, ofrece un resultado estadístico con su media y su margen de error. Para usarlo tan solo hay que escribir la anotación \texttt{@Benchmark} en los métodos que se quieren medir, y entre sus opciones de configuración, también permite elegir qué se va a medir, como por ejemplo el tiempo medio que tarda cada llamada o el número de operaciones que logra hacer por segundo.
```

**Después**

```latex
Para solucionar todo esto se utiliza JMH, que se encarga de controlar estos factores. Antes de empezar a medir, ejecuta el código muchas veces sin tenerlo en cuenta para darle tiempo a la JVM a optimizarlo, lo que se conoce como iteraciones de calentamiento, y solo después toma las mediciones reales. Además, recoge los resultados de cada método para que la JVM no los descarte y repite esas mediciones en varios procesos independientes para que una ejecución no influya en las demás, de manera que en vez de dar un único valor, ofrece un resultado estadístico con su media y su margen de error. Para usarlo tan solo hay que escribir la anotación \texttt{@Benchmark} en los métodos que se quieren medir, y entre sus opciones de configuración, también permite elegir qué se va a medir, por ejemplo, el tiempo medio que tarda cada llamada o el número de operaciones que logra hacer por segundo.
```
