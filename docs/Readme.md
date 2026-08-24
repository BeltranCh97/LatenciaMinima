# Documentación Técnica: Reto de Latencia Mínima

## 1. Descripción detallada de la arquitectura del sistema

El sistema está diseñado bajo una arquitectura Cliente-Servidor simple utilizando **sockets TCP crudos (raw TCP sockets)**. 

- **Servidor (Listener)**: Es un proceso en Java 21 que escucha peticiones en el puerto local 8080. Por cada conexión entrante, dedica un hilo manejado a través de un pool (ExecutorService) para leer bytes del flujo de entrada (`InputStream`). Al recibir cualquier dato (estímulo), inmediatamente escribe un byte de respuesta en el flujo de salida (`OutputStream`).
- **Cliente (Sender)**: Es un proceso que se conecta al servidor a través de la interfaz de loopback (`127.0.0.1`). Para medir la latencia, el cliente envía un estímulo (un byte) y bloquea esperando la lectura de la respuesta.
- **Comunicación**: Todo el tráfico viaja a través de la interfaz local (loopback) sin salir a la red física, minimizando la latencia al saltarse los cuellos de botella de red y el ruteo físico.

## 2. Justificación de las herramientas, lenguajes y metodologías elegidas

- **Lenguaje de Programación**: Se seleccionó **Java 21**. Aunque los lenguajes nativos (C, C++, Rust) o Go a menudo ofrecen ventajas ligeras de latencia inicial, Java 21 posee un recolector de basura altamente optimizado (ZGC / G1) y compilación JIT (Just-In-Time) muy agresiva.
- **Protocolo (TCP crudo en vez de HTTP)**: Se evitó deliberadamente el uso de APIs REST (HTTP) debido al costo de parseo de cabeceras, compresión y establecimiento de conexiones múltiples. TCP en su nivel más bajo proporciona un canal directo y persistente.
- **Optimización de TCP (`TCP_NODELAY`)**: Ambos sockets (cliente y servidor) se configuran explícitamente para deshabilitar el algoritmo de Nagle (`socket.setTcpNoDelay(true)`). Nagle agrupa paquetes pequeños para enviarlos juntos (ahorrando ancho de banda pero añadiendo una demora artificial). Deshabilitarlo permite que el estímulo y la respuesta viajen de forma inmediata por el canal, lo que es crítico para una latencia submilisegundo.
- **Warm-up (Calentamiento)**: En el cliente se envían primero 100 peticiones de "calentamiento" que no se miden. Esto asegura que la máquina virtual de Java (JVM) ejecute el compilador JIT sobre el código (transformándolo de bytecode a código de máquina) antes de que comencemos a medir el tiempo real, eliminando el pico de latencia del primer arranque.

## 3. Explicación de cómo se mide la latencia y los resultados obtenidos

### Metodología de Medición
La latencia se mide desde el punto de vista del cliente utilizando relojes de alta resolución disponibles en el sistema operativo a través de la JVM (`System.nanoTime()`).

1. Se toma el tiempo inmediatamente antes de escribir en el `OutputStream` hacia el servidor.
2. Se envía el byte.
3. Se invoca `InputStream.read()`, lo que bloquea el hilo hasta que llega un byte de respuesta.
4. Tan pronto como `read()` retorna, se toma nuevamente el tiempo.
5. La latencia se calcula como la diferencia entre ambos instantes, y luego se divide entre 1,000,000 para obtener el tiempo en milisegundos.

Este proceso se repite $N$ veces (por defecto 1000) para obtener medidas representativas que eliminen anomalías por tareas del sistema operativo (context switching).

### Resultados Obtenidos
(Los resultados exactos pueden verificarse al ejecutar el script y ver el log). En pruebas locales, se obtienen típicamente tiempos promedio muy por debajo de 1.0 ms (alrededor de 0.05 a 0.2 milisegundos), probando que la sobrecarga de TCP en localhost combinada con un flujo optimizado en Java es imperceptible para este reto.
